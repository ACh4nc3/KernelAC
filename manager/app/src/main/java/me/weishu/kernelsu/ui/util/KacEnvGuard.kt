package me.weishu.kernelsu.ui.util

import androidx.compose.runtime.Immutable
import com.topjohnwu.superuser.ShellUtils
import me.weishu.kernelsu.Natives

@Immutable
data class KacEnvReport(
    val hasRoot: Boolean = false,
    val selinuxHideActive: Boolean = false,
    val verifiedBootPropsOk: Boolean = false,
    val tmpDirPerm: String = "",
    val tmpDirPermOk: Boolean = false,
    val mountDriftClean: Boolean = false,
    val sceneInstalled: Boolean = false,
    val portGuardActive: Boolean = false,
    val accessibilityClean: Boolean = false,
    val bootGuardInstalled: Boolean = false,
    val protectedAppCount: Int = 0,
    val suiteMissingCoreCount: Int = 0,
) {
    val totalChecks: Int get() = 6

    val passedChecks: Int
        get() = listOf(
            selinuxHideActive,
            verifiedBootPropsOk,
            tmpDirPermOk,
            mountDriftClean,
            portGuardActive,
            bootGuardInstalled,
        ).count { it }

    val allClear: Boolean
        get() = hasRoot && passedChecks == totalChecks
}

/**
 * Built-in KernelAC (KAC) Environment Shield & Audit Engine.
 * Handles genuine environment hygiene without hooking or spoofing any detector app:
 * - Verifies KernelAC 5-path SELinux setprocattr side-channel hiding & AVC dontaudit silence
 * - Verifies zero-module Verified Boot & bootloader property alignment via native ksud resetprop
 * - Restores stock /data/local/tmp permissions (0771) and cleans startup leftovers
 * - Prevents runtime bind-mount drift on /proc/game_opt and /dev/scene
 * - Isolates local Scene daemon ports (8765/8788) in a dedicated Linux network namespace
 * - Audits native zero-module boot persistence and per-app shield count
 */
object KacEnvGuard {
    private const val GUARD_SCRIPT_PATH = "/data/adb/service.d/kac_env_guard.sh"
    private const val LEGACY_SCRIPT_PATH = "/data/adb/service.d/scene_env_guard.sh"

