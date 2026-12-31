package me.weishu.kernelsu.ui.util

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.Natives
import java.io.File
import java.util.zip.ZipFile

enum class ModuleRiskSeverity {
    CRITICAL,
    STEALTH_CONFLICT,
}

@Immutable
data class ModuleRiskFinding(
    val severity: ModuleRiskSeverity,
    val title: String,
    val detail: String,
    val sourceFile: String,
)

@Immutable
data class ModuleRiskReport(
    val moduleId: String = "",
    val moduleName: String = "",
    val moduleVersion: String = "",
    val findings: List<ModuleRiskFinding> = emptyList(),
) {
    val hasRisk: Boolean get() = findings.isNotEmpty()
    val hasCritical: Boolean get() = findings.any { it.severity == ModuleRiskSeverity.CRITICAL }
}

/**
 * Fast pre-flash static scanner for KernelSU module ZIPs.
 * Catches destructive shell commands, mount --bind stealth leaks (e.g. /sys/devices/soc0/serial_number),
 * silent keybox.xml overwrites, SELinux disabling, and locked-BL jailbreak TEE conflicts.
 */
object KacModuleRiskScanner {

    private data class RiskRule(
        val severity: ModuleRiskSeverity,
        val title: String,
        val pattern: Regex,
    )

    private val SCRIPT_FILES = setOf(
        "service.sh",
        "post-fs-data.sh",
        "customize.sh",
        "action.sh",
        "boot-completed.sh",
        "install.sh",
        "uninstall.sh",
    )

    private val TEE_MODULE_IDS = setOf(
        "tricky_store",
        "tricky_store_oss",
        "teesimulator",
        "teesimulator_rs",
        "ohmykeymint",
        "alwaysstrong",
    )

    private val RULES = listOf(
        RiskRule(
            severity = ModuleRiskSeverity.CRITICAL,
            title = "高危数据清除命令",
            pattern = Regex("""\brm\s+-[rRfF]{1,4}\s+(/data\b|/system\b|/vendor\b|/sdcard\b|/storage\b|\*\s*$)"""),
        ),
        RiskRule(
            severity = ModuleRiskSeverity.CRITICAL,
            title = "直接写入底层块设备",
            pattern = Regex("""\bdd\b[^\n]*\bof=/dev/block/"""),
        ),
        RiskRule(
            severity = ModuleRiskSeverity.CRITICAL,
            title = "格式化分区命令",
            pattern = Regex("""\b(mkfs\.[a-z0-9]+|mke2fs|wipefs)\b"""),
        ),
        RiskRule(
            severity = ModuleRiskSeverity.STEALTH_CONFLICT,
            title = "敏感硬件路径 Bind Mount（易触发检测红警）",
            pattern = Regex("""\bmount\b[^\n]*(--bind|-o\s+[^\s]*bind)[^\n]*(/sys/|/proc/|serial_number|cpuinfo|cmdline)"""),
        ),
        RiskRule(
            severity = ModuleRiskSeverity.STEALTH_CONFLICT,
            title = "修改或覆盖 TEE Keybox 文件",
            pattern = Regex("""(>|cp\s|mv\s|curl\s|wget\s)[^\n]*tricky_store/keybox\.xml"""),
        ),
        RiskRule(
            severity = ModuleRiskSeverity.STEALTH_CONFLICT,
            title = "关闭 SELinux 强制模式",
            pattern = Regex("""\bsetenforce\s+(0|permissive)\b""", RegexOption.IGNORE_CASE),
        ),
        RiskRule(
            severity = ModuleRiskSeverity.STEALTH_CONFLICT,
            title = "强制修改 Zygisk DenyList 策略",
            pattern = Regex("""denylist_enforce"""),
        ),
    )

    fun scanUris(context: Context, uris: List<Uri>): List<ModuleRiskReport> {
        val reports = mutableListOf<ModuleRiskReport>()
        for (uri in uris) {
            val report = scanUri(context, uri)
            if (report.hasRisk) reports.add(report)
        }
        return reports
    }

    fun scanUri(context: Context, uri: Uri): ModuleRiskReport {
        if (uri.scheme == "file" && uri.path != null) {
            return scanFile(File(uri.path!!))
        }
        val tmp = File.createTempFile("kac_scan_", ".zip", context.cacheDir)
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { out -> input.copyTo(out) }
            } ?: return ModuleRiskReport()
            scanFile(tmp)
        } catch (_: Throwable) {
            ModuleRiskReport()
        } finally {
            tmp.delete()
        }
    }

    fun scanFile(file: File): ModuleRiskReport {
        if (!file.exists() || !file.isFile) return ModuleRiskReport()
        return runCatching {
            ZipFile(file).use { zip ->
                var modId = ""
                var modName = file.name
                var modVer = ""

                zip.getEntry("module.prop")?.let { propEntry ->
                    zip.getInputStream(propEntry).bufferedReader().useLines { lines ->
                        lines.forEach { raw ->
                            val line = raw.trim()
                            when {
                                line.startsWith("id=") -> modId = line.substringAfter('=').trim()
                                line.startsWith("name=") -> modName = line.substringAfter('=').trim()
                                line.startsWith("version=") -> modVer = line.substringAfter('=').trim()
                            }
                        }
                    }
                }

                val findings = mutableListOf<ModuleRiskFinding>()
                val seenTitles = HashSet<String>()

                // Locked-BL Jailbreak device: warn if flashing a TEE override module
                val isLateLoad = runCatching { Natives.isLateLoadMode }.getOrDefault(false)
                if (isLateLoad && modId.lowercase() in TEE_MODULE_IDS) {
                    findings.add(
                        ModuleRiskFinding(
                            severity = ModuleRiskSeverity.STEALTH_CONFLICT,
                            title = "越狱模式无需刷入 TEE 伪造模块",
                            detail = "当前设备原厂硬件 TEE 完整，刷入 $modName 可能降级认证状态",
                            sourceFile = "module.prop",
                        )
                    )
                }

                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory) continue
                    val base = entry.name.substringAfterLast('/')
                    val isScript = base in SCRIPT_FILES || entry.name.endsWith(".sh")
                    if (!isScript) continue
                    if (entry.size > 512 * 1024L) continue // skip huge non-script blobs

                    val text = runCatching {
                        zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    }.getOrDefault("")
                    if (text.isBlank()) continue

                    val activeLines = text.lineSequence()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .toList()

                    for (rule in RULES) {
                        val hit = activeLines.firstOrNull { rule.pattern.containsMatchIn(it) }
                        if (hit != null && seenTitles.add("${rule.title}:${entry.name}")) {
                            findings.add(
                                ModuleRiskFinding(
                                    severity = rule.severity,
                                    title = rule.title,
                                    detail = hit.take(120),
                                    sourceFile = entry.name,
                                )
                            )
                        }
                    }
                }

                ModuleRiskReport(
                    moduleId = modId,
                    moduleName = modName,
                    moduleVersion = modVer,
                    findings = findings,
                )
            }
        }.getOrDefault(ModuleRiskReport())
    }
}
