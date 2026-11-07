package dev.namnv.rexc.data

import android.content.Context
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withJson
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.namnv.rexc.R
import dev.namnv.rexc.core.dispatcher.AppCoroutineDispatchers
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

/** One piece of code the app ships and the license it ships under. [license] names it, [text] is the full terms. */
data class OssLicense(val name: String, val version: String?, val license: String, val text: String)

/** Everything the licenses screen lists, read from the APK: the generated library data and rexc's own texts. */
data class LicenseSources(
  /** The repo's `LICENSE`: the stock Apache License 2.0. */
  val apache: String,
  /** `crates/rexc-term/themes/NOTICE.md`: the themes' origin and MIT text. */
  val themesNotice: String,
  val android: List<OssLicense>,
  val rust: List<OssLicense>,
)

private const val TEXT_SEPARATOR = "\n\n----\n\n"

// The part of cargo-about's `--format json` output the screen needs.
@Serializable
private class RustReport(val licenses: List<RustLicense> = emptyList())

@Serializable
private class RustLicense(
  val id: String,
  val text: String,
  @SerialName("used_by") val usedBy: List<RustUse> = emptyList(),
)

@Serializable
private class RustUse(val crate: RustCrate)

/** [source] is null for path crates: rexc's own, listed on their own. */
@Serializable
private class RustCrate(val name: String, val version: String, val source: String? = null)

private val json = Json { ignoreUnknownKeys = true }

/**
 * The crates in cargo-about's JSON report, one per name and version, sorted by name. A crate under
 * several licenses (or several copies of one, with different copyright lines) lists each once.
 */
fun parseRustLicenses(report: String): List<OssLicense> {
  val byCrate = linkedMapOf<Pair<String, String>, MutableList<RustLicense>>()
  json.decodeFromString(RustReport.serializer(), report).licenses.forEach { license ->
    license.usedBy.map { it.crate }.filter { it.source != null }.forEach { crate ->
      byCrate.getOrPut(crate.name to crate.version) { mutableListOf() } += license
    }
  }
  return byCrate.map { (crate, licenses) ->
    OssLicense(
      name = crate.first,
      version = crate.second,
      license = licenses.map { it.id }.distinct().joinToString(", "),
      text = licenses.map { it.text }.distinct().joinToString(TEXT_SEPARATOR),
    )
  }.sortedBy { it.name.lowercase() }
}

/** An AboutLibraries entry as a row; a license without bundled text points at its URL. */
private fun Library.toOssLicense() = OssLicense(
  name = name,
  version = artifactVersion,
  license = licenses.joinToString(", ") { it.spdxId ?: it.name },
  text = licenses.mapNotNull { it.licenseContent ?: it.url }.joinToString(TEXT_SEPARATOR),
)

/** Reads the license data bundled in the APK. */
class LicensesRepository @Inject constructor(
  @ApplicationContext private val context: Context,
  private val dispatchers: AppCoroutineDispatchers,
) {
  suspend fun load(): LicenseSources = withContext(dispatchers.io) {
    LicenseSources(
      apache = asset("LICENSE"),
      themesNotice = asset("themes-NOTICE.md"),
      android = Libs.Builder().withJson(context, R.raw.aboutlibraries).build().libraries.map { it.toOssLicense() },
      rust = asset("rust-licenses.json").takeIf { it.isNotEmpty() }?.let(::parseRustLicenses).orEmpty(),
    )
  }

  /** `scripts/build-android.sh` writes these; a build without them shows the rest. */
  private fun asset(name: String): String = try {
    context.assets.open(name).bufferedReader().use { it.readText() }
  } catch (e: IOException) {
    Timber.w(e, "Missing license asset %s", name)
    ""
  }
}