    private val GUARD_SCRIPT_BODY = """
#!/system/bin/sh
# KernelAC (KAC) built-in environment guard

apply_selinux_dontaudit() {
  if [ -x /data/adb/ksud ]; then
    /data/adb/ksud sepolicy patch "dontaudit domain ksu * *" >/dev/null 2>&1 || true
    /data/adb/ksud sepolicy patch "dontaudit domain ksu_file * *" >/dev/null 2>&1 || true
  fi
}

align_verified_boot_props() {
  [ -x /data/adb/ksud ] || return 0
  for pair in \
    "ro.boot.warranty_bit=0" \
    "ro.warranty_bit=0" \
    "sys.oem_unlock_allowed=0" \
    "ro.debuggable=0" \
    "ro.secure=1"
  do
    k=${'$'}{pair%%=*}
    v=${'$'}{pair#*=}
    cur=${'$'}(getprop "${'$'}k" 2>/dev/null)
    if [ -n "${'$'}cur" ] && [ "${'$'}cur" != "${'$'}v" ]; then
      /data/adb/ksud resetprop -n "${'$'}k" "${'$'}v" >/dev/null 2>&1 || true
    fi
  done
  if [ -f /data/adb/kac/keybox.xml ] || ( [ -f /data/adb/tricky_store/keybox.xml ] && [ -d /data/adb/modules/tricky_store ] && [ ! -e /data/adb/modules/tricky_store/disable ] ); then
    for pair in \
      "ro.boot.verifiedbootstate=green" \
      "vendor.boot.verifiedbootstate=green" \
      "ro.boot.flash.locked=1" \
      "ro.boot.vbmeta.device_state=locked" \
      "ro.boot.veritymode=enforcing"
    do
      k=${'$'}{pair%%=*}
      v=${'$'}{pair#*=}
      cur=${'$'}(getprop "${'$'}k" 2>/dev/null)
      if [ -n "${'$'}cur" ] && [ "${'$'}cur" != "${'$'}v" ]; then
        /data/adb/ksud resetprop -n "${'$'}k" "${'$'}v" >/dev/null 2>&1 || true
      fi
    done
  fi
}

isolate_scene_netns() {
  SCENE_BIN=/data/data/com.omarea.vtools/files/scene-daemon
  [ -x "${'$'}SCENE_BIN" ] || return 0
  # If scene-daemon is listening in host netns (8765/8788), restart it in an isolated Linux netns
  if ss -lnt 2>/dev/null | grep -qE ':(8765|8788)\b'; then
    killall scene-daemon 2>/dev/null || true
    sleep 0.4
    nohup unshare -n /system/bin/sh -c "ip link set lo up; exec ${'$'}SCENE_BIN" >/dev/null 2>&1 < /dev/null &
    sleep 1
  fi
}

apply_firewall() {
  SCENE_UID=${'$'}(stat -c '%u' /data/data/com.omarea.vtools 2>/dev/null)
  [ -z "${'$'}SCENE_UID" ] && return 0

  for IPT in iptables ip6tables; do
    ${'$'}IPT -D OUTPUT -p tcp -m multiport --dports 8765,8788 -j KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -D INPUT ! -i lo -p tcp --dport 8788 -j REJECT --reject-with tcp-reset 2>/dev/null || true
    ${'$'}IPT -F KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -X KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -N KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -A KAC_PORT_GUARD -m owner --uid-owner 0 -j RETURN
    ${'$'}IPT -A KAC_PORT_GUARD -m owner --uid-owner "${'$'}SCENE_UID" -j RETURN
    ${'$'}IPT -A KAC_PORT_GUARD -p tcp -j REJECT --reject-with tcp-reset
    ${'$'}IPT -I OUTPUT 1 -p tcp -m multiport --dports 8765,8788 -j KAC_PORT_GUARD
    ${'$'}IPT -I INPUT 1 ! -i lo -p tcp --dport 8788 -j REJECT --reject-with tcp-reset
  done
}

patch_scene_powercfg() {
  PCFG=/data/data/com.omarea.vtools/files/powercfg.sh
  [ -f "${'$'}PCFG" ] || return 0
  if grep -q "hide_value /proc/game_opt/cpu_max_freq" "${'$'}PCFG"; then
    sed -i "s|hide_value /proc/game_opt/cpu_max_freq '0:2147483647 1:2147483647 2:2147483647 3:2147483647 4:2147483647 5:2147483647 6:2147483647 7:2147483647'|lock_value '0:2147483647 1:2147483647 2:2147483647 3:2147483647 4:2147483647 5:2147483647 6:2147483647 7:2147483647' /proc/game_opt/cpu_max_freq|g" "${'$'}PCFG"
    sed -i "s|hide_value /proc/game_opt/cpu_min_freq '0:0 1:0 2:0 3:0 4:0 5:0 6:0 7:0'|lock_value '0:0 1:0 2:0 3:0 4:0 5:0 6:0 7:0' /proc/game_opt/cpu_min_freq|g" "${'$'}PCFG"
  fi
}

cleanup_artifacts() {
  rm -f /data/local/tmp/input_devices /cache/USER-NAME
  chmod 0771 /data/local/tmp 2>/dev/null || true
  if grep -qE "/dev/scene|/proc/game_opt" /proc/mounts 2>/dev/null; then
    for i in 1 2 3 4; do
      umount /proc/game_opt/cpu_max_freq 2>/dev/null || true
      umount /proc/game_opt/cpu_min_freq 2>/dev/null || true
      umount /dev/scene/proc/game_opt/cpu_max_freq 2>/dev/null || true
      umount /dev/scene/proc/game_opt/cpu_min_freq 2>/dev/null || true
    done
    grep -q "/dev/scene" /proc/mounts 2>/dev/null || rm -rf /dev/scene
  fi
}

if [ "${'$'}1" = "--now" ]; then
  align_verified_boot_props
  apply_selinux_dontaudit
  patch_scene_powercfg
  isolate_scene_netns
  apply_firewall
  cleanup_artifacts
  exit 0
fi

while [ "${'$'}(getprop sys.boot_completed)" != "1" ]; do sleep 2; done

align_verified_boot_props
apply_selinux_dontaudit
patch_scene_powercfg
isolate_scene_netns
apply_firewall
cleanup_artifacts

for _ in 1 2 3 4 5; do
  sleep 15
  patch_scene_powercfg
  isolate_scene_netns
  cleanup_artifacts
done

if [ -n "${'$'}(pidof scene-daemon)" ]; then
  am force-stop com.omarea.vtools 2>/dev/null || true
fi
""".trimIndent()

    fun isEnabled(): Boolean {
        val out = ShellUtils.fastCmd(
            KsuCli.SHELL,
            "([ ! -f ${KacShieldScope.STEALTH_DISABLED_PATH} ] || [ -f $GUARD_SCRIPT_PATH ]) && echo 1 || echo 0"
        )
        return out.trim() == "1"
    }

