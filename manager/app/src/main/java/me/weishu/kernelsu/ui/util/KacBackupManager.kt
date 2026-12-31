package me.weishu.kernelsu.ui.util

import android.content.Context
import android.net.Uri
import me.weishu.kernelsu.BuildConfig
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import me.weishu.kernelsu.ui.theme.KacThemeConfigBackup
import org.json.JSONArray
import org.json.JSONObject

data class KacBackupSummary(
    val shieldedCount: Int,
    val moduleSnapshotCount: Int,
    val themeRestored: Boolean,
)

/**
 * One-tap export & restore of KernelAC configuration:
 * Shield Scope package list, Theme & UI preferences, app settings, and module inventory snapshot.
 */
object KacBackupManager {

    fun exportToUri(context: Context, uri: Uri): Result<KacBackupSummary> = runCatching {
        val repo = SettingsRepositoryImpl()
        val hasRoot = rootAvailable()
        val shielded = if (hasRoot) KacShieldScope.loadShieldedPackages().sorted() else emptyList()
        val modulesJson = if (hasRoot) runCatching { JSONArray(listModules()) }.getOrDefault(JSONArray()) else JSONArray()

        val themeJson = JSONObject(
            KacThemeConfigBackup(
                uiMode = repo.uiMode,
                themeMode = repo.themeMode,
                miuixMonet = repo.miuixMonet,
                miuixPureBlack = repo.miuixPureBlack,
                keyColor = repo.keyColor,
                colorStyle = repo.colorStyle,
                colorSpec = repo.colorSpec,
                enableBlur = repo.enableBlur,
                enableFloatingBottomBar = repo.enableFloatingBottomBar,
                cardBackgroundAlphaPercent = repo.cardBackgroundAlphaPercent,
                customBackgroundBlurPercent = repo.customBackgroundBlurPercent,
                customBackgroundScrimPercent = repo.customBackgroundScrimPercent,
            ).toJsonString()
        )

        val settingsJson = JSONObject().apply {
            put("checkUpdate", repo.checkUpdate)
            put("checkModuleUpdate", repo.checkModuleUpdate)
            put("updateMirrorMode", repo.updateMirrorMode)
            put("enableNavigationBadge", repo.enableNavigationBadge)
            put("enableSwipeDismiss", repo.enableSwipeDismiss)
            put("pagerInterceptionMode", repo.pagerInterceptionMode)
            put("pageScale", repo.pageScale.toDouble())
            put("moduleDescriptionMaxLines", repo.moduleDescriptionMaxLines)
            put("useSoftReboot", repo.useSoftReboot)
            put("dismissSuitePrompt", repo.dismissSuitePrompt)
        }

        val moduleSnapshots = JSONArray()
        for (i in 0 until modulesJson.length()) {
            val m = modulesJson.optJSONObject(i) ?: continue
            moduleSnapshots.put(
                JSONObject().apply {
                    put("id", m.optString("id"))
                    put("name", m.optString("name"))
                    put("version", m.optString("version"))
                    put("enabled", m.optBoolean("enabled", true))
                }
            )
        }

        val root = JSONObject().apply {
            put("format", "kac_backup_v2")
            put("appVersion", BuildConfig.VERSION_NAME)
            put("exportedAt", System.currentTimeMillis())
            put("shieldedPackages", JSONArray(shielded))
            put("theme", themeJson)
            put("settings", settingsJson)
            put("modulesSnapshot", moduleSnapshots)
        }

        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("无法写入文件")

        KacBackupSummary(
            shieldedCount = shielded.size,
            moduleSnapshotCount = moduleSnapshots.length(),
            themeRestored = true,
        )
    }

    fun importFromUri(context: Context, uri: Uri): Result<KacBackupSummary> = runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("无法读取文件")
        val root = JSONObject(raw)
        val format = root.optString("format")
        if (format != "kac_backup_v2" && !root.has("shieldedPackages") && !root.has("theme")) {
            error("无效的备份文件")
        }

        val repo = SettingsRepositoryImpl()
        var themeRestored = false

        root.optJSONObject("theme")?.let { t ->
            KacThemeConfigBackup.fromJsonString(t.toString())?.let { cfg ->
                repo.uiMode = cfg.uiMode
                repo.themeMode = cfg.themeMode
                repo.miuixMonet = cfg.miuixMonet
                repo.miuixPureBlack = cfg.miuixPureBlack
                repo.keyColor = cfg.keyColor
                repo.colorStyle = cfg.colorStyle
                repo.colorSpec = cfg.colorSpec
                repo.enableBlur = cfg.enableBlur
                repo.enableFloatingBottomBar = cfg.enableFloatingBottomBar
                repo.cardBackgroundAlphaPercent = cfg.cardBackgroundAlphaPercent
                repo.customBackgroundBlurPercent = cfg.customBackgroundBlurPercent
                repo.customBackgroundScrimPercent = cfg.customBackgroundScrimPercent
                themeRestored = true
            }
        }

        root.optJSONObject("settings")?.let { s ->
            if (s.has("checkUpdate")) repo.checkUpdate = s.optBoolean("checkUpdate", true)
            if (s.has("checkModuleUpdate")) repo.checkModuleUpdate = s.optBoolean("checkModuleUpdate", true)
            if (s.has("updateMirrorMode")) repo.updateMirrorMode = s.optString("updateMirrorMode", "auto")
            if (s.has("enableNavigationBadge")) repo.enableNavigationBadge = s.optBoolean("enableNavigationBadge", true)
            if (s.has("enableSwipeDismiss")) repo.enableSwipeDismiss = s.optBoolean("enableSwipeDismiss", true)
            if (s.has("pagerInterceptionMode")) repo.pagerInterceptionMode = s.optInt("pagerInterceptionMode", 1)
            if (s.has("pageScale")) repo.pageScale = s.optDouble("pageScale", 1.0).toFloat()
            if (s.has("moduleDescriptionMaxLines")) repo.moduleDescriptionMaxLines = s.optInt("moduleDescriptionMaxLines", 4)
            if (s.has("useSoftReboot")) repo.useSoftReboot = s.optBoolean("useSoftReboot", false)
            if (s.has("dismissSuitePrompt")) repo.dismissSuitePrompt = s.optBoolean("dismissSuitePrompt", false)
        }

        var restoredShielded = 0
        val hasRoot = rootAvailable()
        val pkgsArr = root.optJSONArray("shieldedPackages")
        if (hasRoot && pkgsArr != null && pkgsArr.length() > 0) {
            val pm = context.packageManager
            for (i in 0 until pkgsArr.length()) {
                val pkg = pkgsArr.optString(i).trim()
                if (pkg.isEmpty()) continue
                val uid = runCatching { pm.getApplicationInfo(pkg, 0).uid }.getOrNull() ?: continue
                if (KacShieldScope.setAppShielded(pkg, uid, true)) {
                    restoredShielded++
                }
            }
        }

        val snapshotCount = root.optJSONArray("modulesSnapshot")?.length() ?: 0
        KacBackupSummary(
            shieldedCount = restoredShielded,
            moduleSnapshotCount = snapshotCount,
            themeRestored = themeRestored,
        )
    }
}
