package eu.kanade.tachiyomi.ui.browse.migration.sources

import eu.kanade.domain.source.interactor.SourceTestResult
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.model.Source
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 */
class MigrateSourceTestOrderTest {

    private val sources = listOf(1L, 2L, 3L, 4L)
        .map { Source(it, "en", "Source $it", supportsLatest = true, isStub = false) to 1L }

    private val results = mapOf(
        1L to SourceTestResult.Working(1.seconds),
        2L to SourceTestResult.TimedOut,
        4L to SourceTestResult.NoResults,
    )

    private fun order(test: MigrateSourceViewModel.SourceTest) = test.withFailedFirst(sources).map { it.first.id }

    @Test
    fun `failing sources come first and the chosen order is kept otherwise`() {
        order(MigrateSourceViewModel.SourceTest(results = results)) shouldBe listOf(2L, 4L, 1L, 3L)
    }

    @Test
    fun `the list stays put during the test`() {
        order(MigrateSourceViewModel.SourceTest(results = results, isRunning = true)) shouldBe listOf(1L, 2L, 3L, 4L)
    }
}
