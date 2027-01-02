package eu.kanade.tachiyomi.extension.all.test

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.SourceFactory
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.delay
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * SY-specific file
 * Sources for emulator tests. They are described by `test_data.json` in the app's files folder and never use the network.
 */
class SafeTestSources : SourceFactory {
    override fun createSources(): List<Source> = readSources(adult = false)
}

class AdultTestSources : SourceFactory {
    override fun createSources(): List<Source> = readSources(adult = true)
}

private fun readSources(adult: Boolean): List<Source> {
    val file = File(Injekt.get<Application>().filesDir, "test_data.json")
    return JSONObject(file.readText()).getJSONArray("sources").objects()
        .filter { it.optBoolean("adult") == adult }
        .map(::TestSource)
}

private fun JSONArray.objects(): List<JSONObject> = List(length(), ::getJSONObject)

class TestSource(private val config: JSONObject) : HttpSource() {

    override val id = config.getLong("id")
    override val name: String = config.getString("name")
    override val lang: String = config.optString("lang", "en")
    override val baseUrl = "https://$id.test.invalid"
    override val supportsLatest = true

    override val client: OkHttpClient by lazy {
        network.client.newBuilder().addInterceptor(::drawImage).build()
    }

    private val entries = config.getJSONArray("manga").objects()

    override suspend fun getPopularManga(page: Int): MangasPage {
        misbehave("popular")
        return MangasPage(entries.indices.map(::manga), hasNextPage = false)
    }

    override suspend fun getLatestUpdates(page: Int): MangasPage {
        misbehave("latest")
        return MangasPage(entries.indices.map(::manga), hasNextPage = false)
    }

    override suspend fun getSearchManga(page: Int, query: String, filters: FilterList): MangasPage {
        misbehave("search")
        val matches = entries.indices.map(::manga).filter { it.title.contains(query, ignoreCase = true) }
        return MangasPage(matches, hasNextPage = false)
    }

    override suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val index = manga.url.substringAfterLast('/').toInt()
        if (fetchDetails) misbehave("details")
        if (fetchChapters) misbehave("chapters")
        return SMangaUpdate(
            manga = if (fetchDetails) manga(index) else manga,
            chapters = if (fetchChapters) chapters(index) else chapters,
        )
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> {
        misbehave("pages")
        return List(PAGES_PER_CHAPTER) { Page(it, imageUrl = "$baseUrl${chapter.url}/${it + 1}.png") }
    }

    private fun manga(index: Int) = SManga.create().apply {
        url = "/manga/$index"
        title = entries[index].getString("title")
        author = "Test Author"
        description = "From $name"
        genre = "Test"
        status = SManga.ONGOING
        thumbnail_url = "$baseUrl$url/cover.png"
        initialized = true
    }

    private fun chapters(index: Int): List<SChapter> {
        return (entries[index].getInt("chapters") downTo 1).map { number ->
            SChapter.create().apply {
                url = "/manga/$index/$number"
                name = "Chapter $number"
                chapter_number = number.toFloat()
                date_upload = FIRST_UPLOAD + number * ONE_DAY
            }
        }
    }

    private suspend fun misbehave(action: String) {
        config.optJSONObject("delay")?.optLong(action)?.let { delay(it) }
        // Unlike a delay, this can't be cancelled, like an extension stuck in blocking code.
        config.optJSONObject("block")?.optLong(action)?.let { Thread.sleep(it) }
        config.optJSONObject("error")?.optString(action)?.ifEmpty { null }?.let { throw Exception(it) }
        // Like an extension calling code the app no longer has
        if (config.optString("outdated") == action) throw NoSuchMethodError("Test outdated")
    }

    private fun drawImage(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!request.url.host.endsWith(".test.invalid")) return chain.proceed(request)

        val label = request.url.encodedPath.removeSuffix(".png")
        val bitmap = Bitmap.createBitmap(600, 900, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            color = Color.WHITE
            textSize = 48f
        }
        Canvas(bitmap).apply {
            drawColor(Color.HSVToColor(floatArrayOf((label.hashCode() and 0xffff) % 360f, 0.6f, 0.5f)))
            drawText(name, 40f, 400f, paint)
            drawText(label, 40f, 480f, paint)
        }
        val png = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(png.toResponseBody("image/png".toMediaType()))
            .build()
    }

    private companion object {
        const val PAGES_PER_CHAPTER = 5
        const val ONE_DAY = 86_400_000L
        const val FIRST_UPLOAD = 1_735_689_600_000L // 2025-01-01
    }
}
