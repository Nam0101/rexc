package dev.namnv.rexc.baselineprofile

import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frames while a pane streams output (the bench session prints without pause), then while the user
 * flings back through the scrollback and down again. Setup opens the pane fresh each iteration.
 */
@RunWith(AndroidJUnit4::class)
class TerminalBenchmark {
  @get:Rule
  val rule = MacrobenchmarkRule()

  @Test
  fun streamAndScroll() = rule.measureRepeated(
    packageName = PACKAGE,
    metrics = listOf(FrameTimingMetric()),
    iterations = ITERATIONS,
    // No startupMode: with one the library kills the app after setup, before the measured part.
    setupBlock = {
      killProcess()
      startActivityAndWait()
      openSession(benchSession)
    },
  ) {
    Thread.sleep(STREAM_MS)
    val x = device.displayWidth / 2
    val top = device.displayHeight / 4
    val bottom = device.displayHeight / 2
    repeat(FLINGS) {
      device.swipe(x, top, x, bottom, FLING_STEPS)
      device.waitForIdle()
    }
    repeat(FLINGS) {
      device.swipe(x, bottom, x, top, FLING_STEPS)
      device.waitForIdle()
    }
  }

  companion object {
    private const val ITERATIONS = 8
    private const val STREAM_MS = 4_000L
    private const val FLINGS = 3
    private const val FLING_STEPS = 8

    @JvmStatic
    @BeforeClass
    fun server() = uiDevice().ensureServer(benchServer)
  }
}
