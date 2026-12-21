package com.buildose.android.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import com.buildose.android.BuildConfig
import com.buildose.android.data.TokenRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.GrantTypeValues
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.TokenRequest
import net.openid.appauth.TokenResponse as AppAuthTokenResponse
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AuthRepository(
  private val context: Context,
  private val tokenRepository: TokenRepository,
) {

  private val _authState = MutableStateFlow<AuthState>(AuthState.Unknown)
  val authState: StateFlow<AuthState> = _authState.asStateFlow()

  private val serviceConfig = AuthorizationServiceConfiguration(
    Uri.parse(BuildConfig.OAUTH_AUTHORIZE_URL),
    Uri.parse(BuildConfig.OAUTH_TOKEN_URL),
  )

  private val authorizationService: AuthorizationService by lazy {
    AuthorizationService(context)
  }

  private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  init {
    checkAuthState()
  }

  private fun checkAuthState() {
    authScope.launch {
      val hasTokens = tokenRepository.getAccessToken() != null
      if (_authState.value == AuthState.Unknown) {
        _authState.value = if (hasTokens) AuthState.Authenticated else AuthState.Unauthenticated
      }
    }
  }

  fun createAuthorizationIntent(): Intent {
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
    )
    val authRequest = AuthorizationRequest.Builder(
      serviceConfig,
      BuildConfig.OAUTH_CLIENT_ID,
      ResponseTypeValues.CODE,
      Uri.parse(BuildConfig.OAUTH_REDIRECT_URI),
    )
      .setScopes(scopes)
      .build()

    val customTabsIntent = CustomTabsIntent.Builder()
      .setShowTitle(true)
      .build()

    return authorizationService.getAuthorizationRequestIntent(authRequest, customTabsIntent)
  }

  suspend fun handleAuthorizationResult(data: Intent?): Boolean {
    if (data == null) return false

    val exception = AuthorizationException.fromIntent(data)
    if (exception != null) {
      val msg = exception.errorDescription
        ?: exception.localizedMessage
        ?: "OAuth sign-in failed"
      _authState.value = AuthState.Error(msg)
      return false
    }

    val response = AuthorizationResponse.fromIntent(data) ?: return false
    return try {
      val tokenResponse = performTokenRequest(response.createTokenExchangeRequest())
      persistAppAuthTokens(tokenResponse)
      _authState.value = AuthState.Authenticated
      true
    } catch (e: Exception) {
      _authState.value = AuthState.Error(e.message ?: "Token exchange failed")
      false
    }
  }

  suspend fun refreshAccessToken(): Boolean {
    val refreshToken = tokenRepository.getRefreshToken() ?: return false
    val request = TokenRequest.Builder(serviceConfig, BuildConfig.OAUTH_CLIENT_ID)
      .setGrantType(GrantTypeValues.REFRESH_TOKEN)
      .setRefreshToken(refreshToken)
      .build()

    return try {
      val tokenResponse = performTokenRequest(request)
      persistAppAuthTokens(tokenResponse)
      true
    } catch (_: Exception) {
      tokenRepository.clearTokens()
      _authState.value = AuthState.Unauthenticated
      false
    }
  }

  private suspend fun performTokenRequest(request: TokenRequest): AppAuthTokenResponse =
    suspendCancellableCoroutine { continuation ->
      authorizationService.performTokenRequest(request) { response, ex ->
        when {
          ex != null -> continuation.resumeWithException(
            AuthException(ex.errorDescription ?: ex.localizedMessage ?: "OAuth token error"),
          )
          response != null -> continuation.resume(response)
          else -> continuation.resumeWithException(AuthException("Empty token response"))
        }
      }
    }

  private suspend fun persistAppAuthTokens(response: AppAuthTokenResponse) {
    val accessToken = response.accessToken ?: throw AuthException("Missing access token")
    val refreshToken = response.refreshToken ?: tokenRepository.getRefreshToken().orEmpty()
    val expiresInSeconds = response.accessTokenExpirationTime?.let { expMillis ->
      ((expMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(60L)
    } ?: 7200L

    withContext(Dispatchers.IO) {
      tokenRepository.saveTokens(
        accessToken = accessToken,
        refreshToken = refreshToken,
        expiresIn = expiresInSeconds,
      )
    }
  }

  fun logout() {
    _authState.value = AuthState.Unauthenticated
    authScope.launch { tokenRepository.clearTokens() }
  }

  sealed interface AuthState {
    object Unknown : AuthState
    object Unauthenticated : AuthState
    object Authenticated : AuthState
    data class Error(val message: String) : AuthState
  }

  class AuthException(message: String) : Exception(message)
}
