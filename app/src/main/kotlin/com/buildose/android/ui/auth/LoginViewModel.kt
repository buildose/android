package com.buildose.android.ui.auth

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buildose.android.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
  private val authRepository: AuthRepository
) : ViewModel() {

  val authState: StateFlow<AuthRepository.AuthState> = authRepository.authState

  fun getAuthUrl(): Uri = authRepository.generateAuthUrl()

  fun handleAuthCallback(uri: Uri) {
    viewModelScope.launch {
      authRepository.handleAuthorizationResponse(uri)
    }
  }
}