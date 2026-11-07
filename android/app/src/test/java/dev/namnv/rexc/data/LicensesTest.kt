package dev.namnv.rexc.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LicensesTest {
  private val registry = "registry+https://github.com/rust-lang/crates.io-index"

  private fun crate(name: String, version: String, source: String? = registry) =
    """{"crate":{"name":"$name","version":"$version","source":${source?.let { "\"$it\"" } ?: "null"},""" +
      """"license":"MIT","authors":[],"dependencies":[]},"path":null}"""

  private val tokio = crate("tokio", "1.48.0")
  private val rexcCore = crate("rexc-core", "0.1.0", source = null)
  private val ring = crate("ring", "0.17.14")
  private val base64 = crate("Base64", "0.22.1")

  // The shape `cargo about generate --format json` writes, trimmed to a few crates.
  private val report = """
    {
      "overview": [{"name": "Apache License 2.0", "id": "Apache-2.0", "count": 2, "indices": [0], "text": "A"}],
      "licenses": [
        {
          "name": "Apache License 2.0", "id": "Apache-2.0", "first_of_kind": true, "text": "APACHE",
          "source_path": null,
          "used_by": [$tokio, $rexcCore, $ring]
        },
        {
          "name": "ISC License", "id": "ISC", "first_of_kind": true, "text": "ISC one",
          "source_path": null, "used_by": [$ring]
        },
        {
          "name": "ISC License", "id": "ISC", "first_of_kind": false, "text": "ISC two",
          "source_path": null, "used_by": [$ring, $base64]
        }
      ],
      "crates": [{"package": {"name": "tokio"}, "license": "MIT"}]
    }
  """.trimIndent()

  @Test
  fun parseRustLicenses_listsEachCrateOnceSortedByName() {
    val crates = parseRustLicenses(report)
    assertEquals(listOf("Base64", "ring", "tokio"), crates.map { it.name })
    assertEquals(OssLicense("tokio", "1.48.0", "Apache-2.0", "APACHE"), crates.last())
  }

  @Test
  fun parseRustLicenses_dropsRexcOwnPathCrates() {
    assertTrue(parseRustLicenses(report).none { it.name == "rexc-core" })
  }

  @Test
  fun parseRustLicenses_joinsEveryLicenseOfACrate() {
    val ring = parseRustLicenses(report).single { it.name == "ring" }
    assertEquals("0.17.14", ring.version)
    assertEquals("Apache-2.0, ISC", ring.license)
    assertEquals(listOf("APACHE", "ISC one", "ISC two"), ring.text.split("\n\n----\n\n"))
  }

  @Test
  fun parseRustLicenses_emptyReportHasNoCrates() {
    assertEquals(emptyList(), parseRustLicenses("""{"overview":[],"licenses":[],"crates":[]}"""))
  }
}
