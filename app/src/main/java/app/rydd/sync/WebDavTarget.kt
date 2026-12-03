package app.rydd.sync

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

class WebDavTarget(url: String, user: String, password: String) : SyncTarget {
    private val folder: HttpUrl = webDavFolder(url) ?: throw SyncException(SyncError.SERVER)
    private val auth = Credentials.basic(user, password)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun list(): List<String> {
        val listing = """<?xml version="1.0"?><d:propfind xmlns:d="DAV:"><d:prop><d:resourcetype/></d:prop></d:propfind>"""
        val propfind = request(folder).header("Depth", "1").method("PROPFIND", listing.toRequestBody("application/xml".toMediaType())).build()
        val names = send(propfind) { if (it.code == 404) null else webDavNames(ok(it).body.string()) }
        if (names != null) return names
        // first sync to this server, the folder isn't there yet
        send(request(folder).method("MKCOL", null).build()) { ok(it) }
        return emptyList()
    }

    override suspend fun read(name: String): String? = send(request(file(name)).get().build()) { response ->
        if (response.code == 404) null else ok(response).body.string()
    }

    override suspend fun write(name: String, text: String) {
        send(request(file(name)).put(text.toRequestBody("application/json".toMediaType())).build()) { ok(it) }
    }

    private fun file(name: String) = folder.newBuilder().addPathSegment(name).build()

    private fun request(url: HttpUrl) = Request.Builder().url(url).header("Authorization", auth)

    private fun ok(response: Response): Response = when {
        response.isSuccessful -> response
        response.code == 401 || response.code == 403 -> throw SyncException(SyncError.LOGIN)
        else -> throw SyncException(SyncError.SERVER)
    }

    private suspend fun <T> send(request: Request, handle: (Response) -> T): T = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use(handle)
        } catch (e: SyncException) {
            throw e
        } catch (e: IOException) {
            throw SyncException(SyncError.NETWORK, e)
        }
    }
}

// addresses typed by hand often leave out the https://
fun webDavFolder(url: String): HttpUrl? {
    val full = url.trim().let { if ("://" in it) it else "https://$it" }
    return (if (full.endsWith("/")) full else "$full/").toHttpUrlOrNull()
}

fun webDavNames(xml: String): List<String> =
    Regex("""<(?:[\w-]+:)?href>\s*([^<]+?)\s*</(?:[\w-]+:)?href>""").findAll(xml)
        .map { it.groupValues[1].trimEnd('/').substringAfterLast('/') }
        .map { URLDecoder.decode(it, "UTF-8") }
        .filter { it.isNotEmpty() }
        .toList()
