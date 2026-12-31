package me.weishu.kernelsu.ui.util

import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.data.registry.ExpectedFile
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.util.module.LatestVersionInfo
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

/**
 * @author weishu
 * @date 2023/6/22.
 */
suspend fun download(
    url: String,
    fileName: String,
    onDownloaded: (Uri) -> Unit = {},
    onDownloading: () -> Unit = {},
    onProgress: (Int) -> Unit = {},
    expected: ExpectedFile? = null,
    onFailed: (DownloadManager.DownloadState) -> Unit = {},
) {
    onDownloading()

    val downloadId = DownloadManager.enqueue(
        context = ksuApp,
        url = url,
        fileName = fileName,
        onCompleted = onDownloaded,
        expected = expected,
    )

    val finalState = DownloadManager.downloads
        .onEach { map -> map[downloadId]?.let { onProgress(it.progress) } }
        .first { map ->
            val status = map[downloadId]?.status
            status == DownloadManager.Status.COMPLETED ||
                status == DownloadManager.Status.FAILED
        }[downloadId]
    if (finalState?.status == DownloadManager.Status.FAILED) {
        withContext(Dispatchers.Main) { onFailed(finalState) }
    }
}

internal suspend fun isDownloadAvailable(uri: Uri): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        ksuApp.contentResolver.openFileDescriptor(uri, "r").use { it != null }
    }.getOrDefault(false)
}

suspend fun checkNewVersion(): LatestVersionInfo = runCatching {
    val apiResult = runCatching { checkNewVersionViaApi() }.getOrNull()
    if (apiResult != null && apiResult.versionCode > 0) {
        return@runCatching apiResult
    }
    checkNewVersionViaWebFallback()
}.getOrElse {
    if (it is CancellationException) throw it
    LatestVersionInfo()
}

private suspend fun checkNewVersionViaApi(): LatestVersionInfo {
    val url = "https://api.github.com/repos/ACh4nc3/KernelAC/releases/latest"
    val request = Request.Builder().url(url).build()
    val json = ksuApp.updateHttpClient.newCall(request).readJson(timeoutMillis = 5_000)
    val changelog = json.optString("body")

    val assets = json.getJSONArray("assets")
    val versionPattern = Regex("v(.+?)_(\\d+)-")
    for (i in 0 until assets.length()) {
        val asset = assets.getJSONObject(i)
        val name = asset.getString("name")
        if (!name.endsWith(".apk")) continue

        val match = versionPattern.find(name) ?: continue
        return LatestVersionInfo(
            versionCode = match.groupValues[2].toInt(),
            downloadUrl = KacNetMirror.preferredDownloadUrl(asset.getString("browser_download_url")),
            changelog = changelog,
        )
    }
    return LatestVersionInfo()
}

/**
 * Rate-limit-free fallback when api.github.com returns HTTP 403 on shared proxy IPs.
 * Resolves the latest release tag and full markdown changelog from github.com HTML,
 * then parses expanded_assets for the APK download URL.
 */
private suspend fun checkNewVersionViaWebFallback(): LatestVersionInfo = withContext(Dispatchers.IO) {
    val latestUrl = "https://github.com/ACh4nc3/KernelAC/releases/latest"
    val (tag, releasePageHtml) = runCatching {
        KacNetMirror.executeWithFallback(ksuApp.updateHttpClient, listOf(latestUrl)) { resp, _ ->
            val finalUrl = resp.request.url.toString()
            val body = resp.body.string()
            val marker = "/releases/tag/"
            val idx = finalUrl.indexOf(marker)
            val resolvedTag = if (idx >= 0) {
                finalUrl.substring(idx + marker.length).substringBefore('?').substringBefore('#')
            } else {
                Regex("/ACh4nc3/KernelAC/releases/tag/(v[0-9A-Za-z._-]+)").find(body)?.groupValues?.getOrNull(1).orEmpty()
            }
            resolvedTag to body
        }
    }.getOrDefault("" to "")
    if (tag.isBlank()) return@withContext LatestVersionInfo()

    val parsedChangelog = runCatching {
        extractChangelogFromReleaseHtml(releasePageHtml)
    }.getOrNull().orEmpty().ifBlank { "KernelAC $tag" }

    val assetsUrl = "https://github.com/ACh4nc3/KernelAC/releases/expanded_assets/$tag"
    val html = runCatching {
        KacNetMirror.executeWithFallback(ksuApp.updateHttpClient, listOf(assetsUrl)) { resp, _ ->
            resp.body.string()
        }
    }.getOrDefault("")
    if (html.isBlank()) return@withContext LatestVersionInfo()

    val hrefPattern = Regex("/ACh4nc3/KernelAC/releases/download/[^\"'<>\\s]+\\.apk")
    val versionPattern = Regex("v(.+?)_(\\d+)-")
    for (hrefMatch in hrefPattern.findAll(html)) {
        val path = hrefMatch.value
        val fileName = path.substringAfterLast('/')
        val verMatch = versionPattern.find(fileName) ?: continue
        val code = verMatch.groupValues[2].toIntOrNull() ?: continue
        return@withContext LatestVersionInfo(
            versionCode = code,
            downloadUrl = KacNetMirror.preferredDownloadUrl("https://github.com$path"),
            changelog = parsedChangelog,
        )
    }
    LatestVersionInfo()
}

private fun extractChangelogFromReleaseHtml(html: String): String {
    if (html.isBlank()) return ""
    val doc = Jsoup.parse(html)
    val md = doc.selectFirst("div.markdown-body") ?: return ""
    val sb = StringBuilder()

    fun appendInline(el: Element) {
        for (node in el.childNodes()) {
            when (node) {
                is TextNode -> sb.append(node.text())
                is Element -> when (node.normalName()) {
                    "code" -> sb.append('`').append(node.text()).append('`')
                    "strong", "b" -> sb.append("**").append(node.text()).append("**")
                    "br" -> sb.append('\n')
                    "ul", "ol" -> {} // handled by block walker
                    else -> appendInline(node)
                }
            }
        }
    }

    fun walkBlock(el: Element, indent: Int = 0) {
        for (child in el.children()) {
            when (child.normalName()) {
                "h1", "h2", "h3", "h4" -> {
                    val level = child.normalName().removePrefix("h").toIntOrNull()?.coerceIn(1, 4) ?: 2
                    sb.append("#".repeat(level)).append(' ').append(child.text().trim()).append("\n\n")
                }
                "p" -> {
                    appendInline(child)
                    sb.append("\n\n")
                }
                "ul", "ol" -> {
                    for (li in child.children()) {
                        if (li.normalName() != "li") continue
                        sb.append("  ".repeat(indent)).append("- ")
                        appendInline(li)
                        sb.append('\n')
                        for (sub in li.children()) {
                            if (sub.normalName() == "ul" || sub.normalName() == "ol") {
                                walkBlock(sub, indent + 1)
                            }
                        }
                    }
                    sb.append('\n')
                }
                else -> walkBlock(child, indent)
            }
        }
    }

    walkBlock(md)
    return sb.toString().replace(Regex("\n{3,}"), "\n\n").trim()
}
