package com.buildose.android.ui.rfqs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.Result
import com.buildose.android.data.RfqSummary
import com.buildose.android.data.RfqsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface RfqsUiState {
  data object Loading : RfqsUiState
  data class Error(val throwable: Throwable) : RfqsUiState
  data class Success(val rfqs: List<RfqSummary>) : RfqsUiState
}

class RfqsViewModel(
  private val rfqsRepository: RfqsRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow<RfqsUiState>(RfqsUiState.Loading)
  val uiState: StateFlow<RfqsUiState> = _uiState.asStateFlow()

  init {
    loadRfqs()
  }

  fun loadRfqs() {
    viewModelScope.launch {
      _uiState.value = RfqsUiState.Loading
      val result = rfqsRepository.getRfqs()
      _uiState.value = when (result) {
        is Result.Success -> RfqsUiState.Success(result.data)
        is Result.Failure -> RfqsUiState.Error(result.exception)
      }
    }
  }
}

sealed interface RfqDetailUiState {
  data object Loading : RfqDetailUiState
  data class Error(val throwable: Throwable) : RfqDetailUiState
  data class Success(val rfq: RfqSummary) : RfqDetailUiState
}

class RfqDetailViewModel(
  private val rfqId: String,
  private val rfqsRepository: RfqsRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow<RfqDetailUiState>(RfqDetailUiState.Loading)
  val uiState: StateFlow<RfqDetailUiState> = _uiState.asStateFlow()

  init {
    loadRfq()
  }

  fun loadRfq() {
    viewModelScope.launch {
      _uiState.value = RfqDetailUiState.Loading
      val result = rfqsRepository.getRfqDetail(rfqId)
      _uiState.value = when (result) {
        is Result.Success -> RfqDetailUiState.Success(result.data)
        is Result.Failure -> RfqDetailUiState.Error(result.exception)
      }
    }
  }

  class Factory(
    private val rfqId: String,
    private val rfqsRepository: RfqsRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return RfqDetailViewModel(rfqId, rfqsRepository) as T
    }
  }
}
