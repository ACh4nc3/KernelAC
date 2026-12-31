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
 * Resolves the latest release tag via github.com redirect and parses expanded_assets HTML.
 */
private suspend fun checkNewVersionViaWebFallback(): LatestVersionInfo = withContext(Dispatchers.IO) {
    val latestUrl = "https://github.com/ACh4nc3/KernelAC/releases/latest"
    val tag = runCatching {
        KacNetMirror.executeWithFallback(ksuApp.updateHttpClient, listOf(latestUrl)) { resp, _ ->
            val finalUrl = resp.request.url.toString()
            val marker = "/releases/tag/"
            val idx = finalUrl.indexOf(marker)
            if (idx >= 0) {
                finalUrl.substring(idx + marker.length).substringBefore('?').substringBefore('#')
            } else {
                // Mirror proxy may return HTML containing /releases/tag/vX.Y.Z without redirecting
                val body = resp.body.string()
                Regex("/ACh4nc3/KernelAC/releases/tag/(v[0-9A-Za-z._-]+)").find(body)?.groupValues?.getOrNull(1).orEmpty()
            }
        }
    }.getOrDefault("")
    if (tag.isBlank()) return@withContext LatestVersionInfo()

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
            changelog = "KernelAC $tag",
        )
    }
    LatestVersionInfo()
}
