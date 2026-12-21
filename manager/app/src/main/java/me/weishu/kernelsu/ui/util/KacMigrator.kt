package me.weishu.kernelsu.ui.util

import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.ksuApp
import java.io.File

@Immutable
data class KacMigrationInfo(
    val eligible: Boolean = false,
    val detectedSource: String = "",
    val targetPartition: String = "",
    val slotSuffix: String = "",
    val currentKmi: String = "",
    val isSupportedKmi: Boolean = true,
)

enum class KacMigrationPhase {
    IDLE,
    CONFIRM,
    RUNNING,
    SUCCESS,
    ERROR,
}

@Immutable
data class KacMigrationUiState(
    val phase: KacMigrationPhase = KacMigrationPhase.IDLE,
    val logs: List<String> = emptyList(),
    val errorMessage: String? = null,
)

/**
 * KernelAC (KAC) One-Tap Migration Engine.
 *
 * Allows existing KernelSU (or other root) users to install KernelAC, grant it root
 * via their current manager, and seamlessly switch to KernelAC's LKM + ksud daemon
 * with zero PC/ADB steps:
 * - Detects active slot, target partition (init_boot/boot), and exact GKI KMI
 * - Backs up current live partition to /data/adb/kac/migration_backup/pre_kac_boot.img
 * - Prefers existing stock backup (/data/adb/ksu/ksu_backup_*.img) when available,
 *   or cleanly repacks the live partition with KernelAC's bundled LKM
 * - Enforces strict byte-size validation and SHA-256 read-back verification with
 *   automatic rollback on any mismatch
 * - Atomically updates /data/adb/ksud while preserving all modules and root profiles
 */
object KacMigrator {
    private const val BACKUP_DIR = "/data/adb/kac/migration_backup"
    private const val PRE_BACKUP_IMG = "$BACKUP_DIR/pre_kac_boot.img"
    private const val WORK_DIR = "/data/local/tmp/kac_migrate"

    private fun bundledKsudPath(): String =
        File(ksuApp.applicationInfo.nativeLibraryDir, "libksud.so").absolutePath

    private fun bundledAdbRootPath(): String =
        File(ksuApp.applicationInfo.nativeLibraryDir, "libadbroot.so").absolutePath

