package com.buildose.android.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buildose.android.auth.AuthRepository
import com.buildose.android.data.AccountProfile
import com.buildose.android.data.AccountRepository
import com.buildose.android.data.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AccountUiState {
  data object Loading : AccountUiState
  data class Error(val throwable: Throwable) : AccountUiState
  data class Success(val profile: AccountProfile) : AccountUiState
}

class AccountViewModel(
  private val accountRepository: AccountRepository,
  private val authRepository: AuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow<AccountUiState>(AccountUiState.Loading)
  val uiState: StateFlow<AccountUiState> = _uiState.asStateFlow()

  init {
    loadProfile()
  }

  fun loadProfile() {
    viewModelScope.launch {
      _uiState.value = AccountUiState.Loading
      val result = accountRepository.getMe()
      _uiState.value = when (result) {
        is Result.Success -> AccountUiState.Success(result.data)
        is Result.Failure -> AccountUiState.Error(result.exception)
      }
    }
  }

  fun logout() {
    authRepository.logout()
  }
}
