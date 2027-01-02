package eu.kanade.tachiyomi.ui.browse.source

import eu.kanade.domain.source.interactor.SourceTestResult
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Source
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 */
class SourceTestStateTest {

    private val working = SourceTestResult.Working(1.seconds)

    private fun stoppedState(vararg results: Pair<Long, SourceTestResult>) = SourceTestViewModel.State(
        sources = listOf(1L, 2L, 3L).map { Source(it, "en", "Source $it", supportsLatest = true, isStub = false) },
        results = results.toMap(),
        isRunning = true,
    ).stopped()

    @Test
    fun `every source failing points to the connection`() {
        stoppedState(1L to SourceTestResult.TimedOut, 2L to SourceTestResult.TimedOut, 3L to SourceTestResult.TimedOut)
            .isInconclusive shouldBe true
    }

    @Test
    fun `a cancelled test doesn't blame the connection`() {
        stoppedState(1L to SourceTestResult.TimedOut).isInconclusive shouldBe false
    }

    @Test
    fun `failing sources come first and working ones last, even when cancelled`() {
        stoppedState(1L to working, 3L to SourceTestResult.TimedOut).sources?.map { it.id } shouldBe listOf(3L, 2L, 1L)
    }
}
