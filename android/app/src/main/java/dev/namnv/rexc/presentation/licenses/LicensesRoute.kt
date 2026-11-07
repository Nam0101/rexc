package dev.namnv.rexc.presentation.licenses

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Stateful host for the open-source licenses screen. */
@Composable
fun LicensesRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
  val viewModel: LicensesViewModel = hiltViewModel()
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  LicensesScreen(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}
