package me.weishu.kernelsu.ui.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.ksuApp
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class KacSuiteComponentId(
    val moduleId: String,
    val equivalentModuleIds: List<String>,
    val displayName: String,
    val updateJsonUrl: String,
    val fallbackZipUrl: String,
    val requiredForCore: Boolean,
    val isTeeModule: Boolean = false,
) {
    ZYGISK_NEXT(
        moduleId = "zygisksu",
        equivalentModuleIds = listOf("zygisksu", "rezygisk", "neozygisk", "zygisk_next", "brezygisk"),
        displayName = "Zygisk Next",
        updateJsonUrl = "https://lsposed.zip/zygisk-next/update.json",
        fallbackZipUrl = "https://github.com/LSPosed/ZygiskNext/releases/download/v1.5.2/Zygisk-Next-1.5.2-864-a4a72ce-release.zip",
        requiredForCore = true,
    ),
    ALWAYS_STRONG(
        moduleId = "tricky_store",
        equivalentModuleIds = listOf(
            "tricky_store",
            "tricky_store_oss",
            "teesimulator",
            "teesimulator_rs",
            "ohmykeymint",
            "custommykeymint",
            "CustomMyKeymint",
            "alwaysstrong",
        ),
        displayName = "AlwaysStrong",
        updateJsonUrl = "https://gitlab.com/Evokerr/AlwaysStrong/-/raw/main/update.json",
        fallbackZipUrl = "https://gitlab.com/api/v4/projects/87739512/packages/generic/AlwaysStrong/v1.0.6.1/AlwaysStrong-v1.0.6.1.zip",
        requiredForCore = true,
        isTeeModule = true,
    ),
    HMA_OSS(
        moduleId = "hma_oss_zygisk",
        equivalentModuleIds = listOf("hma_oss_zygisk", "hma_oss", "zygisk_hma"),
        displayName = "HMA-OSS",
        updateJsonUrl = "https://furkank.net/hma_oss_update_checker.json",
        fallbackZipUrl = "https://github.com/frknkrc44/HMA-OSS/releases/download/oss-179/HMA-OSS-ZYGISK-oss-179-release.zip",
        requiredForCore = true,
    ),
    FUSE_HIDE(
        moduleId = "zygisk_fusehide",
        equivalentModuleIds = listOf("zygisk_fusehide", "fusehide"),
        displayName = "FuseHide",
        updateJsonUrl = "https://raw.githubusercontent.com/XiaoTong6666/FuseHide/pages/fusehide_zygisk.json",
        fallbackZipUrl = "https://github.com/XiaoTong6666/FuseHide/releases/download/v243/FuseHide-1.243_243-a2bb50c-release.zip",
        requiredForCore = false,
    ),
}

enum class KeyboxCertKind {
    UNKNOWN,
    OEM_HARDWARE,
    RKP_GREEN,
    RKP_ORANGE,
}

enum class KeyboxCrlStatus {
    UNCHECKED,
    CLEAN,
    REVOKED,
    CHECK_FAILED,
}

@Immutable
data class KeyboxHealthInfo(
    val parsed: Boolean = false,
    val certKind: KeyboxCertKind = KeyboxCertKind.UNKNOWN,
    val validUntilText: String = "",
    val daysRemaining: Int = 0,
    val isExpired: Boolean = false,
    val serialsHex: List<String> = emptyList(),
    val crlStatus: KeyboxCrlStatus = KeyboxCrlStatus.UNCHECKED,
) {
    val isHealthy: Boolean
        get() = parsed && !isExpired && crlStatus != KeyboxCrlStatus.REVOKED && certKind != KeyboxCertKind.RKP_ORANGE
}

@Immutable
data class KacSuiteComponentStatus(
    val component: KacSuiteComponentId,
    val installed: Boolean = false,
    val enabled: Boolean = false,
    val version: String = "",
    val matchedModuleId: String = component.moduleId,
    val matchedModuleName: String = "",
    val skippedForNativeTee: Boolean = false,
) {
    val active: Boolean get() = installed && enabled
    val satisfied: Boolean get() = active || skippedForNativeTee
    val effectiveName: String
        get() = matchedModuleName.takeIf { it.isNotBlank() && installed } ?: component.displayName
}

