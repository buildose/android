package com.buildose.android.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.ProjectBoqSku
import com.buildose.android.data.ProjectDetailData
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.Result
import com.buildose.android.data.RfqsRepository
import com.buildose.android.di.BuildoseApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ProjectDetailUiState {
  data object Loading : ProjectDetailUiState
  data class Error(val throwable: Throwable) : ProjectDetailUiState
  data class Success(
    val detail: ProjectDetailData,
    val isSubmitting: Boolean = false,
    val actionFeedback: String? = null,
  ) : ProjectDetailUiState
}

class ProjectDetailViewModel(
  private val projectId: String,
  private val projectsRepository: ProjectsRepository,
  private val rfqsRepository: RfqsRepository = BuildoseApplication.getContainer().rfqsRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow<ProjectDetailUiState>(ProjectDetailUiState.Loading)
  val uiState: StateFlow<ProjectDetailUiState> = _uiState.asStateFlow()

  init {
    loadProject()
  }

  fun loadProject() {
    viewModelScope.launch {
      if (_uiState.value !is ProjectDetailUiState.Success) {
        _uiState.value = ProjectDetailUiState.Loading
      }
      val result = projectsRepository.getProjectDetail(projectId)
      _uiState.value = when (result) {
        is Result.Success -> ProjectDetailUiState.Success(result.data)
        is Result.Failure -> ProjectDetailUiState.Error(result.exception)
      }
    }
  }

  fun updateSkuQuantity(sku: ProjectBoqSku, delta: Int) {
    val current = _uiState.value as? ProjectDetailUiState.Success ?: return
    val currentQty = sku.quantity.toDoubleOrNull() ?: return
    val nextQty = (currentQty + delta).coerceAtLeast(1.0)
    val nextQtyStr = if (nextQty % 1.0 == 0.0) nextQty.toLong().toString() else nextQty.toString()

    // Optimistically update quantity in the list immediately for responsive stepper UX
    val updatedSkus = current.detail.skus.map {
      if (it.id == sku.id) it.copy(quantity = nextQtyStr) else it
    }
    _uiState.value = current.copy(detail = current.detail.copy(skus = updatedSkus))

    viewModelScope.launch {
      val result = projectsRepository.updateProjectSkuQuantity(sku.id, nextQtyStr)
      if (result is Result.Failure) {
        val latest = _uiState.value as? ProjectDetailUiState.Success ?: return@launch
        val revertedSkus = latest.detail.skus.map {
          if (it.id == sku.id) it.copy(quantity = sku.quantity) else it
        }
        _uiState.value = latest.copy(
          detail = latest.detail.copy(skus = revertedSkus),
          actionFeedback = result.exception.message ?: "Unable to update quantity",
        )
      } else {
        loadProject()
      }
    }
  }

  fun createRfq(title: String, selectedSkus: List<ProjectBoqSku>) {
    val current = _uiState.value as? ProjectDetailUiState.Success ?: return
    val skuIds = selectedSkus.map { it.id }.filter { it.isNotBlank() }
    if (skuIds.isEmpty()) {
      _uiState.value = current.copy(actionFeedback = "Select at least one BOQ SKU")
      return
    }
    viewModelScope.launch {
      _uiState.value = current.copy(isSubmitting = true, actionFeedback = null)
      val result = rfqsRepository.createRfq(
        projectId = projectId,
        message = title,
        projectSkuIds = skuIds,
      )
      when (result) {
        is Result.Success -> {
          val refreshed = projectsRepository.getProjectDetail(projectId)
          val updatedDetail = (refreshed as? Result.Success)?.data ?: current.detail
          _uiState.value = ProjectDetailUiState.Success(
            detail = updatedDetail,
            isSubmitting = false,
            actionFeedback = "RFQ created for ${skuIds.size} items",
          )
        }
        is Result.Failure -> {
          val latest = _uiState.value as? ProjectDetailUiState.Success ?: return@launch
          _uiState.value = latest.copy(
            isSubmitting = false,
            actionFeedback = result.exception.message ?: "Failed to create RFQ",
          )
        }
      }
    }
  }

  fun clearFeedback() {
    val current = _uiState.value as? ProjectDetailUiState.Success ?: return
    _uiState.value = current.copy(actionFeedback = null)
  }

  class Factory(
    private val projectId: String,
    private val projectsRepository: ProjectsRepository,
    private val rfqsRepository: RfqsRepository = BuildoseApplication.getContainer().rfqsRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ProjectDetailViewModel(projectId, projectsRepository, rfqsRepository) as T
    }
  }
}
