package me.weishu.kernelsu.ui.util

import android.content.pm.PackageManager
import android.util.Base64
import androidx.compose.runtime.Immutable
import com.topjohnwu.superuser.ShellUtils
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.ksuApp
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class ShieldEngineStatus(
    val hasRoot: Boolean = false,
    val nativeStealthEnabled: Boolean = true,
    val selinuxHideActive: Boolean = false,
    val verifiedBootAligned: Boolean = false,
    val kernelUmountActive: Boolean = false,
    val hmaDetected: Boolean = false,
    val trickyStoreDetected: Boolean = false,
)

/**
 * KernelAC (KAC) Per-App Shield Scope Engine.
 *
 * Designed for zero-module out-of-the-box usage:
 * - Persists user-checked target apps under /data/adb/kac/shield_apps.txt
 * - Enforces KernelAC native per-app isolation (non-root profile + kernel module umount)
 * - Coordinates with ksud's native post-fs-data Verified Boot alignment, 5-path SELinux hide,
 *   and SELinux AVC dontaudit silence
 * - Automatically bridges optional ecosystem tools (HMA-OSS / TrickyStore) ONLY when present
 *   on the device, while remaining 100% functional with zero third-party modules installed.
 */
object KacShieldScope {
    const val KAC_DIR = "/data/adb/kac"
    const val STEALTH_DISABLED_PATH = "$KAC_DIR/stealth_disabled"
    const val SHIELD_APPS_PATH = "$KAC_DIR/shield_apps.txt"

    private const val TRICKY_STORE_TARGET = "/data/adb/tricky_store/target.txt"
    private const val SOTER_PACKAGE = "com.tencent.soter.soterserver"

    private val SOTER_KEEP_APPS = setOf(
        "com.tencent.mm",
        "com.eg.android.AlipayGphone",
        SOTER_PACKAGE,
    )

    private val DETECTOR_A11Y_HIDE_APPS = setOf(
        "com.maple.detect",
        "com.chunqiunativecheck",
        "chunqiu.safe.detector",
        "luna.safe.luna",
        "icu.nullptr.applistdetector",
        "io.github.vvb2060.mahoshojo",
        "com.zhenxi.hunter",
        "com.eltavine.duckdetector",
    )

    private val HIDDEN_TOOL_PACKAGES = listOf(
        "me.weishu.kernelsu",
        "bin.mt.plus",
        "bin.mt.plus.canary",
        "com.omarea.vtools",
        "org.frknkrc44.hma_oss",
        "com.tsng.hidemyapplist",
        "io.github.vvb2060.keyattestation",
    )

    fun isNativeStealthEnabled(): Boolean {
        val out = ShellUtils.fastCmd(KsuCli.SHELL, "[ -f $STEALTH_DISABLED_PATH ] && echo 0 || echo 1")
        return out.trim() != "0"
    }

    fun setNativeStealthEnabled(enabled: Boolean): Boolean {
        val cmd = if (enabled) {
            "mkdir -p $KAC_DIR && rm -f $STEALTH_DISABLED_PATH"
        } else {
            "mkdir -p $KAC_DIR && touch $STEALTH_DISABLED_PATH"
        }
        val ok = KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
        if (ok && enabled) {
            KacEnvGuard.hardenNow(true)
        }
        return ok
    }