    fun detect(
        isManager: Boolean,
        isRootAvailable: Boolean,
        isGki: Boolean,
    ): KacMigrationInfo {
        if (isManager || !isRootAvailable || !isGki) {
            return KacMigrationInfo(eligible = false)
        }

        val ksudBin = bundledKsudPath()
        val script = """
            SLOT=${'$'}(getprop ro.boot.slot_suffix 2>/dev/null)
            echo "SLOT=${'$'}SLOT"
            if [ -x "$ksudBin" ]; then
              KMI=${'$'}("$ksudBin" boot-info current-kmi 2>/dev/null | tail -n 1)
              echo "KMI=${'$'}KMI"
              if [ -n "${'$'}KMI" ]; then
                "$ksudBin" boot-info supported-kmis 2>/dev/null | grep -qxF "${'$'}KMI" && echo "SUP=1" || echo "SUP=0"
              else
                echo "SUP=0"
              fi
            else
              KMI=""
              echo "KMI="
              echo "SUP=0"
            fi
            SKIP_INIT_BOOT=0
            case "${'$'}KMI" in
              android12-*) SKIP_INIT_BOOT=1 ;;
            esac
            if [ "${'$'}SKIP_INIT_BOOT" = "0" ] && [ -e "/dev/block/by-name/init_boot${'$'}SLOT" ]; then
              echo "PART=/dev/block/by-name/init_boot${'$'}SLOT"
            elif [ -e "/dev/block/by-name/boot${'$'}SLOT" ]; then
              echo "PART=/dev/block/by-name/boot${'$'}SLOT"
            else
              echo "PART="
            fi
            if [ -x /data/adb/ksud ] || [ -d /data/adb/ksu ]; then
              echo "SRC=KernelSU"
            elif [ -d /data/adb/ap ]; then
              echo "SRC=APatch"
            elif command -v magisk >/dev/null 2>&1; then
              echo "SRC=Magisk"
            else
              echo "SRC=Root"
            fi
        """.trimIndent()

        val lines = runCatching {
            KsuCli.SHELL.newJob().add(script).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        val map = HashMap<String, String>()
        for (line in lines) {
            val eq = line.indexOf('=')
            if (eq > 0) {
                map[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
            }
        }

        val part = map["PART"].orEmpty()
        val kmi = map["KMI"].orEmpty()
        val src = map["SRC"].orEmpty().ifEmpty { "KernelSU" }
        val supported = map["SUP"] == "1"

        return KacMigrationInfo(
            eligible = part.isNotEmpty(),
            detectedSource = src,
            targetPartition = part,
            slotSuffix = map["SLOT"].orEmpty(),
            currentKmi = kmi,
            isSupportedKmi = supported,
        )
    }

    fun migrate(
        info: KacMigrationInfo,
        onLog: (String) -> Unit,
    ): Result<Unit> = runCatching {
        val ksudBin = bundledKsudPath()
        val adbRootBin = bundledAdbRootPath()

        if (!File(ksudBin).exists()) {
            error("当前安装包未内嵌 libksud.so，请使用正式发布版 KernelAC APK")
        }
        if (info.targetPartition.isEmpty()) {
            error("未找到可修补的 init_boot / boot 分区")
        }
        if (info.currentKmi.isEmpty() || !info.isSupportedKmi) {
            error("当前内核 KMI (${info.currentKmi.ifEmpty { "未知" }}) 暂未内嵌对应 LKM，已安全中止")
        }

        fun execOut(cmd: String): Pair<Boolean, List<String>> {
            val res = KsuCli.SHELL.newJob().add(cmd).to(ArrayList<String>(), ArrayList<String>()).exec()
            return res.isSuccess to (res.out + res.err)
        }

        val part = info.targetPartition
        onLog("[1/5] 检查目标分区与内核版本 (${info.currentKmi})…")
        val (sizeOk, sizeOut) = execOut("blockdev --getsize64 '$part' 2>/dev/null")
        val partSize = sizeOut.firstOrNull()?.trim()?.toLongOrNull() ?: 0L
        if (!sizeOk || partSize < 4L * 1024L * 1024L) {
            error("无法读取目标分区大小: $part")
        }
        onLog("  目标分区: $part (${partSize / (1024 * 1024)} MB)")

        onLog("[2/5] 备份当前分区以提供安全回滚兜底…")
        val (bakOk, bakOut) = execOut(
            """
            mkdir -p '$BACKUP_DIR' '$WORK_DIR' &&
            dd if='$part' of='$PRE_BACKUP_IMG' bs=4096 2>/dev/null &&
            sync &&
            sha256sum '$PRE_BACKUP_IMG'
            """.trimIndent()
        )
        val preBackupSha = bakOut.lastOrNull()?.trim()?.split(Regex("\\s+"))?.firstOrNull().orEmpty()
        if (!bakOk || preBackupSha.length != 64) {
            error("备份当前分区失败，已安全中止")
        }
        onLog("  已备份至 $PRE_BACKUP_IMG (${preBackupSha.take(12)}…)")

        onLog("[3/5] 正在生成 KernelAC 内核镜像 (KMI: ${info.currentKmi})…")
        // Prefer an existing stock KSU backup matching exact partition size to avoid double-patching
        val (_, stockFindOut) = execOut(
            """
            FOUND=""
            for f in /data/adb/ksu/ksu_backup_*.img /data/adb/env_fix_backup/init_boot*_backup.img; do
              if [ -f "${'$'}f" ] && [ "${'$'}(stat -c '%s' "${'$'}f" 2>/dev/null)" = "$partSize" ]; then
                FOUND="${'$'}f"
                break
              fi
            done
            echo "${'$'}FOUND"
            """.trimIndent()
        )
        val sourceImg = stockFindOut.firstOrNull()?.trim().orEmpty().ifEmpty { PRE_BACKUP_IMG }
        onLog("  修补源镜像: ${if (sourceImg == PRE_BACKUP_IMG) "当前分区（原地替换 LKM）" else sourceImg}")

        val (patchOk, patchOut) = execOut(
            """
            rm -rf '$WORK_DIR' && mkdir -p '$WORK_DIR' &&
            '$ksudBin' boot-patch -b '$sourceImg' --kmi '${info.currentKmi}' -o '$WORK_DIR'
            """.trimIndent()
        )
        if (!patchOk) {
            error("修补镜像失败: ${patchOut.takeLast(3).joinToString(" ")}")
        }

        val (_, imgFindOut) = execOut("ls '$WORK_DIR'/kernelsu_patched_*.img 2>/dev/null | head -n 1")
        val patchedImg = imgFindOut.firstOrNull()?.trim().orEmpty()
        if (patchedImg.isEmpty()) {
            error("未生成修补后的镜像文件")
        }

        val (_, pInfoOut) = execOut("stat -c '%s' '$patchedImg' && sha256sum '$patchedImg'")
        val patchedSize = pInfoOut.getOrNull(0)?.trim()?.toLongOrNull() ?: 0L
        val patchedSha = pInfoOut.getOrNull(1)?.trim()?.split(Regex("\\s+"))?.firstOrNull().orEmpty()
        if (patchedSize < 65536L || patchedSize > partSize || patchedSha.length != 64) {
            execOut("rm -rf '$WORK_DIR'")
            error("镜像大小校验失败 ($patchedSize / $partSize)，已中止刷入")
        }
        onLog("  修补镜像校验通过 (${patchedSize / 1024} KB · ${patchedSha.take(12)}…)")

        onLog("[4/5] 写入分区并执行 SHA-256 逐字节回读校验…")
        val (flashOk, _) = execOut(
            "blockdev --setrw '$part' 2>/dev/null || true; dd if='$patchedImg' of='$part' bs=4096 conv=fsync && sync"
        )
        val (_, rbOut) = execOut("head -c '$patchedSize' '$part' 2>/dev/null | sha256sum")
        val readbackSha = rbOut.firstOrNull()?.trim()?.split(Regex("\\s+"))?.firstOrNull().orEmpty()

        if (!flashOk || readbackSha != patchedSha) {
            onLog("  ⚠️ 回读校验不匹配，正在自动回滚原分区…")
            execOut("blockdev --setrw '$part' 2>/dev/null || true; dd if='$PRE_BACKUP_IMG' of='$part' bs=4096 conv=fsync && sync")
            execOut("rm -rf '$WORK_DIR'")
            error("分区回读 SHA-256 校验失败，已自动回滚至原备份镜像")
        }
        onLog("  SHA-256 逐字节回读 100% 匹配！")

        onLog("[5/5] 同步升级 KernelAC 守护进程 (/data/adb/ksud)，保留全部模块与配置…")
        val (ksudOk, ksudErr) = execOut(
            """
            mkdir -p /data/adb/ksu/bin /data/adb/ksu/lib ${KacShieldScope.KAC_DIR} &&
            cp '$ksudBin' /data/adb/ksud.new &&
            chmod 755 /data/adb/ksud.new &&
            mv /data/adb/ksud.new /data/adb/ksud &&
            ln -sf /data/adb/ksud /data/adb/ksu/bin/ksud 2>/dev/null || true &&
            if [ -f '$adbRootBin' ]; then
              cp '$adbRootBin' /data/adb/ksu/lib/libadbroot.so.new &&
              chmod 644 /data/adb/ksu/lib/libadbroot.so.new &&
              mv /data/adb/ksu/lib/libadbroot.so.new /data/adb/ksu/lib/libadbroot.so
            fi &&
            rm -rf '$WORK_DIR'
            """.trimIndent()
        )
        if (!ksudOk) {
            error("更新 /data/adb/ksud 失败: ${ksudErr.takeLast(2).joinToString(" ")}")
        }

        // Persist KernelAC environment guard so first boot under KernelAC is immediately hardened
        KacEnvGuard.enable()
        onLog("✅ 转换全部完成！点击下方「立即重启」即可正式进入 KernelAC。")
    }
}