@Immutable
data class KacSuiteReport(
    val hasRoot: Boolean = false,
    val nativeTeeIntact: Boolean = false,
    val isJailbreakMode: Boolean = false,
    val externalTeeSatisfied: Boolean = false,
    val components: List<KacSuiteComponentStatus> = KacSuiteComponentId.entries.map {
        KacSuiteComponentStatus(component = it)
    },
    val keyboxExists: Boolean = false,
    val keyboxSizeBytes: Long = 0L,
    val keyboxHealth: KeyboxHealthInfo = KeyboxHealthInfo(),
    val stockSecurityPatch: String = "",
) {
    val coreActiveCount: Int get() = components.count { it.component.requiredForCore && it.satisfied }
    val coreTotalCount: Int get() = components.count { it.component.requiredForCore }
    val activeCount: Int get() = components.count { it.satisfied }
    val totalCount: Int get() = components.size
    val missingCoreCount: Int get() = components.count { it.component.requiredForCore && !it.satisfied }
    val allCoreReady: Boolean get() = hasRoot && missingCoreCount == 0
    val allReady: Boolean get() = hasRoot && activeCount == totalCount
}

/**
 * KernelAC (KAC) Cloud Shield Suite Auto-Initializer & Keybox Diagnostics.
 *
 * - Zero-button hardware KeyStore attestation probe (KacTeeProbe) automatically recognizes
 *   Jailbreak / Late-Load and Pseudo-Relocked Bootloader devices (intact hardware TEE) and skips
 *   TrickyStore/AlwaysStrong without requiring any manual toggle.
 * - Recognizes equivalent community modules (ReZygisk, NeoZygisk, TEESimulator, OhMyKeymint,
 *   CustomMyKeymint, HMA-OSS UID, etc.) and displays their real installed name.
 * - Keeps FuseHide strictly optional (never auto-installed) because hooking MediaProvider FUSE
 *   can destabilize /storage/emulated/0 on some Android 15/16 ROMs.
 * - Inspects local Keybox XML expiration, RKP green/orange state, and optional Google CRL status.
 */
object KacSuiteManager {
    private const val KEYBOX_PATH = "/data/adb/tricky_store/keybox.xml"
    private const val KEYBOX_BACKUP_PATH = "/data/adb/kac/keybox.xml.bak"
    private const val GOOGLE_CRL_URL = "https://android.googleapis.com/attestation/status"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun isNativeTeeIntactQuick(): Boolean {
        if (runCatching { Natives.isLateLoadMode }.getOrDefault(false)) return true
        val teeModInstalled = runCatching {
            KsuCli.SHELL.newJob().add(
                """
                FOUND=0
                for m in tricky_store tricky_store_oss teesimulator teesimulator_rs ohmykeymint custommykeymint CustomMyKeymint alwaysstrong; do
                  if [ -d "/data/adb/modules/${'$'}m" ] && [ ! -f "/data/adb/modules/${'$'}m/disable" ] && [ ! -f "/data/adb/modules/${'$'}m/remove" ]; then
                    FOUND=1; break
                  fi
                done
                echo "${'$'}FOUND"
                """.trimIndent()
            ).to(ArrayList<String>(), null).exec().out.firstOrNull()?.trim() == "1"
        }.getOrDefault(false)
        if (teeModInstalled) return false
        return KacTeeProbe.probe().isLockedAndTrusted
    }

