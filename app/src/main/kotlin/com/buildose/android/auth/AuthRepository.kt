package com.buildose.android.auth

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.buildose.android.BuildConfig
import com.buildose.android.data.TokenRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

data class PkcePair(
  val codeVerifier: String,
  val codeChallenge: String,
  val codeChallengeMethod: String = "S256"
)

data class TokenResponse(
  val accessToken: String,
  val refreshToken: String,
  val expiresIn: Long,
  val tokenType: String = "Bearer",
  val scope: String? = null,
  val idToken: String? = null
)

data class UserInfo(
  val sub: String,
  val email: String,
  val name: String? = null,
  val preferredUsername: String? = null
)

class AuthRepository(
  private val context: Context,
  private val tokenRepository: TokenRepository,
  private val okHttpClient: OkHttpClient
) {

  private val _authState = MutableStateFlow<AuthState>(AuthState.Unknown)
  val authState: StateFlow<AuthState> = _authState.asStateFlow()

  private var currentPkce: PkcePair? = null

  init {
    checkAuthState()
  }

  private fun checkAuthState() {
    val hasTokens = tokenRepository.getAccessToken() != null
    _authState.value = if (hasTokens) AuthState.Authenticated else AuthState.Unauthenticated
  }

  fun generateAuthUrl(): Uri {
    val pkce = generatePkce()
    val state = generateState()
    currentPkce = pkce
    tokenRepository.savePkceSession(pkce.codeVerifier, state)

    val scopes = listOf(
      "openid",
      "profile",
      "catalog:read",
      "projects:read",
      "projects:write",
      "rfqs:read",
      "rfqs:write",
      "products:read",
      "orders:read",
      "dealers:read",
      "wishlists:read",
      "wishlists:write",
    ).joinToString(" ")
    val authorizeUrl = BuildConfig.OAUTH_AUTHORIZE_URL
    val clientId = BuildConfig.OAUTH_CLIENT_ID
    val redirectUri = BuildConfig.OAUTH_REDIRECT_URI

    return Uri.parse(authorizeUrl).buildUpon()
      .appendQueryParameter("response_type", "code")
      .appendQueryParameter("client_id", clientId)
      .appendQueryParameter("redirect_uri", redirectUri)
      .appendQueryParameter("scope", scopes)
      .appendQueryParameter("code_challenge", pkce.codeChallenge)
      .appendQueryParameter("code_challenge_method", pkce.codeChallengeMethod)
      .appendQueryParameter("state", state)
      .build()
  }

  private fun generatePkce(): PkcePair {
    val random = SecureRandom()
    val bytes = ByteArray(32)
    random.nextBytes(bytes)
    val base64Flags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    val codeVerifier = Base64.encodeToString(bytes, base64Flags)

    val digest = MessageDigest.getInstance("SHA-256")
    val challengeBytes = digest.digest(codeVerifier.toByteArray(StandardCharsets.US_ASCII))
    val codeChallenge = Base64.encodeToString(challengeBytes, base64Flags)

    return PkcePair(codeVerifier, codeChallenge)
  }

  private fun generateState(): String {
    val random = SecureRandom()
    val bytes = ByteArray(16)
    random.nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }

  suspend fun handleAuthorizationResponse(uri: Uri): Boolean {
    val error = uri.getQueryParameter("error")
    if (error != null) {
      val description = uri.getQueryParameter("error_description")
      val msg = listOfNotNull("OAuth error: $error", description).joinToString(" — ")
      currentPkce = null
      tokenRepository.clearPkceSession()
      _authState.value = AuthState.Error(msg)
      return false
    }

    val expectedState = tokenRepository.getPkceState()
    val returnedState = uri.getQueryParameter("state")
    if (!expectedState.isNullOrBlank() && returnedState != expectedState) {
      currentPkce = null
      tokenRepository.clearPkceSession()
      _authState.value = AuthState.Error("OAuth state mismatch. Please try signing in again.")
      return false
    }

    val code = uri.getQueryParameter("code") ?: return false
    return try {
      exchangeCodeForTokens(code)
      true
    } catch (e: Exception) {
      _authState.value = AuthState.Error(e.message ?: "Authentication failed")
      false
    }
  }

  private suspend fun exchangeCodeForTokens(code: String) {
    val codeVerifier = currentPkce?.codeVerifier
      ?: tokenRepository.getPkceVerifier()
      ?: throw AuthException("No PKCE verifier available")

    val formBody = FormBody.Builder()
      .add("grant_type", "authorization_code")
      .add("code", code)
      .add("redirect_uri", BuildConfig.OAUTH_REDIRECT_URI)
      .add("client_id", BuildConfig.OAUTH_CLIENT_ID)
      .add("code_verifier", codeVerifier)
      .build()

    val request = Request.Builder()
      .url(BuildConfig.OAUTH_TOKEN_URL)
      .post(formBody)
      .addHeader("Accept", "application/json")
      .build()

    val (isSuccessful, responseBody) = withContext(Dispatchers.IO) {
      okHttpClient.newCall(request).execute().use { response ->
        response.isSuccessful to (response.body?.string() ?: throw AuthException("Empty token response"))
      }
    }

    if (!isSuccessful) {
      throw AuthException("Token exchange failed: $responseBody")
    }

    val tokenResponse = parseTokenResponse(responseBody)
    tokenRepository.saveTokens(
      tokenResponse.accessToken,
      tokenResponse.refreshToken,
      tokenResponse.expiresIn
    )

    _authState.value = AuthState.Authenticated
    currentPkce = null
    tokenRepository.clearPkceSession()
  }

  suspend fun refreshAccessToken(): Boolean {
    val refreshToken = tokenRepository.getRefreshToken() ?: return false

    val formBody = FormBody.Builder()
      .add("grant_type", "refresh_token")
      .add("refresh_token", refreshToken)
      .add("client_id", BuildConfig.OAUTH_CLIENT_ID)
      .build()

    val request = Request.Builder()
      .url(BuildConfig.OAUTH_TOKEN_URL)
      .post(formBody)
      .addHeader("Accept", "application/json")
      .build()

    val (isSuccessful, responseBody) = withContext(Dispatchers.IO) {
      okHttpClient.newCall(request).execute().use { response ->
        response.isSuccessful to response.body?.string()
      }
    }
    if (responseBody == null) return false

    if (!isSuccessful) {
      tokenRepository.clearTokens()
      _authState.value = AuthState.Unauthenticated
      return false
    }

    val tokenResponse = parseTokenResponse(responseBody)
    tokenRepository.saveTokens(
      tokenResponse.accessToken,
      tokenResponse.refreshToken,
      tokenResponse.expiresIn
    )
    return true
  }

  suspend fun getUserInfo(): UserInfo? {
    val accessToken = tokenRepository.getAccessToken() ?: return null

    val request = Request.Builder()
      .url("https://buildose.com/oauth/userinfo")
      .addHeader("Authorization", "Bearer $accessToken")
      .addHeader("Accept", "application/json")
      .build()

    val (code, isSuccessful, responseBody) = withContext(Dispatchers.IO) {
      okHttpClient.newCall(request).execute().use { response ->
        Triple(response.code, response.isSuccessful, response.body?.string())
      }
    }
    if (responseBody == null) return null

    if (!isSuccessful) {
      if (code == 401) {
        val refreshed = refreshAccessToken()
        if (refreshed) return getUserInfo()
      }
      return null
    }

    return parseUserInfo(responseBody)
  }

  fun logout() {
    currentPkce = null
    tokenRepository.clearPkceSession()
    tokenRepository.clearTokens()
    _authState.value = AuthState.Unauthenticated
  }

  private val jsonCodec = Json { ignoreUnknownKeys = true }

  private fun parseTokenResponse(json: String): TokenResponse {
    return try {
      val payload = jsonCodec.decodeFromString<OAuthTokenPayload>(json)
      TokenResponse(
        accessToken = payload.accessToken,
        refreshToken = payload.refreshToken ?: tokenRepository.getRefreshToken().orEmpty(),
        expiresIn = payload.expiresIn ?: 7200L,
        tokenType = payload.tokenType ?: "Bearer",
        scope = payload.scope,
        idToken = payload.idToken
      )
    } catch (e: Exception) {
      throw AuthException("Failed to parse token response: ${e.message}")
    }
  }

  private fun parseUserInfo(json: String): UserInfo {
    val payload = jsonCodec.decodeFromString<UserInfoPayload>(json)
    return UserInfo(
      sub = payload.sub,
      email = payload.email,
      name = payload.name,
      preferredUsername = payload.preferredUsername
    )
  }

  @Serializable
  private data class OAuthTokenPayload(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("token_type") val tokenType: String? = null,
    val scope: String? = null,
    @SerialName("id_token") val idToken: String? = null,
  )

  @Serializable
  private data class UserInfoPayload(
    val sub: String,
    val email: String,
    val name: String? = null,
    @SerialName("preferred_username") val preferredUsername: String? = null,
  )

  sealed interface AuthState {
    object Unknown : AuthState
    object Unauthenticated : AuthState
    object Authenticated : AuthState
    data class Error(val message: String) : AuthState
  }

  class AuthException(message: String) : Exception(message)
}