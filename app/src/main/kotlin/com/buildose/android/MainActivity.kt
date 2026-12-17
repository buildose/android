package com.buildose.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.buildose.android.auth.AuthRepository
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.theme.BuildoseTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val authRepository: AuthRepository by lazy {
    BuildoseApplication.getContainer().authRepository
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    handleOAuthRedirect(intent)
    enableEdgeToEdge()
    setContent {
      BuildoseTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          MainScreenWrapper()
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleOAuthRedirect(intent)
  }

  private fun handleOAuthRedirect(intent: Intent?) {
    val uri = intent?.data ?: return
    if (uri.toString().startsWith(BuildConfig.OAUTH_REDIRECT_URI)) {
      intent.data = null
      lifecycleScope.launch {
        authRepository.handleAuthorizationResponse(uri)
      }
    }
  }

  @Composable
  private fun MainScreenWrapper() {
    val authState by authRepository.authState.collectAsStateWithLifecycle()
    val isAuthenticated = authState == AuthRepository.AuthState.Authenticated

    MainNavigation(
      isAuthenticated = isAuthenticated,
      onLoginSuccess = { /* AuthState updates automatically */ },
      onLogout = { /* AuthState updates automatically */ },
    )
  }
}
