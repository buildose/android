package com.buildose.android.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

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

class TokenRepositoryImpl(private val context: Context) : TokenRepository {

  private val prefs = EncryptedSharedPreferences.create(
    "buildose_tokens",
    MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
    context,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
  )

  private val ACCESS_TOKEN_KEY = "access_token"
  private val REFRESH_TOKEN_KEY = "refresh_token"
  private val EXPIRES_AT_KEY = "expires_at"
  private val PKCE_VERIFIER_KEY = "pkce_code_verifier"
  private val PKCE_STATE_KEY = "pkce_state"

  override fun getAccessToken(): String? = prefs.getString(ACCESS_TOKEN_KEY, null)

  override fun getRefreshToken(): String? = prefs.getString(REFRESH_TOKEN_KEY, null)

  override fun saveTokens(accessToken: String, refreshToken: String, expiresIn: Long) {
    val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)
    prefs.edit()
      .putString(ACCESS_TOKEN_KEY, accessToken)
      .putString(REFRESH_TOKEN_KEY, refreshToken)
      .putLong(EXPIRES_AT_KEY, expiresAt)
      .apply()
  }

  override fun clearTokens() {
    prefs.edit()
      .remove(ACCESS_TOKEN_KEY)
      .remove(REFRESH_TOKEN_KEY)
      .remove(EXPIRES_AT_KEY)
      .apply()
  }

  override fun isTokenExpired(): Boolean {
    val expiresAt = prefs.getLong(EXPIRES_AT_KEY, 0)
    return System.currentTimeMillis() >= expiresAt
  }

  override fun savePkceSession(codeVerifier: String, state: String) {
    prefs.edit()
      .putString(PKCE_VERIFIER_KEY, codeVerifier)
      .putString(PKCE_STATE_KEY, state)
      .apply()
  }

  override fun getPkceVerifier(): String? = prefs.getString(PKCE_VERIFIER_KEY, null)

  override fun getPkceState(): String? = prefs.getString(PKCE_STATE_KEY, null)

  override fun clearPkceSession() {
    prefs.edit()
      .remove(PKCE_VERIFIER_KEY)
      .remove(PKCE_STATE_KEY)
      .apply()
  }
}

class FakeTokenRepository : TokenRepository {
  private var accessToken: String? = null
  private var refreshToken: String? = null
  private var expiresAt: Long = 0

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
}