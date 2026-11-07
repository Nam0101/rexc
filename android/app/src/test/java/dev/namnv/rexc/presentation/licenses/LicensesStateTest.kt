package dev.namnv.rexc.presentation.licenses

import dev.namnv.rexc.data.LicenseSources
import dev.namnv.rexc.data.OssLicense
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LicensesStateTest {
  private val compose = OssLicense("Compose UI", "1.12.0", "Apache-2.0", "APACHE")
  private val tokio = OssLicense("tokio", "1.48.0", "MIT", "MIT text")
  private val notice = "# Bundled Theme Attribution\n\n```text\nMIT License\n```"

  private fun sources(android: List<OssLicense> = listOf(compose), rust: List<OssLicense> = listOf(tokio)) =
    LicenseSources(apache = "Apache License", themesNotice = notice, android = android, rust = rust)

  @Test
  fun licenseGroups_putsRexcAndAdaptedCodeBeforeTheLibraries() {
    val groups = licenseGroups("1.2.3", sources())
    assertEquals(
      listOf(LicenseGroupKind.REXC, LicenseGroupKind.ADAPTED, LicenseGroupKind.ANDROID, LicenseGroupKind.RUST),
      groups.map { it.kind },
    )
    assertEquals(OssLicense("rexc", "1.2.3", "Apache-2.0", "Apache License"), groups[0].entries.single())
    assertEquals(listOf(compose), groups[2].entries)
    assertEquals(listOf(tokio), groups[3].entries)
  }

  @Test
  fun licenseGroups_adaptedCodeNamesSheprdAndTheThemes() {
    val (sheprd, themes) = licenseGroups("1.2.3", sources())[1].entries
    assertEquals("Sheprd" to "Apache-2.0", sheprd.name to sheprd.license)
    assertTrue(sheprd.text.endsWith("Apache License"))
    assertEquals("iTerm2-Color-Schemes" to "MIT", themes.name to themes.license)
    assertFalse("```" in themes.text)
    assertTrue("MIT License" in themes.text)
  }

  @Test
  fun licenseGroups_leavesOutAnEmptyGroup() {
    val kinds = licenseGroups("1.2.3", sources(rust = emptyList())).map { it.kind }
    assertEquals(listOf(LicenseGroupKind.REXC, LicenseGroupKind.ADAPTED, LicenseGroupKind.ANDROID), kinds)
  }

  @Test
  fun reduce_opensAndDismissesTheSheet() {
    val opened = LicensesUiState().reduce(LicensesUiEvent.Open(tokio))
    assertEquals(tokio, opened.open)
    assertNull(opened.reduce(LicensesUiEvent.Dismiss).open)
  }
}
