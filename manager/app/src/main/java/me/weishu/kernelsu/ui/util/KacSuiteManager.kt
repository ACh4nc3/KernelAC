package me.weishu.kernelsu.ui.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.Immutable
import com.topjohnwu.superuser.ShellUtils
import me.weishu.kernelsu.ksuApp
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class KacSuiteComponentId(
    val moduleId: String,
    val displayName: String,
    val updateJsonUrl: String,
    val fallbackZipUrl: String,
    val requiredForCore: Boolean,
) {
    ZYGISK_NEXT(
        moduleId = "zygisksu",
        displayName = "Zygisk Next",
        updateJsonUrl = "https://lsposed.zip/zygisk-next/update.json",
        fallbackZipUrl = "https://github.com/LSPosed/ZygiskNext/releases/download/v1.5.2/Zygisk-Next-1.5.2-864-a4a72ce-release.zip",
        requiredForCore = true,
    ),
    ALWAYS_STRONG(
        moduleId = "tricky_store",
        displayName = "AlwaysStrong",
        updateJsonUrl = "https://gitlab.com/Evokerr/AlwaysStrong/-/raw/main/update.json",
        fallbackZipUrl = "https://gitlab.com/api/v4/projects/87739512/packages/generic/AlwaysStrong/v1.0.6.1/AlwaysStrong-v1.0.6.1.zip",
        requiredForCore = true,
    ),
    HMA_OSS(
        moduleId = "hma_oss_zygisk",
        displayName = "HMA-OSS",
        updateJsonUrl = "https://furkank.net/hma_oss_update_checker.json",
        fallbackZipUrl = "https://github.com/frknkrc44/HMA-OSS/releases/download/oss-179/HMA-OSS-ZYGISK-oss-179-release.zip",
        requiredForCore = true,
    ),
    FUSE_HIDE(
        moduleId = "zygisk_fusehide",
        displayName = "FuseHide",
        updateJsonUrl = "https://raw.githubusercontent.com/XiaoTong6666/FuseHide/pages/fusehide_zygisk.json",
        fallbackZipUrl = "https://github.com/XiaoTong6666/FuseHide/releases/download/v243/FuseHide-1.243_243-a2bb50c-release.zip",
        requiredForCore = false,
    ),
}

@Immutable
data class KacSuiteComponentStatus(
    val component: KacSuiteComponentId,
    val installed: Boolean = false,
    val enabled: Boolean = false,
    val version: String = "",
) {
    val active: Boolean get() = installed && enabled
}

@Immutable
data class KacSuiteReport(
    val hasRoot: Boolean = false,
    val components: List<KacSuiteComponentStatus> = KacSuiteComponentId.entries.map {
        KacSuiteComponentStatus(component = it)
    },
    val keyboxExists: Boolean = false,
    val keyboxSizeBytes: Long = 0L,
    val stockSecurityPatch: String = "",
) {
    val activeCount: Int get() = components.count { it.active }
    val totalCount: Int get() = components.size
    val missingCoreCount: Int get() = components.count { it.component.requiredForCore && !it.active }
    val allCoreReady: Boolean get() = hasRoot && missingCoreCount == 0
    val allReady: Boolean get() = hasRoot && activeCount == totalCount
}

/**
 * KernelAC (KAC) Cloud Shield Suite Auto-Initializer & Keybox Manager.
 *
 * Bridges KernelAC's native kernel stealth with official upstream GitHub/GitLab
 * companion modules (Zygisk Next, AlwaysStrong, HMA-OSS, FuseHide), providing:
 * - Live health inspection of all 4 companion components + Keybox file
 * - 1-tap cloud download & install via ksud (always resolving latest official update.json)
 * - Automatic battle-tested zero-anomaly tuning after installation:
 *   - Zygisk Next: enforce_denylist=0 (delegates clean umount to KernelAC kernel_umount)
 *   - AlwaysStrong: aligns patch_system/vendor/boot to device's real stock security_patch
 *   - HMA-OSS: syncs io.kac.core + com.tencent.soter.soterserver + Shield Scope apps
 * - 1-tap local Keybox XML validation, backup, and installation
 */
