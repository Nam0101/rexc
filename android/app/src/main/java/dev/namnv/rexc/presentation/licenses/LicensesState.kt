package dev.namnv.rexc.presentation.licenses

import androidx.compose.runtime.Immutable
import dev.namnv.rexc.data.LicenseSources
import dev.namnv.rexc.data.OssLicense
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/** The screen's groups, in the order they are shown. */
enum class LicenseGroupKind(val title: String) {
  REXC("rexc"),
  ADAPTED("Adapted code"),
  ANDROID("Android libraries"),
  RUST("Rust crates"),
}

@Immutable
data class LicenseGroup(val kind: LicenseGroupKind, val entries: ImmutableList<OssLicense>)

/** UI state owned by [LicensesViewModel] and rendered by [LicensesScreen]. */
@Immutable
data class LicensesUiState(
  val loading: Boolean = true,
  val groups: ImmutableList<LicenseGroup> = persistentListOf(),
  /** The entry whose license text is open in the sheet. */
  val open: OssLicense? = null,
)

sealed interface LicensesUiEvent {
  data class Open(val entry: OssLicense) : LicensesUiEvent
  data object Dismiss : LicensesUiEvent
}

fun LicensesUiState.reduce(event: LicensesUiEvent): LicensesUiState = when (event) {
  is LicensesUiEvent.Open -> copy(open = event.entry)
  LicensesUiEvent.Dismiss -> copy(open = null)
}

// The revisions THIRD_PARTY_NOTICES.md names.
private const val SHEPRD_REVISION = "88a7ecf"
private const val THEMES_REVISION = "c379d7a"
private const val APACHE = "Apache-2.0"

/** rexc and the code adapted into it first, then the libraries; a group with nothing to list is left out. */
fun licenseGroups(version: String, sources: LicenseSources): ImmutableList<LicenseGroup> {
  val rexc = OssLicense("rexc", version, APACHE, sources.apache)
  val adapted = listOf(
    OssLicense(
      "Sheprd",
      SHEPRD_REVISION,
      APACHE,
      "Parts of rexc are adapted from Sheprd (https://github.com/sheprd-labs/sheprd), " +
        "Copyright 2026 Fabien Penso.\n\n${sources.apache}",
    ),
    // The notice is Markdown; its code fences are noise in a plain text view.
    OssLicense(
      "iTerm2-Color-Schemes",
      THEMES_REVISION,
      "MIT",
      sources.themesNotice.lines().filterNot { it.startsWith("```") }.joinToString("\n"),
    ),
  )
  return listOf(
    LicenseGroupKind.REXC to listOf(rexc),
    LicenseGroupKind.ADAPTED to adapted,
    LicenseGroupKind.ANDROID to sources.android,
    LicenseGroupKind.RUST to sources.rust,
  ).filter { (_, entries) -> entries.isNotEmpty() }
    .map { (kind, entries) -> LicenseGroup(kind, entries.toImmutableList()) }
    .toImmutableList()
}
