package com.buildose.android.graphql

import android.content.Context
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Adapter
import com.apollographql.apollo.api.AnyAdapter
import com.apollographql.apollo.api.CustomScalarAdapters
import com.apollographql.apollo.api.json.JsonReader
import com.apollographql.apollo.api.json.JsonWriter
import com.apollographql.apollo.cache.http.httpCache
import com.apollographql.apollo.network.okHttpClient
import com.buildose.android.BuildConfig
import com.buildose.android.data.TokenRepository
import com.buildose.android.graphql.type.JSON
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.Cache
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit

object ApolloClientProvider {

  fun provideApolloClient(
    context: Context,
    tokenRepository: TokenRepository,
    okHttpClient: OkHttpClient,
    tokenRefresher: (suspend () -> Boolean)? = null,
  ): ApolloClient {
    val clientBuilder = okHttpClient.newBuilder()
      .addInterceptor(AuthInterceptor(tokenRepository))
    if (tokenRefresher != null) {
      clientBuilder.authenticator(TokenAuthenticator(tokenRepository, tokenRefresher))
    }
    if (BuildConfig.DEBUG) {
      val loggingInterceptor = HttpLoggingInterceptor { message ->
        Timber.tag("OkHttp").d(message)
      }.apply {
        level = HttpLoggingInterceptor.Level.BODY
        redactHeader("Authorization")
      }
      clientBuilder.addInterceptor(loggingInterceptor)
    }
    val authedClient = clientBuilder.build()

    return ApolloClient.Builder()
      .serverUrl(BuildConfig.GRAPHQL_ENDPOINT)
      .okHttpClient(authedClient)
      .addCustomScalarAdapter(JSON.type, JsonStringScalarAdapter)
      .httpCache(File(context.cacheDir, "apollo-http-cache"), 10L * 1024 * 1024)
      .build()
  }

  private object JsonStringScalarAdapter : Adapter<String> {
    override fun fromJson(reader: JsonReader, customScalarAdapters: CustomScalarAdapters): String {
      return when (reader.peek()) {
        JsonReader.Token.STRING -> reader.nextString().orEmpty()
        else -> {
          val value = AnyAdapter.fromJson(reader, customScalarAdapters)
          anyToJsonElement(value).toString()
        }
      }
    }

    override fun toJson(writer: JsonWriter, customScalarAdapters: CustomScalarAdapters, value: String) {
      writer.value(value)
    }

    private fun anyToJsonElement(value: Any?): JsonElement = when (value) {
      null -> JsonNull
      is Boolean -> JsonPrimitive(value)
      is Number -> JsonPrimitive(value)
      is String -> JsonPrimitive(value)
      is Map<*, *> -> JsonObject(
        value.entries.associate { (k, v) -> k.toString() to anyToJsonElement(v) },
      )
      is Iterable<*> -> JsonArray(value.map { anyToJsonElement(it) })
      else -> JsonPrimitive(value.toString())
    }
  }

  private class AuthInterceptor(private val tokenRepository: TokenRepository) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
      val token = tokenRepository.getAccessToken()
      val request = if (token != null) {
        chain.request().newBuilder()
          .addHeader("Authorization", "Bearer $token")
          .build()
      } else {
        chain.request()
      }
      return chain.proceed(request)
    }
  }

  private class TokenAuthenticator(
    private val tokenRepository: TokenRepository,
    private val refreshToken: suspend () -> Boolean,
  ) : okhttp3.Authenticator {
    override fun authenticate(route: okhttp3.Route?, response: okhttp3.Response): okhttp3.Request? {
      if (responseCount(response) >= 2) return null
      val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")
      synchronized(this) {
        val currentToken = tokenRepository.getAccessToken()
        val freshToken = if (currentToken != null && currentToken != failedToken) {
          currentToken
        } else {
          val refreshed = runBlocking { refreshToken() }
          if (refreshed) tokenRepository.getAccessToken() else null
        }
        return freshToken?.let { token ->
          response.request.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        }
      }
    }

    private fun responseCount(response: okhttp3.Response): Int {
      var count = 1
      var prior = response.priorResponse
      while (prior != null) {
        count++
        prior = prior.priorResponse
      }
      return count
    }
  }

  fun provideOkHttpClient(context: Context): OkHttpClient {
    val cacheDir = File(context.cacheDir, "okhttp-cache")
    val cache = Cache(cacheDir, 10 * 1024 * 1024)
    return OkHttpClient.Builder()
      .cache(cache)
      .connectTimeout(30, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }
}