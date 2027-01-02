package eu.kanade.tachiyomi.source

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.source.service.SourceIncompatibleException
import java.io.IOException
import java.util.concurrent.CountDownLatch
import kotlin.time.Duration.Companion.seconds

/**
 * SY-specific file
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SourceTimeoutTest {

    @Test
    fun `an answer within the limit is returned`() = runTest {
        val answer = withSourceTimeout(StandardTestDispatcher(testScheduler)) {
            delay(9.seconds)
            "answer"
        }

        assertEquals("answer", answer)
    }

    @Test
    fun `a source that doesn't answer is given up on after 10 seconds`() = runTest {
        var isCancelled = false
        val result = runCatching {
            withSourceTimeout(StandardTestDispatcher(testScheduler)) {
                try {
                    awaitCancellation()
                } finally {
                    isCancelled = true
                }
            }
        }
        runCurrent()

        assertInstanceOf(SourceTimeoutException::class.java, result.exceptionOrNull())
        assertEquals(10.seconds.inWholeMilliseconds, currentTime)
        assertTrue(isCancelled)
    }

    @Test
    fun `a source that blocks its thread doesn't hold up the caller`() = runTest {
        val release = CountDownLatch(1)
        val result = runCatching {
            withSourceTimeout(Dispatchers.IO) { release.await() }
        }
        release.countDown()

        assertInstanceOf(SourceTimeoutException::class.java, result.exceptionOrNull())
    }

    @Test
    fun `errors from the source are passed on`() = runTest {
        val result = runCatching {
            withSourceTimeout<String>(StandardTestDispatcher(testScheduler)) { throw IOException("HTTP error 503") }
        }

        assertInstanceOf(IOException::class.java, result.exceptionOrNull())
    }

    @Test
    fun `an outdated extension fails like any other source`() = runTest {
        val result = runCatching {
            withSourceTimeout<String>(StandardTestDispatcher(testScheduler)) { throw NoSuchMethodError("getMainThread") }
        }

        assertInstanceOf(SourceIncompatibleException::class.java, result.exceptionOrNull())
    }

    @Test
    fun `a source cancelling its own request fails like any other source`() = runTest {
        val result = runCatching {
            withSourceTimeout<String>(StandardTestDispatcher(testScheduler)) {
                withTimeout(5.seconds) { awaitCancellation() }
            }
        }

        assertInstanceOf(IOException::class.java, result.exceptionOrNull())
    }

    @Test
    fun `cancelling the caller cancels the request`() = runTest {
        var isCancelled = false
        val caller = launch {
            withSourceTimeout<String>(StandardTestDispatcher(testScheduler)) {
                try {
                    awaitCancellation()
                } finally {
                    isCancelled = true
                }
            }
        }
        runCurrent()

        caller.cancel()
        runCurrent()

        assertTrue(isCancelled)
    }

    @Test
    fun `waiting for a free thread doesn't count`() {
        val singleThread = Dispatchers.IO.limitedParallelism(1)
        runTest {
            val release = CountDownLatch(1)
            val blocking = async { runCatching { withSourceTimeout(singleThread) { release.await() } } }
            val waiting = async { withSourceTimeout(singleThread) { "answer" } }
            runCurrent()
            blocking.await()
            runCurrent()

            assertTrue(waiting.isActive)
            waiting.cancel()
            release.countDown()
        }
    }

    @Test
    fun `sources that block their thread leave their place to the next one`() = runTest {
        val release = CountDownLatch(1)
        val queue = SourceQueue()
        val blocking = List(SourceQueue.PARALLEL_SOURCES) {
            async { runCatching { queue.ask { release.await() } } }
        }
        runCurrent()
        val nextStarted = CompletableDeferred<Unit>()
        launch { runCatching { queue.ask { nextStarted.complete(Unit) } } }

        nextStarted.await()
        blocking.awaitAll().forEach {
            assertInstanceOf(SourceTimeoutException::class.java, it.exceptionOrNull())
        }
        release.countDown()
    }
}