object KacSuiteManager {
    private const val KEYBOX_PATH = "/data/adb/tricky_store/keybox.xml"
    private const val KEYBOX_BACKUP_PATH = "/data/adb/kac/keybox.xml.bak"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun inspect(hasRoot: Boolean): KacSuiteReport {
        if (!hasRoot) return KacSuiteReport(hasRoot = false)

        val script = buildString {
            for (c in KacSuiteComponentId.entries) {
                val id = c.moduleId
                val dir = "/data/adb/modules/$id"
                appendLine(
                    """
                    if [ -d "$dir" ] && [ ! -f "$dir/remove" ]; then
                      en=1; [ -f "$dir/disable" ] && en=0
                      ver=${'$'}(grep -m1 '^version=' "$dir/module.prop" 2>/dev/null | cut -d= -f2-)
                      echo "MOD:$id=1|${'$'}en|${'$'}ver"
                    else
                      echo "MOD:$id=0|0|"
                    fi
                    """.trimIndent()
                )
            }
            appendLine("""echo "KB=${'$'}( [ -f $KEYBOX_PATH ] && stat -c '%s' $KEYBOX_PATH 2>/dev/null || echo 0 )"""")
            appendLine("""echo "PATCH=${'$'}(getprop ro.build.version.security_patch 2>/dev/null)"""")
        }

        val lines = runCatching {
            KsuCli.SHELL.newJob().add(script).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        val modMap = HashMap<String, KacSuiteComponentStatus>()
        var kbBytes = 0L
        var stockPatch = ""

        for (line in lines) {
            when {
                line.startsWith("MOD:") -> {
                    val rest = line.removePrefix("MOD:")
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        val id = rest.substring(0, eq)
                        val parts = rest.substring(eq + 1).split('|', limit = 3)
                        val comp = KacSuiteComponentId.entries.firstOrNull { it.moduleId == id }
                        if (comp != null && parts.size >= 2) {
                            modMap[id] = KacSuiteComponentStatus(
                                component = comp,
                                installed = parts[0] == "1",
                                enabled = parts[1] == "1",
                                version = parts.getOrElse(2) { "" }.trim(),
                            )
                        }
                    }
                }
                line.startsWith("KB=") -> {
                    kbBytes = line.removePrefix("KB=").trim().toLongOrNull() ?: 0L
                }
                line.startsWith("PATCH=") -> {
                    stockPatch = line.removePrefix("PATCH=").trim()
                }
            }
        }

        val statuses = KacSuiteComponentId.entries.map { comp ->
            modMap[comp.moduleId] ?: KacSuiteComponentStatus(component = comp)
        }

        return KacSuiteReport(
            hasRoot = true,
            components = statuses,
            keyboxExists = kbBytes > 0L,
            keyboxSizeBytes = kbBytes,
            stockSecurityPatch = stockPatch,
        )
    }

    /**
     * Resolves the latest official ZIP download URL from the upstream update.json,
     * falling back to the verified official GitHub/GitLab release asset URL if needed.
     */
    private fun resolveDownloadUrl(component: KacSuiteComponentId): String {
        return try {
            val req = Request.Builder()
                .url(component.updateJsonUrl)
                .header("User-Agent", "KernelAC/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return component.fallbackZipUrl
                val body = resp.body.string()
                if (body.isBlank()) return component.fallbackZipUrl
                val json = JSONObject(body)
                val zipUrl = json.optString("zipUrl").trim()
                if (zipUrl.startsWith("https://")) zipUrl else component.fallbackZipUrl
            }
        } catch (_: Throwable) {
            component.fallbackZipUrl
        }
    }

    /**
     * Downloads and installs a single official companion module via ksud, then applies
     * KernelAC's zero-anomaly auto-tuning.
     */
    fun installOrEnableComponent(
        component: KacSuiteComponentId,
        onStatus: (String) -> Unit = {},
    ): Result<Boolean> {
        val current = inspect(true).components.firstOrNull { it.component == component }

        // If already installed but disabled, simply re-enable and tune!
        if (current != null && current.installed && !current.enabled) {
            onStatus("正在启用 ${component.displayName}…")
            val ok = KsuCli.SHELL.newJob()
                .add("rm -f /data/adb/modules/${component.moduleId}/disable /data/adb/modules/${component.moduleId}/remove")
                .exec().isSuccess
            if (ok) {
                autoTuneSuite()
                return Result.success(true)
            }
            return Result.failure(IllegalStateException("无法启用 ${component.displayName}"))
        }

        return runCatching {
            onStatus("正在获取 ${component.displayName} 最新官方地址…")
            val url = resolveDownloadUrl(component)

            onStatus("正在下载 ${component.displayName}…")
            val cacheDir = File(ksuApp.cacheDir, "kac_suite").apply { mkdirs() }
            val localZip = File(cacheDir, "${component.moduleId}.zip")
            if (localZip.exists()) localZip.delete()

            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "KernelAC/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("下载失败 (HTTP ${resp.code})")
                }
                val body = resp.body
                localZip.outputStream().use { out ->
                    body.byteStream().copyTo(out)
                }
            }

            if (!localZip.exists() || localZip.length() < 8192L) {
                error("下载文件不完整")
            }

            onStatus("正在通过 KernelAC 安装 ${component.displayName}…")
            val remoteZip = "/data/local/tmp/kac_${component.moduleId}.zip"
            val copyAndInstall = """
                cp '${localZip.absolutePath}' '$remoteZip' &&
                /data/adb/ksud module install '$remoteZip' &&
                rm -f '$remoteZip'
            """.trimIndent()
            val res = KsuCli.SHELL.newJob().add(copyAndInstall).exec()
            localZip.delete()
            if (!res.isSuccess) {
                error("安装失败: ${res.err.joinToString(" ").ifBlank { res.out.takeLast(2).joinToString(" ") }}")
            }

            onStatus("正在自动应用 KernelAC 零异常配置…")
            autoTuneSuite()
            true
        }
    }

