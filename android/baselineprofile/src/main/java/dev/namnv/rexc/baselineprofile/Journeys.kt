package dev.namnv.rexc.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until

const val PACKAGE = "dev.namnv.rexc"
const val UI_TIMEOUT_MS = 15_000L

private val args get() = InstrumentationRegistry.getArguments()

/**
 * The Rex server the benchmarks talk to, from `-e rexcServer <address>` (Gradle:
 * `-Pandroid.testInstrumentationRunnerArguments.rexcServer=<address>`). Never a default: addresses
 * are personal and this repo is public.
 */
val benchServer: String
  get() = requireNotNull(args.getString("rexcServer")) { "Pass the Rex server: -e rexcServer <address>" }

/** The session on [benchServer] whose pane streams output (`-e rexcSession`, default rexc-test-bench). */
val benchSession: String get() = args.getString("rexcSession") ?: "rexc-test-bench"

fun uiDevice(): UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

/** [found], or a failure naming [what] with the screen at that moment saved on the device. */
private fun <T : Any> UiDevice.need(found: T?, what: String): T = found ?: run {
  executeShellCommand("screencap -p $FAIL_SCREEN")
  error("$what (screen: $FAIL_SCREEN)")
}

private const val FAIL_SCREEN = "/data/local/tmp/rexc-bench-fail.png"
private const val SHEET_SETTLE_MS = 600L
private const val SAVE_TRIES = 3

/** Leaves the app with [address] saved: a fresh install adds it through the Add server sheet. Ends stopped. */
fun UiDevice.ensureServer(address: String) {
  // Granted up front: on a first launch the permission prompt would cover Home.
  executeShellCommand("pm grant $PACKAGE android.permission.POST_NOTIFICATIONS")
  executeShellCommand("am start -W -n $PACKAGE/.MainActivity")
  // Home's top bar always has the Add server button, with or without saved servers.
  need(wait(Until.findObject(By.desc("Add server")), UI_TIMEOUT_MS), "Home did not show")
  waitForIdle()
  if (!hasObject(By.desc("Server menu"))) {
    findObject(By.desc("Add server")).click()
    // The label sits over the empty field, so a tap on it focuses the field.
    need(wait(Until.findObject(By.text("Address")), UI_TIMEOUT_MS), "No Address field").click()
    executeShellCommand("input text $address")
    // The keyboard covers the sheet's buttons; back closes it first, before the sheet.
    if (executeShellCommand("dumpsys input_method").contains("mInputShown=true")) pressBack()
    // The sheet opens half-expanded, its buttons below the fold: drag it up by its handle.
    findObject(By.desc("Drag handle"))?.visibleCenter?.let { swipe(it.x, it.y, it.x, displayHeight / 8, 10) }
    Thread.sleep(SHEET_SETTLE_MS)
    // A tap while the sheet still moves can miss, so a Save still on screen is tapped again.
    repeat(SAVE_TRIES) {
      if (hasObject(By.desc("Server menu"))) return@repeat
      need(wait(Until.findObject(By.text("Save")), UI_TIMEOUT_MS), "No Save button").click()
      // Saving probes the server first.
      wait(Until.hasObject(By.desc("Server menu")), UI_TIMEOUT_MS)
    }
    need(findObject(By.desc("Server menu")), "The server was not saved")
  }
  executeShellCommand("am force-stop $PACKAGE")
}

/** Opens the session labelled [label] from Home and waits until the terminal has replaced Home. */
fun MacrobenchmarkScope.openSession(label: String) {
  val row = device.wait(Until.findObject(By.text(label)), UI_TIMEOUT_MS)
  device.need(row, "No session \"$label\" on Home; create it on the bench server first").click()
  device.wait(Until.gone(By.desc("Server menu")), UI_TIMEOUT_MS)
  device.waitForIdle()
}
