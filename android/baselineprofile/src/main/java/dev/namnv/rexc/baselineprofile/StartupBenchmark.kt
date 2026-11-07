package dev.namnv.rexc.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Cold start to Home's first frame with one saved server (Home draws from the cached state while it
 * connects), without and with the Baseline Profile. Run on the rexc-bench emulator:
 * `ANDROID_SERIAL=emulator-5560 ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
 *  -Pandroid.testInstrumentationRunnerArguments.rexcServer=<address>`.
 */
@RunWith(Parameterized::class)
class StartupBenchmark(private val compilation: CompilationMode) {
  @get:Rule
  val rule = MacrobenchmarkRule()

  @Test
  fun cold() = rule.measureRepeated(
    packageName = PACKAGE,
    metrics = listOf(StartupTimingMetric()),
    compilationMode = compilation,
    startupMode = StartupMode.COLD,
    iterations = ITERATIONS,
    setupBlock = { pressHome() },
  ) {
    startActivityAndWait()
  }

  companion object {
    private const val ITERATIONS = 15

    @JvmStatic
    @Parameterized.Parameters(name = "{0}")
    fun modes(): List<CompilationMode> = listOf(
      CompilationMode.None(),
      CompilationMode.Partial(BaselineProfileMode.UseIfAvailable),
    )

    @JvmStatic
    @BeforeClass
    fun server() = uiDevice().ensureServer(benchServer)
  }
}