    /**
     * Installs all missing (or re-enables disabled) components in the official companion suite.
     * Returns pair of (installedCount, requiresReboot).
     */
    fun initializeSuite(
        includeOptional: Boolean = true,
        onProgress: (String) -> Unit = {},
    ): Result<Pair<Int, Boolean>> {
        val report = inspect(true)
        val targets = report.components
            .filter { !it.active && (includeOptional || it.component.requiredForCore) }
            .map { it.component }

        if (targets.isEmpty()) {
            onProgress("正在校准护盾配置…")
            autoTuneSuite()
            return Result.success(0 to false)
        }

        var successCount = 0
        val errors = mutableListOf<String>()
        for (comp in targets) {
            val res = installOrEnableComponent(comp, onProgress)
            if (res.isSuccess) {
                successCount++
            } else {
                errors.add("${comp.displayName}: ${res.exceptionOrNull()?.message ?: "失败"}")
            }
        }

        if (errors.isNotEmpty() && successCount == 0) {
            return Result.failure(IllegalStateException(errors.joinToString("\n")))
        }
        return Result.success(successCount to (successCount > 0))
    }

    /**
     * Applies KernelAC's battle-tested zero-anomaly tuning across installed companion modules:
     * 1. Zygisk Next: enforce_denylist=0 so KernelAC kernel_umount handles unmounts cleanly
     * 2. AlwaysStrong: align patch_system/vendor/boot to device's real stock security_patch
     * 3. KernelAC Env Guard: enable selinux_hide, AVC dontaudit, Scene netns, Tmp 0771
     * 4. HMA-OSS: sync shielded apps + io.kac.core + com.tencent.soter.soterserver
     */
    fun autoTuneSuite(): Boolean {
        val tuneCmd = """
            # 1. Zygisk Next: disable duplicate enforce_denylist (let KernelAC kernel_umount work cleanly)
            if [ -d /data/adb/modules/zygisksu ] || [ -d /data/adb/modules_update/zygisksu ]; then
              mkdir -p /data/adb/zygisksu
              printf '0' > /data/adb/zygisksu/denylist_enforce
              chmod 644 /data/adb/zygisksu/denylist_enforce
            fi

            # 2. AlwaysStrong: align security patch to real stock ro.build.version.security_patch
            STOCK_PATCH=${'$'}(getprop ro.build.version.security_patch 2>/dev/null)
            if [ -n "${'$'}STOCK_PATCH" ]; then
              AS_CFG=/data/adb/tricky_store/alwaysstrong/config
              if [ -f "${'$'}AS_CFG" ]; then
                for k in patch_system patch_vendor patch_boot; do
                  if grep -q "^${'$'}k=" "${'$'}AS_CFG"; then
                    sed -i "s|^${'$'}k=.*|${'$'}k=${'$'}STOCK_PATCH|" "${'$'}AS_CFG"
                  else
                    echo "${'$'}k=${'$'}STOCK_PATCH" >> "${'$'}AS_CFG"
                  fi
                done
              fi
              if [ -d /data/adb/tricky_store ]; then
                printf 'system=%s\nvendor=%s\nboot=%s\n' "${'$'}STOCK_PATCH" "${'$'}STOCK_PATCH" "${'$'}STOCK_PATCH" > /data/adb/tricky_store/security_patch.txt
                chmod 644 /data/adb/tricky_store/security_patch.txt
              fi
            fi
        """.trimIndent()

        val ok = KsuCli.SHELL.newJob().add(tuneCmd).exec().isSuccess
        KacEnvGuard.hardenNow(true)
        KacShieldScope.syncAllShieldedSoterHmaIfPresent()
        return ok
    }

    /**
     * Imports a user-selected keybox.xml into /data/adb/tricky_store/keybox.xml
     * with XML sanity validation and automatic backup of any previous keybox.
     */
    fun importKeybox(context: Context, uri: Uri): Result<Long> {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("无法读取所选文件")
            if (bytes.size < 256 || bytes.size > 512 * 1024) {
                error("Keybox 文件大小异常 (${bytes.size} bytes)")
            }
            val text = bytes.toString(Charsets.UTF_8)
            if (!text.contains("<AndroidAttestation") && !text.contains("<Keybox")) {
                error("文件不是有效的 Android Keybox XML")
            }

            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            val cmd = """
                mkdir -p /data/adb/tricky_store ${KacShieldScope.KAC_DIR} &&
                if [ -f $KEYBOX_PATH ]; then cp $KEYBOX_PATH $KEYBOX_BACKUP_PATH; fi &&
                printf '%s' '$b64' | base64 -d > ${KEYBOX_PATH}.tmp &&
                chmod 600 ${KEYBOX_PATH}.tmp &&
                mv ${KEYBOX_PATH}.tmp $KEYBOX_PATH &&
                chmod 600 $KEYBOX_PATH
            """.trimIndent()
            val res = KsuCli.SHELL.newJob().add(cmd).exec()
            if (!res.isSuccess) {
                error("写入 Keybox 失败")
            }
            bytes.size.toLong()
        }
    }
}