    fun enable(): Boolean {
        val b64 = android.util.Base64.encodeToString(
            GUARD_SCRIPT_BODY.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        val cmd = """
            mkdir -p ${KacShieldScope.KAC_DIR} /data/adb/service.d &&
            rm -f ${KacShieldScope.STEALTH_DISABLED_PATH} &&
            echo '$b64' | base64 -d > $GUARD_SCRIPT_PATH &&
            chmod 755 $GUARD_SCRIPT_PATH &&
            sh $GUARD_SCRIPT_PATH --now
        """.trimIndent()
        return KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
    }

    fun disable(): Boolean {
        val cmd = """
            mkdir -p ${KacShieldScope.KAC_DIR} &&
            touch ${KacShieldScope.STEALTH_DISABLED_PATH} &&
            rm -f $GUARD_SCRIPT_PATH
            for IPT in iptables ip6tables; do
              ${'$'}IPT -D OUTPUT -p tcp -m multiport --dports 8765,8788 -j KAC_PORT_GUARD 2>/dev/null || true
              ${'$'}IPT -D INPUT ! -i lo -p tcp --dport 8788 -j REJECT --reject-with tcp-reset 2>/dev/null || true
              ${'$'}IPT -F KAC_PORT_GUARD 2>/dev/null || true
              ${'$'}IPT -X KAC_PORT_GUARD 2>/dev/null || true
            done
        """.trimIndent()
        return KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
    }

    fun audit(isRootAvailable: Boolean): KacEnvReport {
        if (!isRootAvailable) {
            return KacEnvReport(hasRoot = false)
        }
        val selinuxHide = runCatching {
            Natives.isManager && Natives.isSelinuxHideEnabled()
        }.getOrDefault(false)

        val script = """
            echo "VBS=${'$'}(getprop ro.boot.verifiedbootstate 2>/dev/null)"
            echo "LOCK=${'$'}(getprop ro.boot.flash.locked 2>/dev/null)"
            echo "TMP=${'$'}(stat -c '%a' /data/local/tmp 2>/dev/null)"
            echo "LEFTOVER=${'$'}([ -e /data/local/tmp/input_devices ] || [ -e /cache/USER-NAME ] && echo 1 || echo 0)"
            echo "MOUNT=${'$'}(grep -qE '/dev/scene|/proc/game_opt' /proc/mounts 2>/dev/null && echo 1 || echo 0)"
            echo "SCENE=${'$'}([ -d /data/data/com.omarea.vtools ] && echo 1 || echo 0)"
            echo "IPT=${'$'}( (! ss -lnt 2>/dev/null | grep -qE ':(8765|8788)\b' ) || iptables -S OUTPUT 2>/dev/null | grep -qE 'KAC_PORT_GUARD|SCENE_PORT_GUARD' && echo 1 || echo 0)"
            echo "A11Y=${'$'}(settings get secure enabled_accessibility_services 2>/dev/null)"
            echo "BOOT=${'$'}([ ! -f ${KacShieldScope.STEALTH_DISABLED_PATH} ] || [ -f $GUARD_SCRIPT_PATH ] || [ -f $LEGACY_SCRIPT_PATH ] && echo 1 || echo 0)"
            echo "SHIELD_CNT=${'$'}([ -f ${KacShieldScope.SHIELD_APPS_PATH} ] && grep -cve '^\s*$' ${KacShieldScope.SHIELD_APPS_PATH} 2>/dev/null || echo 0)"
            MISSING=0
            for m in zygisksu tricky_store hma_oss_zygisk; do
              if [ ! -d "/data/adb/modules/${'$'}m" ] || [ -f "/data/adb/modules/${'$'}m/disable" ] || [ -f "/data/adb/modules/${'$'}m/remove" ]; then
                MISSING=${'$'}((MISSING + 1))
              fi
            done
            echo "SUITE_MISS=${'$'}MISSING"
        """.trimIndent()

        val result = runCatching {
            KsuCli.SHELL.newJob().add(script).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        val map = HashMap<String, String>()
        for (line in result) {
            val idx = line.indexOf('=')
            if (idx > 0) {
                map[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
            }
        }

        val vbs = map["VBS"].orEmpty()
        val lock = map["LOCK"].orEmpty()
        val verifiedBootOk = (vbs.isEmpty() || vbs == "green") && (lock.isEmpty() || lock == "1")
        val tmpPerm = map["TMP"].orEmpty()
        val hasLeftover = map["LEFTOVER"] == "1"
        val hasMountDrift = map["MOUNT"] == "1"
        val sceneInstalled = map["SCENE"] == "1"
        val iptGuard = map["IPT"] == "1"
        val a11yRaw = map["A11Y"].orEmpty()
        val a11yClean = a11yRaw.isEmpty() || a11yRaw == "null"
        val bootInstalled = map["BOOT"] == "1"
        val protectedCount = map["SHIELD_CNT"]?.toIntOrNull() ?: 0
        val suiteMissingCore = map["SUITE_MISS"]?.toIntOrNull() ?: 0

        return KacEnvReport(
            hasRoot = true,
            selinuxHideActive = selinuxHide,
            verifiedBootPropsOk = verifiedBootOk,
            tmpDirPerm = tmpPerm,
            tmpDirPermOk = tmpPerm == "771" && !hasLeftover,
            mountDriftClean = !hasMountDrift,
            sceneInstalled = sceneInstalled,
            portGuardActive = !sceneInstalled || iptGuard,
            accessibilityClean = a11yClean,
            bootGuardInstalled = bootInstalled,
            protectedAppCount = protectedCount,
            suiteMissingCoreCount = suiteMissingCore,
        )
    }

    fun hardenNow(isRootAvailable: Boolean): KacEnvReport {
        if (!isRootAvailable) return KacEnvReport(hasRoot = false)
        try {
            if (Natives.isManager && !Natives.isSelinuxHideEnabled()) {
                if (Natives.setSelinuxHideEnabled(true) == 0) {
                    execKsud("feature save", true)
                }
            }
        } catch (_: Throwable) {
        }
        enable()
        return audit(true)
    }
}
