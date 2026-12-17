package com.buildose.android.ui.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.buildose.android.data.ProjectsRepository
import com.buildose.android.data.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProjectsViewModel(
  private val projectsRepository: ProjectsRepository
) : ViewModel() {

  private val _uiState = MutableStateFlow<ProjectsUiState>(ProjectsUiState.Loading)
  val uiState: StateFlow<ProjectsUiState> = _uiState

  init {
    loadProjects()
  }

  fun loadProjects() {
    viewModelScope.launch {
      _uiState.value = ProjectsUiState.Loading
      val result = projectsRepository.getProjects()
      _uiState.value = when (result) {
        is Result.Success -> ProjectsUiState.Success(result.data)
        is Result.Failure -> ProjectsUiState.Error(result.exception)
      }
    }
  }
}