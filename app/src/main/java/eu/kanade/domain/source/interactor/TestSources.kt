package eu.kanade.domain.source.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.source.ExtensionQueue
import eu.kanade.tachiyomi.source.sourceDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import tachiyomi.domain.source.service.SourceManager

/**
 * SY-specific file
 * Tests several sources at once, and hands over each result as soon as it's known.
 */
@Inject
class TestSources(
    private val sourceManager: SourceManager,
    private val testSource: TestSource,
    private val extensionManager: ExtensionManager,
) {

    suspend fun await(sourceIds: List<Long>, onResult: (sourceId: Long, SourceTestResult) -> Unit) {
        val extensionQueue = ExtensionQueue(extensionManager)
        val semaphore = Semaphore(CONCURRENT_TESTS)
        coroutineScope {
            sourceIds.forEach { sourceId ->
                launch {
                    // The extension's place comes first, so that waiting for it doesn't take one from the others
                    val result = extensionQueue.withPlace(sourceId) {
                        semaphore.withPermit {
                            testSource.await(sourceManager.getOrStub(sourceId), sourceDispatcher)
                        }
                    }
                    onResult(sourceId, result)
                }
            }
        }
    }

    private companion object {
        const val CONCURRENT_TESTS = 10
    }
}