    fun getEngineStatus(hasRoot: Boolean): ShieldEngineStatus {
        if (!hasRoot) return ShieldEngineStatus(hasRoot = false)
        val selinuxHide = runCatching { Natives.isManager && Natives.isSelinuxHideEnabled() }.getOrDefault(false)
        val kernelUmount = runCatching { Natives.isManager && Natives.isKernelUmountEnabled() }.getOrDefault(false)

        val script = """
            echo "STEALTH=${'$'}([ -f $STEALTH_DISABLED_PATH ] && echo 0 || echo 1)"
            echo "VBS=${'$'}(getprop ro.boot.verifiedbootstate 2>/dev/null)"
            echo "LOCK=${'$'}(getprop ro.boot.flash.locked 2>/dev/null)"
            echo "HMA=${'$'}(ls /data/misc/hide_my_applist_*/config.json 2>/dev/null | head -n 1)"
            echo "TS=${'$'}([ -f $TRICKY_STORE_TARGET ] && echo 1 || echo 0)"
        """.trimIndent()

        val lines = runCatching {
            KsuCli.SHELL.newJob().add(script).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        val map = HashMap<String, String>()
        for (line in lines) {
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }

        val vbs = map["VBS"].orEmpty()
        val lock = map["LOCK"].orEmpty()
        val vbAligned = (vbs.isEmpty() || vbs == "green") && (lock.isEmpty() || lock == "1")

        return ShieldEngineStatus(
            hasRoot = true,
            nativeStealthEnabled = map["STEALTH"] != "0",
            selinuxHideActive = selinuxHide,
            verifiedBootAligned = vbAligned,
            kernelUmountActive = kernelUmount,
            hmaDetected = !map["HMA"].isNullOrEmpty(),
            trickyStoreDetected = map["TS"] == "1",
        )
    }

    fun loadShieldedPackages(): Set<String> {
        val result = linkedSetOf<String>()

        // 1. Primary source: KernelAC native shield list
        val kacLines = runCatching {
            KsuCli.SHELL.newJob()
                .add("[ -f $SHIELD_APPS_PATH ] && cat $SHIELD_APPS_PATH")
                .to(ArrayList<String>(), null)
                .exec()
                .out
        }.getOrDefault(emptyList())

        for (raw in kacLines) {
            val pkg = raw.trim()
            if (pkg.isNotEmpty() && !pkg.startsWith("#")) {
                result.add(pkg)
            }
        }

        // 2. First-run bootstrap: if shield_apps.txt does not exist yet and user already
        //    configured HMA-OSS scopes, import them automatically so existing setups stay seamless.
        if (result.isEmpty()) {
            val fileExists = ShellUtils.fastCmd(KsuCli.SHELL, "[ -f $SHIELD_APPS_PATH ] && echo 1 || echo 0").trim() == "1"
            if (!fileExists) {
                val hmaScopes = readHmaScopedPackages()
                if (hmaScopes.isNotEmpty()) {
                    result.addAll(hmaScopes)
                    saveShieldedPackages(result)
                }
            }
        }

        return result
    }

    fun getShieldedCount(): Int {
        val out = ShellUtils.fastCmd(
            KsuCli.SHELL,
            "[ -f $SHIELD_APPS_PATH ] && grep -cve '^\\s*$' $SHIELD_APPS_PATH 2>/dev/null || echo 0"
        )
        return out.trim().toIntOrNull() ?: 0
    }

    /**
     * Ensures every currently shielded non-payment app has Soter + io.kac.core isolation
     * applied inside HMA-OSS (if HMA-OSS is installed on the device).
     */
    fun syncAllShieldedSoterHmaIfPresent() {
        val pkgs = loadShieldedPackages()
        for (pkg in pkgs) {
            try {
                syncHmaScopeIfPresent(pkg, true)
                syncTrickyStoreTargetIfPresent(pkg, true)
            } catch (_: Throwable) {
            }
        }
    }

    fun setAppShielded(packageName: String, uid: Int, enabled: Boolean): Boolean {
        val current = loadShieldedPackages().toMutableSet()
        if (enabled) {
            current.add(packageName)
        } else {
            current.remove(packageName)
        }

        val saved = saveShieldedPackages(current)
        if (!saved) return false

        // 1. Apply KernelAC native kernel-level app isolation (works with ZERO third-party modules)
        try {
            if (Natives.isManager && uid >= 10000) {
                val profile = Natives.getAppProfile(packageName, uid)
                val updated = if (enabled) {
                    profile.copy(
                        allowSu = false,
                        nonRootUseDefault = false,
                        umountModules = true,
                    )
                } else {
                    profile.copy(
                        nonRootUseDefault = true,
                    )
                }
                Natives.setAppProfile(updated)
            }
        } catch (_: Throwable) {
        }

        // 2. Ensure KernelAC native guard & selinux_hide are active when user shields an app
        if (enabled) {
            try {
                if (Natives.isManager && !Natives.isSelinuxHideEnabled()) {
                    if (Natives.setSelinuxHideEnabled(true) == 0) {
                        execKsud("feature save", true)
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 3. Optional zero-config bridge: sync to HMA-OSS if present (strictly keeping system:system ownership)
        try {
            syncHmaScopeIfPresent(packageName, enabled)
        } catch (_: Throwable) {
        }

        // 4. Optional zero-config bridge: sync to TrickyStore target.txt if present (clean leaf-hack mode)
        try {
            syncTrickyStoreTargetIfPresent(packageName, enabled)
        } catch (_: Throwable) {
        }

        return true
    }

    /**
     * Force-stops background companion root/management tools and clears stale recent tasks
     * so realtime detectors do not observe UID/recent-task mismatches.
     * Never touches user apps or system/MCP daemons.
     */
    fun cleanHiddenToolFootprint(): Int {
        var cleaned = 0
        for (pkg in HIDDEN_TOOL_PACKAGES) {
            val res = KsuCli.SHELL.newJob()
                .add("if pm path $pkg >/dev/null 2>&1; then am force-stop $pkg 2>/dev/null && echo OK; fi")
                .to(ArrayList<String>(), null)
                .exec()
                .out
            if (res.any { it.trim() == "OK" }) {
                cleaned++
            }
        }

        // Remove stale recent task entries belonging to hidden management tools
        val pkgPattern = HIDDEN_TOOL_PACKAGES.joinToString("|") { it.replace(".", "\\.") }
        val trimRecentsCmd = """
            dumpsys activity recents 2>/dev/null | awk '
              /Recent #[0-9]+:/ { id=""; }
              /Recent #[0-9]+:.*id=[0-9]+/ {
                match(${'$'}0, /id=([0-9]+)/, m);
                if (m[1] != "") id=m[1];
              }
              /($pkgPattern)/ {
                if (id != "") { print id; id=""; }
              }
            ' | sort -u | while read tid; do
              [ -n "${'$'}tid" ] && am stack remove "${'$'}tid" 2>/dev/null || true
            done
        """.trimIndent()
        KsuCli.SHELL.newJob().add(trimRecentsCmd).exec()
        return cleaned
    }

    private fun saveShieldedPackages(packages: Set<String>): Boolean {
        val sorted = packages.map { it.trim() }.filter { it.isNotEmpty() }.sorted().joinToString("\n")
        val content = if (sorted.isEmpty()) "" else "$sorted\n"
        val b64 = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val cmd = """
            mkdir -p $KAC_DIR &&
            printf '%s' '$b64' | base64 -d > $SHIELD_APPS_PATH &&
            chmod 644 $SHIELD_APPS_PATH
        """.trimIndent()
        return KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
    }

    private fun findHmaConfigPath(): String? {
        val path = ShellUtils.fastCmd(
            KsuCli.SHELL,
            "ls /data/misc/hide_my_applist_*/config.json 2>/dev/null | head -n 1"
        ).trim()
        return path.takeIf { it.startsWith("/data/misc/hide_my_applist_") && it.endsWith("/config.json") }
    }

    private fun readHmaScopedPackages(): Set<String> {
        val cfgPath = findHmaConfigPath() ?: return emptySet()
        val raw = runCatching {
            KsuCli.SHELL.newJob().add("cat '$cfgPath'").to(ArrayList<String>(), null).exec().out.joinToString("\n")
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return emptySet()

        return runCatching {
            val root = JSONObject(raw)
            val scope = root.optJSONObject("scope") ?: return emptySet()
            val out = linkedSetOf<String>()
            val keys = scope.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                if (pkg != "io.kac.core") {
                    out.add(pkg)
                }
            }
            out
        }.getOrDefault(emptySet())
    }

    private fun detectInstalledXposedModules(): List<String> = runCatching {
        val pm = ksuApp.packageManager
        pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .asSequence()
            .filter { app ->
                val meta = app.metaData
                meta != null && (meta.containsKey("xposedmodule") || meta.containsKey("xposedminversion"))
            }
            .map { it.packageName }
            .distinct()
            .toList()
    }.getOrDefault(emptyList())

    private fun syncHmaScopeIfPresent(packageName: String, enabled: Boolean) {
        val cfgPath = findHmaConfigPath() ?: return
        val raw = KsuCli.SHELL.newJob()
            .add("cat '$cfgPath'")
            .to(ArrayList<String>(), null)
            .exec()
            .out
            .joinToString("\n")
        if (raw.isBlank()) return

        val root = JSONObject(raw)
        val scope = root.optJSONObject("scope") ?: JSONObject().also { root.put("scope", it) }

        if (enabled) {
            val templates = root.optJSONObject("templates") ?: JSONObject().also { root.put("templates", it) }
            var templateName: String? = null
            if (templates.has("日常环境隔离")) {
                templateName = "日常环境隔离"
            } else {
                val tKeys = templates.keys()
                while (tKeys.hasNext()) {
                    val key = tKeys.next()
                    val tObj = templates.optJSONObject(key)
                    if (tObj != null && !tObj.optBoolean("isWhitelist", false)) {
                        templateName = key
                        break
                    }
                }
            }
            if (templateName == null) {
                templateName = "KernelAC"
                val defaultHidden = JSONArray().apply {
                    put("io.kac.core")
                    HIDDEN_TOOL_PACKAGES.forEach { put(it) }
                    detectInstalledXposedModules().forEach { put(it) }
                }
                templates.put(
                    templateName,
                    JSONObject().apply {
                        put("isWhitelist", false)
                        put("appList", defaultHidden)
                    }
                )
            } else {
                // Keep newly installed Xposed modules synced into the active blacklist template
                val tplObj = templates.optJSONObject(templateName)
                if (tplObj != null && !tplObj.optBoolean("isWhitelist", false)) {
                    val appList = tplObj.optJSONArray("appList") ?: JSONArray().also { tplObj.put("appList", it) }
                    val existingSet = HashSet<String>()
                    for (i in 0 until appList.length()) {
                        existingSet.add(appList.optString(i))
                    }
                    for (xMod in detectInstalledXposedModules()) {
                        if (existingSet.add(xMod)) {
                            appList.put(xMod)
                        }
                    }
                }
            }

            val hideSoter = !SOTER_KEEP_APPS.contains(packageName) && !runCatching { Natives.isLateLoadMode }.getOrDefault(false)
            val hideA11y = DETECTOR_A11Y_HIDE_APPS.contains(packageName)
            val existing = scope.optJSONObject(packageName)
            if (existing == null) {
                val extra = JSONArray()
                if (hideSoter) {
                    extra.put(SOTER_PACKAGE)
                }
                val entry = JSONObject().apply {
                    put("useWhitelist", false)
                    put("excludeSystemApps", !hideSoter)
                    put("applyTemplates", JSONArray().put(templateName))
                    if (hideA11y) {
                        put("applySettingsPresets", JSONArray().put("accessibility"))
                    }
                    put("extraAppList", extra)
                }
                scope.put(packageName, entry)
            } else {
                if (hideA11y) {
                    val sPresets = existing.optJSONArray("applySettingsPresets") ?: JSONArray().also {
                        existing.put("applySettingsPresets", it)
                    }
                    var hasA11yPreset = false
                    for (i in 0 until sPresets.length()) {
                        if (sPresets.optString(i) == "accessibility") {
                            hasA11yPreset = true
                            break
                        }
                    }
                    if (!hasA11yPreset) {
                        sPresets.put("accessibility")
                    }
                }
                if (hideSoter && !existing.optBoolean("useWhitelist", false)) {
                    existing.put("excludeSystemApps", false)
                    val extra = existing.optJSONArray("extraAppList") ?: JSONArray().also {
                        existing.put("extraAppList", it)
                    }
                    var present = false
                    for (i in 0 until extra.length()) {
                        if (extra.optString(i) == SOTER_PACKAGE) {
                            present = true
                            break
                        }
                    }
                    if (!present) {
                        extra.put(SOTER_PACKAGE)
                    }
                }
            }
        } else {
            scope.remove(packageName)
        }

        val updatedJson = root.toString(2) + "\n"
        val b64 = Base64.encodeToString(updatedJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        // Strictly preserve system:system 0600 + SELinux context so HMA-Service FileObserver hot-reloads!
        val writeCmd = """
            printf '%s' '$b64' | base64 -d > '${cfgPath}.tmp' &&
            chown system:system '${cfgPath}.tmp' &&
            chmod 600 '${cfgPath}.tmp' &&
            chcon u:object_r:system_data_file:s0 '${cfgPath}.tmp' 2>/dev/null || true &&
            mv '${cfgPath}.tmp' '$cfgPath' &&
            chown system:system '$cfgPath' &&
            chmod 600 '$cfgPath'
        """.trimIndent()
        KsuCli.SHELL.newJob().add(writeCmd).exec()
    }

    private fun syncTrickyStoreTargetIfPresent(packageName: String, enabled: Boolean) {
        val exists = ShellUtils.fastCmd(KsuCli.SHELL, "[ -f $TRICKY_STORE_TARGET ] && echo 1 || echo 0").trim() == "1"
        if (!exists) return

        val lines = KsuCli.SHELL.newJob()
            .add("cat $TRICKY_STORE_TARGET")
            .to(ArrayList<String>(), null)
            .exec()
            .out
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()

        // Strip any existing variants (plain, !, ?)
        lines.removeAll { it == packageName || it == "$packageName!" || it == "$packageName?" }
        if (enabled) {
            // Use clean leaf-hack mode (plain package name) to avoid TEESimulator/forge flags
            lines.add(packageName)
        }

        val updated = lines.joinToString("\n") + "\n"
        val b64 = Base64.encodeToString(updated.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val cmd = """
            printf '%s' '$b64' | base64 -d > $TRICKY_STORE_TARGET &&
            chmod 644 $TRICKY_STORE_TARGET
        """.trimIndent()
        KsuCli.SHELL.newJob().add(cmd).exec()
    }
}
