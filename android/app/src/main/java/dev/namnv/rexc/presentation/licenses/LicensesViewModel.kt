package dev.namnv.rexc.presentation.licenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.namnv.rexc.BuildConfig
import dev.namnv.rexc.data.LicensesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Loads the bundled license data once, off the main thread, and tracks which text is open. */
@HiltViewModel
class LicensesViewModel @Inject constructor(repo: LicensesRepository) : ViewModel() {
  private val state = MutableStateFlow(LicensesUiState())
  val uiState: StateFlow<LicensesUiState> = state.asStateFlow()

  init {
    viewModelScope.launch {
      val groups = licenseGroups(BuildConfig.VERSION_NAME, repo.load())
      state.update { it.copy(loading = false, groups = groups) }
    }
  }

  fun onEvent(event: LicensesUiEvent) {
    state.update { it.reduce(event) }
  }
}
