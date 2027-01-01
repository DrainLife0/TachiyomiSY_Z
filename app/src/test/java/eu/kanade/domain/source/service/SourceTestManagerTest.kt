package eu.kanade.domain.source.service

import android.content.Context
import eu.kanade.domain.source.interactor.SourceTestResult
import eu.kanade.domain.source.interactor.TestSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.toast
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import tachiyomi.core.common.i18n.pluralStringResource
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.sy.SYMR
import tachiyomi.source.local.LocalSource
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SourceTestManagerTest {

    private val context: Context = mockk()
    private val testSource: TestSource = mockk()
    private val sourceManager: SourceManager = mockk()
    private val working = SourceTestResult.Working(1.seconds)

    private lateinit var preferences: SourcePreferences

    @BeforeEach
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mockkStatic("eu.kanade.tachiyomi.util.system.NetworkExtensionsKt")
        mockkStatic("eu.kanade.tachiyomi.util.system.ToastExtensionsKt")
        mockkStatic("tachiyomi.core.common.i18n.LocalizeKt")
        every { context.isOnline() } returns true
        every { context.toast(any<String>(), any(), any()) } returns mockk()
        every { context.pluralStringResource(any(), any(), *anyVararg()) } answers {
            val name = if (firstArg<Any>() == context && secondArg<Any>() == SYMR.plurals.source_test_suspended_count) {
                "suspended"
            } else {
                "restored"
            }
            "$name ${thirdArg<Int>()}"
        }

        preferences = SourcePreferences(InMemoryPreferenceStore())
        preferences.enabledLanguages.set(setOf("en"))
    }

    @AfterEach
    fun tearDown() {
        unmockkAll()
        Dispatchers.resetMain()
    }

    private fun source(id: Long, lang: String = "en"): Source = mockk {
        every { this@mockk.id } returns id
        every { this@mockk.lang } returns lang
    }

    private fun TestScope.manager(vararg results: Pair<Source, SourceTestResult>): SourceTestManager {
        coEvery { sourceManager.getVisibleSources() } returns results.map { it.first }
        results.forEach { (source, result) -> coEvery { testSource.await(source) } returns result }
        return SourceTestManager(
            context,
            TestScope(UnconfinedTestDispatcher(testScheduler)),
            sourceManager,
            preferences,
            testSource,
        )
    }

    @Test
    fun `failing sources are suspended, recovered ones restored, and the user is told`() = runTest {
        preferences.suspendedSources.set(setOf("2", "3"))

        manager(
            source(1) to SourceTestResult.TimedOut,
            source(2) to working,
            source(3) to SourceTestResult.NoResults,
            source(4) to working,
        ).start()

        assertEquals(setOf("1", "3"), preferences.suspendedSources.get())
        verify(exactly = 1) { context.toast("suspended 1\nrestored 1", any(), any()) }
    }

    @Test
    fun `nothing is announced when nothing changes`() = runTest {
        preferences.suspendedSources.set(setOf("1"))

        manager(source(1) to SourceTestResult.TimedOut, source(2) to working).start()

        verify(exactly = 0) { context.toast(any<String>(), any(), any()) }
    }

    @Test
    fun `nothing is suspended when no source answers`() = runTest {
        val manager = manager(
            source(1) to SourceTestResult.TimedOut,
            source(2) to SourceTestResult.Failed("no route"),
        )
        manager.start()

        assertTrue(manager.state.value.isInconclusive)
        assertFalse(manager.state.value.isRunning)
        assertEquals(emptySet<String>(), preferences.suspendedSources.get())
        assertEquals(0L, preferences.lastSourceTest.get())
    }

    @Test
    fun `nothing is tested offline`() = runTest {
        every { context.isOnline() } returns false

        manager(source(1) to SourceTestResult.TimedOut).start()

        coVerify(exactly = 0) { testSource.await(any()) }
    }

    @Test
    fun `the local source and sources the user turned off are not tested`() = runTest {
        preferences.disabledSources.set(setOf("2"))
        val enabled = source(1)

        manager(
            enabled to working,
            source(2) to working,
            source(3, lang = "fr") to working,
            source(LocalSource.ID, lang = "en") to working,
        ).start()

        coVerify(exactly = 1) { testSource.await(any()) }
        coVerify(exactly = 1) { testSource.await(enabled) }
        assertEquals(setOf("2"), preferences.disabledSources.get())
    }

    @Test
    fun `automatic tests are skipped when one ran recently`() = runTest {
        val manager = manager(source(1) to working)

        manager.onAppOpen()
        manager.onSearch()
        manager.onAppOpen()

        coVerify(exactly = 1) { testSource.await(any()) }
    }

    @Test
    fun `only the first search of the day runs a test`() = runTest {
        val manager = manager(source(1) to working)

        manager.onSearch()
        preferences.lastSourceTest.set(0L)
        manager.onSearch()

        coVerify(exactly = 1) { testSource.await(any()) }
    }

    @Test
    fun `cancelling stops the test without suspending anything`() = runTest {
        val stuck = source(1)
        val manager = manager(stuck to working, source(2) to SourceTestResult.TimedOut)
        coEvery { testSource.await(stuck) } coAnswers { awaitCancellation() }

        manager.start()
        assertTrue(manager.state.value.isRunning)
        manager.cancel()

        assertFalse(manager.state.value.isRunning)
        assertEquals(emptySet<String>(), preferences.suspendedSources.get())
    }
}
