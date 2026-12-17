package com.buildose.android.ui.auth

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buildose.android.auth.AuthRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
  private val authRepository: AuthRepository,
) : ViewModel() {

  val authState: StateFlow<AuthRepository.AuthState> = authRepository.authState

  fun createAuthorizationIntent(): Intent = authRepository.createAuthorizationIntent()

  fun handleAuthorizationResult(data: Intent?) {
    viewModelScope.launch {
      authRepository.handleAuthorizationResult(data)
    }
  }
}
