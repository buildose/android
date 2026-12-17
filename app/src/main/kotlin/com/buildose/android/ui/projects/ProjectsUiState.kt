package com.buildose.android.ui.projects

import com.buildose.android.data.ProjectSummary

sealed interface ProjectsUiState {
  object Loading : ProjectsUiState
  data class Error(val throwable: Throwable) : ProjectsUiState
  data class Success(val projects: List<ProjectSummary>) : ProjectsUiState
}