    fun inspect(hasRoot: Boolean, forceRefreshTee: Boolean = false): KacSuiteReport {
        if (!hasRoot) return KacSuiteReport(hasRoot = false)

        val isJailbreak = runCatching { Natives.isLateLoadMode }.getOrDefault(false)
        val hwTee = KacTeeProbe.probe(forceRefresh = forceRefreshTee)

        val script = buildString {
            for (c in KacSuiteComponentId.entries) {
                val ids = c.equivalentModuleIds.joinToString(" ")
                appendLine(
                    """
                    FOUND_ID=""; FOUND_EN=0; FOUND_VER=""; FOUND_NAME=""
                    for mid in $ids; do
                      dir="/data/adb/modules/${'$'}mid"
                      if [ -d "${'$'}dir" ] && [ ! -f "${'$'}dir/remove" ]; then
                        en=1; [ -f "${'$'}dir/disable" ] && en=0
                        ver=${'$'}(grep -m1 '^version=' "${'$'}dir/module.prop" 2>/dev/null | cut -d= -f2-)
                        nm=${'$'}(grep -m1 '^name=' "${'$'}dir/module.prop" 2>/dev/null | cut -d= -f2-)
                        FOUND_ID="${'$'}mid"; FOUND_EN=${'$'}en; FOUND_VER="${'$'}ver"; FOUND_NAME="${'$'}nm"
                        [ "${'$'}en" = "1" ] && break
                      fi
                    done
                    if [ -n "${'$'}FOUND_ID" ]; then
                      echo "MOD:${c.moduleId}=1|${'$'}FOUND_EN|${'$'}FOUND_VER|${'$'}FOUND_ID|${'$'}FOUND_NAME"
                    else
                      echo "MOD:${c.moduleId}=0|0|||"
                    fi
                    """.trimIndent()
                )
            }
            appendLine("""echo "HMA_CFG=${'$'}(ls /data/misc/hide_my_applist_*/config.json 2>/dev/null | head -n 1)"""")
            appendLine("""echo "KB=${'$'}( [ -f $KEYBOX_PATH ] && stat -c '%s' $KEYBOX_PATH 2>/dev/null || echo 0 )"""")
            appendLine("""echo "PATCH=${'$'}(getprop ro.build.version.security_patch 2>/dev/null)"""")
        }

        val lines = runCatching {
            KsuCli.SHELL.newJob().add(script).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        val modMap = HashMap<String, KacSuiteComponentStatus>()
        var kbBytes = 0L
        var stockPatch = ""
        var hmaCfgExists = false

        for (line in lines) {
            when {
                line.startsWith("MOD:") -> {
                    val rest = line.removePrefix("MOD:")
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        val id = rest.substring(0, eq)
                        val parts = rest.substring(eq + 1).split('|', limit = 5)
                        val comp = KacSuiteComponentId.entries.firstOrNull { it.moduleId == id }
                        if (comp != null && parts.size >= 2) {
                            val installed = parts[0] == "1"
                            val enabled = parts[1] == "1"
                            val version = parts.getOrElse(2) { "" }.trim()
                            val matchedId = parts.getOrElse(3) { id }.ifBlank { id }
                            val rawName = parts.getOrElse(4) { "" }.trim()
                                .removePrefix("Zygisk - ")
                                .removePrefix("Zygisk-")
                                .trim()
                            modMap[id] = KacSuiteComponentStatus(
                                component = comp,
                                installed = installed,
                                enabled = enabled,
                                version = version,
                                matchedModuleId = matchedId,
                                matchedModuleName = rawName,
                            )
                        }
                    }
                }
                line.startsWith("HMA_CFG=") -> {
                    hmaCfgExists = line.removePrefix("HMA_CFG=").trim().isNotEmpty()
                }
                line.startsWith("KB=") -> {
                    kbBytes = line.removePrefix("KB=").trim().toLongOrNull() ?: 0L
                }
                line.startsWith("PATCH=") -> {
                    stockPatch = line.removePrefix("PATCH=").trim()
                }
            }
        }

        val teeStatus = modMap[KacSuiteComponentId.ALWAYS_STRONG.moduleId]
        val teeModActive = teeStatus?.active == true
        // Automatic zero-button detection: if no TEE module is active, check Jailbreak or real Hardware KeyStore RootOfTrust!
        val nativeTeeIntact = !teeModActive && (isJailbreak || hwTee.isLockedAndTrusted)
        // If an external KeyMint module (e.g. CustomMyKeymint / OhMyKeymint) is active without tricky_store/keybox.xml,
        // and hardware attestation already reports locked & trusted, don't falsely warn about missing keybox.xml!
        val externalTeeSatisfied = teeModActive && kbBytes == 0L && (
            hwTee.isLockedAndTrusted ||
                teeStatus.matchedModuleId.lowercase(Locale.US) in setOf("custommykeymint", "ohmykeymint")
            )

        // If user uses LSPosed HMA (no Zygisk module dir, but active HMA config exists), mark HMA satisfied
        val hmaStatus = modMap[KacSuiteComponentId.HMA_OSS.moduleId]
        if (hmaStatus != null && !hmaStatus.active && hmaCfgExists) {
            modMap[KacSuiteComponentId.HMA_OSS.moduleId] = hmaStatus.copy(
                installed = true,
                enabled = true,
                matchedModuleId = "hma_lsposed",
                matchedModuleName = "HMA",
            )
        }

        val statuses = KacSuiteComponentId.entries.map { comp ->
            val base = modMap[comp.moduleId] ?: KacSuiteComponentStatus(component = comp)
            base.copy(
                skippedForNativeTee = nativeTeeIntact && comp.isTeeModule,
            )
        }

        val keyboxHealth = if (!nativeTeeIntact && kbBytes > 0L) {
            inspectLocalKeybox()
        } else {
            KeyboxHealthInfo()
        }

        return KacSuiteReport(
            hasRoot = true,
            nativeTeeIntact = nativeTeeIntact,
            isJailbreakMode = isJailbreak,
            externalTeeSatisfied = externalTeeSatisfied,
            components = statuses,
            keyboxExists = kbBytes > 0L,
            keyboxSizeBytes = kbBytes,
            keyboxHealth = keyboxHealth,
            stockSecurityPatch = stockPatch,
        )
    }

    /**
     * Parses local /data/adb/tricky_store/keybox.xml completely offline using Java X509Certificate
     * to determine certificate expiry, RKP green/orange state, and serial numbers.
     */
    fun inspectLocalKeybox(): KeyboxHealthInfo = runCatching {
        val raw = KsuCli.SHELL.newJob()
            .add("cat $KEYBOX_PATH 2>/dev/null")
            .to(ArrayList<String>(), null)
            .exec()
            .out
            .joinToString("\n")
        if (raw.isBlank()) return@runCatching KeyboxHealthInfo()

        val pemRegex = Regex(
            "-----BEGIN CERTIFICATE-----([\\s\\S]*?)-----END CERTIFICATE-----"
        )
        val certFactory = CertificateFactory.getInstance("X.509")
        val certs = mutableListOf<X509Certificate>()
        for (match in pemRegex.findAll(raw)) {
            val b64 = match.groupValues[1].replace(Regex("\\s+"), "")
            runCatching {
                val der = Base64.decode(b64, Base64.DEFAULT)
                val c = certFactory.generateCertificate(ByteArrayInputStream(der)) as? X509Certificate
                if (c != null) certs.add(c)
            }
        }
        if (certs.isEmpty()) return@runCatching KeyboxHealthInfo()

        // First leaf cert determines validity & RKP state
        val leaf = certs.first()
        val nowMs = System.currentTimeMillis()
        val notAfterMs = leaf.notAfter.time
        val daysRem = ((notAfterMs - nowMs) / (24L * 3600L * 1000L)).toInt()
        val expired = nowMs > notAfterMs || nowMs < leaf.notBefore.time
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val leafDer = leaf.encoded
        val leafAscii = String(leafDer, Charsets.ISO_8859_1)
        val hasRkpOid = leaf.nonCriticalExtensionOIDs?.contains("1.3.6.1.4.1.11129.2.1.30") == true ||
            leaf.criticalExtensionOIDs?.contains("1.3.6.1.4.1.11129.2.1.30") == true ||
            leaf.issuerX500Principal.name.contains("Droid CA", ignoreCase = true)

        val kind = when {
            hasRkpOid && leafAscii.contains("orange", ignoreCase = true) -> KeyboxCertKind.RKP_ORANGE
            hasRkpOid && leafAscii.contains("green", ignoreCase = true) -> KeyboxCertKind.RKP_GREEN
            hasRkpOid -> KeyboxCertKind.RKP_GREEN
            else -> KeyboxCertKind.OEM_HARDWARE
        }

        val serials = certs.map { it.serialNumber.toString(16).lowercase(Locale.US) }.distinct()

        KeyboxHealthInfo(
            parsed = true,
            certKind = kind,
            validUntilText = dateFmt.format(Date(notAfterMs)),
            daysRemaining = daysRem,
            isExpired = expired,
            serialsHex = serials,
            crlStatus = KeyboxCrlStatus.UNCHECKED,
        )
    }.getOrDefault(KeyboxHealthInfo())

    /**
     * Checks local Keybox certificate serials against Google's official Key Attestation CRL.
     */
    fun checkKeyboxCrlOnline(current: KeyboxHealthInfo): KeyboxHealthInfo {
        if (!current.parsed || current.serialsHex.isEmpty()) return current
        val status = runCatching {
            val req = Request.Builder()
                .url(GOOGLE_CRL_URL)
                .header("User-Agent", "KernelAC/1.0")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching KeyboxCrlStatus.CHECK_FAILED
                val body = resp.body.string()
                val entries = JSONObject(body).optJSONObject("entries")
                    ?: return@runCatching KeyboxCrlStatus.CHECK_FAILED
                val revoked = current.serialsHex.any { serial ->
                    val stripped = serial.trimStart('0').ifEmpty { "0" }
                    entries.has(serial) || entries.has(stripped)
                }
                if (revoked) KeyboxCrlStatus.REVOKED else KeyboxCrlStatus.CLEAN
            }
        }.getOrDefault(KeyboxCrlStatus.CHECK_FAILED)
        return current.copy(crlStatus = status)
    }

    private fun resolveDownloadUrl(component: KacSuiteComponentId): String {
        return try {
            KacNetMirror.executeWithFallback(httpClient, listOf(component.updateJsonUrl)) { resp, _ ->
                val body = resp.body.string()
                if (body.isBlank()) component.fallbackZipUrl
                else {
                    val zipUrl = JSONObject(body).optString("zipUrl").trim()
                    if (zipUrl.startsWith("https://")) zipUrl else component.fallbackZipUrl
                }
            }
        } catch (_: Throwable) {
            component.fallbackZipUrl
        }
    }

    fun installOrEnableComponent(
        component: KacSuiteComponentId,
        onStatus: (String) -> Unit = {},
    ): Result<Boolean> {
        val report = inspect(true)
        if (report.nativeTeeIntact && component.isTeeModule) {
            onStatus("越狱模式原厂 TEE 完整，已跳过 ${component.displayName}")
            return Result.success(true)
        }
        val current = report.components.firstOrNull { it.component == component }

        if (current != null && current.installed && !current.enabled) {
            val targetId = current.matchedModuleId.ifBlank { component.moduleId }
            onStatus("正在启用 ${component.displayName}…")
            val ok = KsuCli.SHELL.newJob()
                .add("rm -f /data/adb/modules/$targetId/disable /data/adb/modules/$targetId/remove")
                .exec().isSuccess
            if (ok) {
                autoTuneSuite()
                return Result.success(true)
            }
            return Result.failure(IllegalStateException("无法启用 ${component.displayName}"))
        }

        return runCatching {
            onStatus("解析 ${component.displayName}…")
            val primaryUrl = resolveDownloadUrl(component)
            val candidateZips = listOf(primaryUrl, component.fallbackZipUrl).distinct()

            onStatus("下载 ${component.displayName}…")
            val cacheDir = File(ksuApp.cacheDir, "kac_suite").apply { mkdirs() }
            val localZip = File(cacheDir, "${component.moduleId}.zip")
            if (localZip.exists()) localZip.delete()

            try {
                KacNetMirror.executeWithFallback(httpClient, candidateZips) { resp, _ ->
                    val body = resp.body
                    val total = body.contentLength()
                    localZip.outputStream().use { out ->
                        val buf = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastPct = -1
                        val input = body.byteStream()
                        while (true) {
                            val read = input.read(buf)
                            if (read == -1) break
                            out.write(buf, 0, read)
                            copied += read
                            if (total > 0L) {
                                val pct = ((copied * 100L) / total).toInt().coerceIn(0, 100)
                                if (pct - lastPct >= 10 || pct == 100) {
                                    lastPct = pct
                                    onStatus("下载 ${component.displayName} $pct%")
                                }
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                error(KacNetMirror.formatNetworkError(t))
            }

            if (!localZip.exists() || localZip.length() < 8192L) {
                error("文件不完整")
            }

            onStatus("安装 ${component.displayName}…")
            val remoteZip = "/data/local/tmp/kac_${component.moduleId}.zip"
            val ksudBin = getKsuDaemonPath()
            val copyAndInstall = """
                cp '${localZip.absolutePath}' '$remoteZip' &&
                '$ksudBin' module install '$remoteZip' &&
                rm -f '$remoteZip'
            """.trimIndent()
            val res = KsuCli.SHELL.newJob().add(copyAndInstall).exec()
            localZip.delete()
            if (!res.isSuccess) {
                error("安装失败: ${res.err.joinToString(" ").ifBlank { res.out.takeLast(2).joinToString(" ") }}")
            }

            onStatus("校准配置…")
            autoTuneSuite()
            true
        }
    }

    fun initializeSuite(
        includeOptional: Boolean = false,
        onProgress: (String) -> Unit = {},
    ): Result<Pair<Int, Boolean>> {
        val report = inspect(true)
        val targets = report.components
            .filter { !it.satisfied && (includeOptional || it.component.requiredForCore) }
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
