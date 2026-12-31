package me.weishu.kernelsu.ui.util

import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

enum class UpdateMirrorMode(val id: String) {
    AUTO("auto"),
    DIRECT("direct"),
    GH_PROXY("gh_proxy"),
    GHFAST("ghfast");

    companion object {
        fun fromId(id: String?): UpdateMirrorMode =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

object KacNetMirror {
    private val GITHUB_HOSTS = setOf(
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    private val MIRROR_PREFIXES = listOf(
        "https://gh-proxy.com/",
        "https://ghfast.top/",
    )

    fun currentMode(): UpdateMirrorMode =
        UpdateMirrorMode.fromId(SettingsRepositoryImpl().updateMirrorMode)

    fun isGithubUrl(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host?.lowercase() }.getOrNull() ?: return false
        return host in GITHUB_HOSTS
    }

    fun candidateUrls(originalUrl: String, mode: UpdateMirrorMode = currentMode()): List<String> {
        if (!isGithubUrl(originalUrl)) return listOf(originalUrl)
        return when (mode) {
            UpdateMirrorMode.DIRECT -> listOf(originalUrl)
            UpdateMirrorMode.GH_PROXY -> listOf("https://gh-proxy.com/$originalUrl", originalUrl)
            UpdateMirrorMode.GHFAST -> listOf("https://ghfast.top/$originalUrl", originalUrl)
            UpdateMirrorMode.AUTO -> buildList {
                add(originalUrl)
                MIRROR_PREFIXES.forEach { add("$it$originalUrl") }
            }
        }
    }

    fun preferredDownloadUrl(originalUrl: String, mode: UpdateMirrorMode = currentMode()): String =
        candidateUrls(originalUrl, mode).firstOrNull() ?: originalUrl

    /**
     * Executes a GET request trying candidate mirror URLs in order until one succeeds (HTTP 2xx).
     */
    fun <T> executeWithFallback(
        client: OkHttpClient,
        urls: List<String>,
        userAgent: String = "KernelAC/2.0",
        block: (Response, String) -> T,
    ): T {
        val expanded = urls.flatMap { candidateUrls(it) }.distinct()
        var lastError: Throwable? = null
        for (url in expanded) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        return block(resp, url)
                    }
                    lastError = IOException("HTTP ${resp.code}")
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IOException("网络请求失败")
    }

    fun formatNetworkError(error: Throwable?): String {
        if (error == null) return "网络异常"
        val msg = error.message.orEmpty()
        return when {
            error is UnknownHostException || msg.contains("Unable to resolve host", ignoreCase = true) ->
                "域名解析失败，请检查联网权限或代理分流"
            error is SocketTimeoutException || msg.contains("timeout", ignoreCase = true) ->
                "连接超时，可在设置中切换加速源"
            error is ConnectException || msg.contains("Connection reset", ignoreCase = true) ->
                "连接被重置，请切换网络或加速源"
            error is SSLException ->
                "TLS 握手失败，请检查系统时间或代理"
            msg.startsWith("HTTP ") ->
                "服务器返回 $msg"
            else ->
                msg.ifBlank { "网络请求失败" }
        }
    }
}
