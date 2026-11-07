package dev.namnv.rexc.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code a cold start, Home and a streaming terminal run, so release builds can precompile it.
 * Run `./gradlew :app:generateBaselineProfile -Pandroid.testInstrumentationRunnerArguments.rexcServer=<address>`
 * (on the headless emulator the build starts itself; see this module's build file). That server needs the
 * session named by `rexcSession` (default rexc-test-bench) printing output. Without `rexcServer` it records
 * Home and the Add server sheet only.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
  @get:Rule
  val rule = BaselineProfileRule()

  private val server: String? = InstrumentationRegistry.getArguments().getString("rexcServer")

  @Before
  fun addServer() {
    server?.let { uiDevice().ensureServer(it) }
  }

  @Test
  fun startupAndFirstSession() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
    pressHome()
    startActivityAndWait()
    device.wait(Until.hasObject(By.desc("Add server")), UI_TIMEOUT_MS)
    if (server != null) streamAndScroll() else openAndCloseServerEditor()
  }

  /** The terminal drawing streamed output and a fling back through it. */
  private fun MacrobenchmarkScope.streamAndScroll() {
    openSession(benchSession)
    Thread.sleep(TERMINAL_SETTLE_MS)
    val x = device.displayWidth / 2
    device.swipe(x, device.displayHeight / 4, x, device.displayHeight / 2, FLING_STEPS)
    device.waitForIdle()
  }

  /** No server yet (a fresh emulator): the editor sheet is the next screen a user meets. */
  private fun MacrobenchmarkScope.openAndCloseServerEditor() {
    device.findObject(By.desc("Add server"))?.click()
    device.wait(Until.hasObject(By.text("Address")), UI_TIMEOUT_MS)
    device.pressBack()
    device.waitForIdle()
  }

  private companion object {
    const val TERMINAL_SETTLE_MS = 2_000L
    const val FLING_STEPS = 8
  }
}
