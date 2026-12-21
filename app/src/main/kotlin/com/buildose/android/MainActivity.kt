package com.buildose.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buildose.android.auth.AuthRepository
import com.buildose.android.di.BuildoseApplication
import com.buildose.android.ui.theme.BuildoseTheme

class MainActivity : ComponentActivity() {

  private val authRepository: AuthRepository by lazy {
    BuildoseApplication.getContainer().authRepository
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    setContent {
      BuildoseTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
          MainScreenWrapper()
        }
      }
    }
  }

  @Composable
  private fun MainScreenWrapper() {
    val authState by authRepository.authState.collectAsStateWithLifecycle()
    val isAuthenticated = authState == AuthRepository.AuthState.Authenticated

    if (authState == AuthRepository.AuthState.Unknown) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      return
    }

    MainNavigation(
      isAuthenticated = isAuthenticated,
      onLoginSuccess = { /* AuthState updates automatically */ },
      onLogout = { /* AuthState updates automatically */ },
    )
  }
}
