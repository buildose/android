package com.buildose.android.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.OrderSummary
import com.buildose.android.data.OrdersRepository
import com.buildose.android.data.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface OrdersUiState {
  data object Loading : OrdersUiState
  data class Error(val throwable: Throwable) : OrdersUiState
  data class Success(val orders: List<OrderSummary>) : OrdersUiState
}

class OrdersViewModel(
  private val ordersRepository: OrdersRepository,
  private val projectId: String? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow<OrdersUiState>(OrdersUiState.Loading)
  val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

  init {
    loadOrders()
  }

  fun loadOrders(targetProjectId: String? = projectId) {
    viewModelScope.launch {
      if (targetProjectId.isNullOrBlank()) {
        _uiState.value = OrdersUiState.Success(emptyList())
        return@launch
      }
      _uiState.value = OrdersUiState.Loading
      val result = ordersRepository.getOrders(projectId = targetProjectId)
      _uiState.value = when (result) {
        is Result.Success -> OrdersUiState.Success(result.data)
        is Result.Failure -> OrdersUiState.Error(result.exception)
      }
    }
  }
}

sealed interface OrderDetailUiState {
  data object Loading : OrderDetailUiState
  data class Error(val throwable: Throwable) : OrderDetailUiState
  data class Success(
    val order: OrderSummary,
    val isUpdating: Boolean = false,
    val actionFeedback: String? = null,
  ) : OrderDetailUiState
}

class OrderDetailViewModel(
  private val orderId: String,
  private val ordersRepository: OrdersRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow<OrderDetailUiState>(OrderDetailUiState.Loading)
  val uiState: StateFlow<OrderDetailUiState> = _uiState.asStateFlow()

  init {
    loadOrder()
  }

  fun loadOrder() {
    viewModelScope.launch {
      _uiState.value = OrderDetailUiState.Loading
      val result = ordersRepository.getOrderDetail(orderId)
      _uiState.value = when (result) {
        is Result.Success -> OrderDetailUiState.Success(result.data)
        is Result.Failure -> OrderDetailUiState.Error(result.exception)
      }
    }
  }

  fun approveOrder() {
    val current = _uiState.value as? OrderDetailUiState.Success ?: return
    viewModelScope.launch {
      _uiState.value = current.copy(isUpdating = true, actionFeedback = null)
      val result = ordersRepository.approveOrder(orderId)
      when (result) {
        is Result.Success -> {
          val refreshed = ordersRepository.getOrderDetail(orderId)
          val updatedOrder = (refreshed as? Result.Success)?.data ?: current.order.copy(status = result.data)
          _uiState.value = OrderDetailUiState.Success(
            order = updatedOrder,
            actionFeedback = "Order approved (${updatedOrder.status})",
          )
        }
        is Result.Failure -> {
          _uiState.value = current.copy(
            isUpdating = false,
            actionFeedback = result.exception.message ?: "Unable to approve order",
          )
        }
      }
    }
  }

  fun cancelOrder() {
    val current = _uiState.value as? OrderDetailUiState.Success ?: return
    viewModelScope.launch {
      _uiState.value = current.copy(isUpdating = true, actionFeedback = null)
      val result = ordersRepository.cancelOrder(orderId)
      when (result) {
        is Result.Success -> {
          val refreshed = ordersRepository.getOrderDetail(orderId)
          val updatedOrder = (refreshed as? Result.Success)?.data ?: current.order.copy(status = result.data)
          _uiState.value = OrderDetailUiState.Success(
            order = updatedOrder,
            actionFeedback = "Order cancelled",
          )
        }
        is Result.Failure -> {
          _uiState.value = current.copy(
            isUpdating = false,
            actionFeedback = result.exception.message ?: "Unable to cancel order",
          )
        }
      }
    }
  }

  fun clearFeedback() {
    val current = _uiState.value as? OrderDetailUiState.Success ?: return
    _uiState.value = current.copy(actionFeedback = null)
  }

  class Factory(
    private val orderId: String,
    private val ordersRepository: OrdersRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return OrderDetailViewModel(orderId, ordersRepository) as T
    }
  }
}
