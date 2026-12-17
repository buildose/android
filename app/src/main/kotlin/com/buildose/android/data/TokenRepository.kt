package com.buildose.android.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber

interface TokenRepository {
  fun getAccessToken(): String?
  fun getRefreshToken(): String?
  fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Long)
  fun clearTokens()
  fun isTokenExpired(): Boolean
  fun savePkceSession(codeVerifier: String, state: String) {}
  fun getPkceVerifier(): String? = null
  fun getPkceState(): String? = null
  fun clearPkceSession() {}
}

@Serializable
internal data class EncryptedAuthState(
  val accessToken: String? = null,
  val refreshToken: String? = null,
  val expiresAtMillis: Long = 0L,
  val pkceCodeVerifier: String? = null,
  val pkceState: String? = null,
)

internal object TokenPayloadCodec {
  private val ASSOCIATED_DATA = "buildose_auth_tokens_v1".toByteArray(Charsets.UTF_8)
  private val json = Json { ignoreUnknownKeys = true }

  fun encrypt(state: EncryptedAuthState, aead: Aead): ByteArray {
    val plaintext = json.encodeToString(state).toByteArray(Charsets.UTF_8)
    return aead.encrypt(plaintext, ASSOCIATED_DATA)
  }

  fun decrypt(ciphertext: ByteArray, aead: Aead): EncryptedAuthState {
    val plaintext = aead.decrypt(ciphertext, ASSOCIATED_DATA)
    return json.decodeFromString(plaintext.decodeToString())
  }
}

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "buildose_secure_tokens",
)

class TokenRepositoryImpl(private val context: Context) : TokenRepository {

  private val payloadKey = stringPreferencesKey("encrypted_auth_payload")
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val lock = Any()

  @Volatile
  private var loaded = false

  @Volatile
  private var cachedState = EncryptedAuthState()

  private val aead: Aead by lazy {
    AeadConfig.register()
    AndroidKeysetManager.Builder()
      .withSharedPref(context, "buildose_tink_keyset", "buildose_tink_keyset_prefs")
      .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
      .withMasterKeyUri("android-keystore://buildose_token_master_key")
      .build()
      .keysetHandle
      .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
  }

  private fun ensureLoaded() {
    if (loaded) return
    synchronized(lock) {
      if (loaded) return
      val encoded = runBlocking(Dispatchers.IO) {
        runCatching { context.tokenDataStore.data.first()[payloadKey] }.getOrNull()
      }
      if (!encoded.isNullOrBlank()) {
        runCatching {
          val bytes = Base64.decode(encoded, Base64.NO_WRAP)
          cachedState = TokenPayloadCodec.decrypt(bytes, aead)
        }.onFailure { err ->
          Timber.w(err, "Failed to decrypt stored auth payload; resetting token state")
          cachedState = EncryptedAuthState()
        }
      }
      loaded = true
    }
  }

  private fun updateState(persistBlocking: Boolean, transform: (EncryptedAuthState) -> EncryptedAuthState) {
    val next = synchronized(lock) {
      ensureLoaded()
      transform(cachedState).also { cachedState = it }
    }
    val writeOp: suspend () -> Unit = {
      runCatching {
        val ciphertext = TokenPayloadCodec.encrypt(next, aead)
        val encoded = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        context.tokenDataStore.edit { prefs ->
          prefs[payloadKey] = encoded
        }
      }.onFailure { err ->
        Timber.e(err, "Failed to persist encrypted auth payload")
      }
    }
    if (persistBlocking) {
      runBlocking(Dispatchers.IO) { writeOp() }
    } else {
      scope.launch { writeOp() }
    }
  }

  override fun getAccessToken(): String? {
    ensureLoaded()
    return cachedState.accessToken
  }

  override fun getRefreshToken(): String? {
    ensureLoaded()
    return cachedState.refreshToken
  }

  override fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Long) {
    val expiresAt = System.currentTimeMillis() + (expiresIn * 1000L)
    updateState(persistBlocking = true) { current ->
      current.copy(
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresAtMillis = expiresAt,
      )
    }
  }

  override fun clearTokens() {
    updateState(persistBlocking = false) { current ->
      current.copy(
        accessToken = null,
        refreshToken = null,
        expiresAtMillis = 0L,
      )
    }
  }

  override fun isTokenExpired(): Boolean {
    ensureLoaded()
    return System.currentTimeMillis() >= cachedState.expiresAtMillis
  }

  override fun savePkceSession(codeVerifier: String, state: String) {
    updateState(persistBlocking = true) { current ->
      current.copy(pkceCodeVerifier = codeVerifier, pkceState = state)
    }
  }

  override fun getPkceVerifier(): String? {
    ensureLoaded()
    return cachedState.pkceCodeVerifier
  }

  override fun getPkceState(): String? {
    ensureLoaded()
    return cachedState.pkceState
  }

  override fun clearPkceSession() {
    updateState(persistBlocking = false) { current ->
      current.copy(pkceCodeVerifier = null, pkceState = null)
    }
  }
}

class FakeTokenRepository : TokenRepository {
  private var accessToken: String? = null
  private var refreshToken: String? = null
  private var expiresAt: Long = 0
  private var pkceVerifier: String? = null
  private var pkceState: String? = null

  override fun getAccessToken(): String? = accessToken
  override fun getRefreshToken(): String? = refreshToken
  override fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Long) {
    this.accessToken = accessToken
    this.refreshToken = refreshToken
    this.expiresAt = System.currentTimeMillis() + (expiresIn * 1000)
  }

  override fun clearTokens() {
    accessToken = null
    refreshToken = null
    expiresAt = 0
  }

  override fun isTokenExpired(): Boolean = System.currentTimeMillis() >= expiresAt

  override fun savePkceSession(codeVerifier: String, state: String) {
    pkceVerifier = codeVerifier
    pkceState = state
  }

  override fun getPkceVerifier(): String? = pkceVerifier
  override fun getPkceState(): String? = pkceState

  override fun clearPkceSession() {
    pkceVerifier = null
    pkceState = null
  }
}
