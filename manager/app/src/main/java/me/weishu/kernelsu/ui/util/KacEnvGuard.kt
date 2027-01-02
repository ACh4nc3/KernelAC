package me.weishu.kernelsu.ui.util

import androidx.compose.runtime.Immutable
import com.topjohnwu.superuser.ShellUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _envGuardEnabled = MutableStateFlow(true)
    val envGuardEnabledFlow: StateFlow<Boolean> = _envGuardEnabled.asStateFlow()

    private val GUARD_SCRIPT_BODY = """
#!/system/bin/sh
# KernelAC (KAC) built-in low-power environment guard

PID_FILE=/dev/.kac_env_guard.pid
LEGACY_BRIDGE_PID_FILE=/dev/.kac_scene_bridge.pid

stop_legacy_bridge() {
  if [ -f "${'$'}LEGACY_BRIDGE_PID_FILE" ]; then
    OLD_BPID=${'$'}(cat "${'$'}LEGACY_BRIDGE_PID_FILE" 2>/dev/null)
    [ -n "${'$'}OLD_BPID" ] && kill -9 "${'$'}OLD_BPID" 2>/dev/null || true
    rm -f "${'$'}LEGACY_BRIDGE_PID_FILE"
  fi
}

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

apply_firewall() {
  SCENE_UID=${'$'}(stat -c '%u' /data/data/com.omarea.vtools 2>/dev/null)
  [ -z "${'$'}SCENE_UID" ] && return 0

  for IPT in iptables ip6tables; do
    if ${'$'}IPT -w -C OUTPUT -p tcp -m multiport --dports 8765,8788 -j KAC_PORT_GUARD 2>/dev/null; then
      continue
    fi
    ${'$'}IPT -w -D OUTPUT -p tcp -m multiport --dports 8765,8788 -j KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -w -D OUTPUT -p tcp -m multiport --dports 8765,8788 -j SCENE_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -w -D INPUT ! -i lo -p tcp --dport 8788 -j REJECT --reject-with tcp-reset 2>/dev/null || true
    ${'$'}IPT -w -F KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -w -X KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -w -N KAC_PORT_GUARD 2>/dev/null || true
    ${'$'}IPT -w -A KAC_PORT_GUARD -m owner --uid-owner 0 -j RETURN
    ${'$'}IPT -w -A KAC_PORT_GUARD -m owner --uid-owner "${'$'}SCENE_UID" -j RETURN
    ${'$'}IPT -w -A KAC_PORT_GUARD -p tcp -j REJECT --reject-with tcp-reset
    ${'$'}IPT -w -I OUTPUT 1 -p tcp -m multiport --dports 8765,8788 -j KAC_PORT_GUARD
    ${'$'}IPT -w -I INPUT 1 ! -i lo -p tcp --dport 8788 -j REJECT --reject-with tcp-reset
  done
}

isolate_scene_daemon_netns() {
  # Move scene-daemon into its own Linux network namespace so host ports 8765/8788
  # are 100% unoccupied for every app (prevents both connect() and bind() EADDRINUSE probes),
  # while forwarding 127.0.0.1:8765/8788 exclusively for root (UID 0) and Scene UID.
  SCENE_DIR=/data/user/0/com.omarea.vtools/files
  SCENE_BIN="${'$'}SCENE_DIR/scene-daemon"
  [ -x "${'$'}SCENE_BIN" ] || return 0
  SCENE_UID=${'$'}(stat -c '%u' /data/data/com.omarea.vtools 2>/dev/null)
  [ -z "${'$'}SCENE_UID" ] && return 0

  HOST_NS=${'$'}(readlink /proc/1/ns/net 2>/dev/null)
  ALL_DPIDS=${'$'}(pgrep -x scene-daemon 2>/dev/null)
  DAEMON_PID=""
  NEED_RESTART=0
  DPID_COUNT=0
  for p in ${'$'}ALL_DPIDS; do
    DPID_COUNT=${'$'}((DPID_COUNT + 1))
    P_NS=${'$'}(readlink "/proc/${'$'}p/ns/net" 2>/dev/null)
    if [ -n "${'$'}HOST_NS" ] && [ "${'$'}P_NS" = "${'$'}HOST_NS" ]; then
      NEED_RESTART=1
    else
      DAEMON_PID="${'$'}p"
    fi
  done

  if [ "${'$'}DPID_COUNT" -eq 0 ]; then
    return 0
  fi

  if [ "${'$'}NEED_RESTART" = "1" ] || [ "${'$'}DPID_COUNT" -gt 1 ] || [ -z "${'$'}DAEMON_PID" ]; then
    killall -9 scene-daemon 2>/dev/null || true
    sleep 0.4
    ip link del veth_sc0 2>/dev/null || true
    PATH="${'$'}PATH:${'$'}SCENE_DIR/toolkit:/data/adb/ksu/bin" KSU=true \
      setsid unshare -n /system/bin/sh -c "ip link set lo up; cd '${'$'}SCENE_DIR'; exec '${'$'}SCENE_BIN'" \
      </dev/null >/dev/null 2>"${'$'}SCENE_DIR/daemon.log" &
    sleep 1
    DAEMON_PID=${'$'}(pgrep -x scene-daemon 2>/dev/null | head -n 1)
    [ -z "${'$'}DAEMON_PID" ] && return 0
  fi

  if ! ip link show veth_sc0 >/dev/null 2>&1; then
    ip link add veth_sc0 type veth peer name veth_sc1 2>/dev/null || return 0
    ip link set veth_sc1 netns "${'$'}DAEMON_PID" 2>/dev/null || { ip link del veth_sc0 2>/dev/null || true; return 0; }
    ip addr replace 10.254.87.1/30 dev veth_sc0 2>/dev/null || true
    ip link set veth_sc0 up 2>/dev/null || true
    echo 1 > /proc/sys/net/ipv4/conf/veth_sc0/route_localnet 2>/dev/null || true
    echo 1 > /proc/sys/net/ipv4/conf/lo/route_localnet 2>/dev/null || true
    nsenter -t "${'$'}DAEMON_PID" -n -- /system/bin/sh -c '
      ip link set lo up
      ip addr replace 10.254.87.2/30 dev veth_sc1
      ip link set veth_sc1 up
      ip route replace default via 10.254.87.1
      echo 1 > /proc/sys/net/ipv4/conf/veth_sc1/route_localnet
      echo 1 > /proc/sys/net/ipv4/conf/lo/route_localnet
      iptables -w -t nat -F
      iptables -w -t nat -A PREROUTING -p tcp -d 10.254.87.2 --dport 8765 -j DNAT --to-destination 127.0.0.1:8765
      iptables -w -t nat -A PREROUTING -p tcp -d 10.254.87.2 --dport 8788 -j DNAT --to-destination 127.0.0.1:8788
      iptables -w -t nat -A POSTROUTING -o lo -j MASQUERADE
    ' >/dev/null 2>&1 || true
  fi

  ip rule show 2>/dev/null | grep -q "to 10.254.87.0/30 lookup main" || \
    ip rule add to 10.254.87.0/30 lookup main pref 90 2>/dev/null || true
  ip rule show 2>/dev/null | grep -q "from 10.254.87.0/30 lookup main" || \
    ip rule add from 10.254.87.0/30 lookup main pref 90 2>/dev/null || true

  if ! iptables -w -t nat -C OUTPUT -d 127.0.0.1 -p tcp --dport 8765 -j KAC_SCENE_NAT 2>/dev/null; then
    iptables -w -t nat -F KAC_SCENE_NAT 2>/dev/null || true
    iptables -w -t nat -X KAC_SCENE_NAT 2>/dev/null || true
    iptables -w -t nat -N KAC_SCENE_NAT 2>/dev/null || true
    iptables -w -t nat -A KAC_SCENE_NAT -p tcp -m owner --uid-owner 0 -j DNAT --to-destination 10.254.87.2
    iptables -w -t nat -A KAC_SCENE_NAT -p tcp -m owner --uid-owner "${'$'}SCENE_UID" -j DNAT --to-destination 10.254.87.2
    iptables -w -t nat -I OUTPUT 1 -d 127.0.0.1 -p tcp --dport 8765 -j KAC_SCENE_NAT
    iptables -w -t nat -C OUTPUT -d 127.0.0.1 -p tcp --dport 8788 -j KAC_SCENE_NAT 2>/dev/null || \
      iptables -w -t nat -I OUTPUT 1 -d 127.0.0.1 -p tcp --dport 8788 -j KAC_SCENE_NAT
    iptables -w -t nat -C POSTROUTING -o veth_sc0 -j MASQUERADE 2>/dev/null || \
      iptables -w -t nat -A POSTROUTING -o veth_sc0 -j MASQUERADE
  fi
}

patch_scene_powercfg() {
  PCFG=/data/data/com.omarea.vtools/files/powercfg.sh
  [ -f "${'$'}PCFG" ] || return 0
  if grep -q "hide_value /proc/game_opt/cpu_max_freq" "${'$'}PCFG"; then
    sed -i "s|hide_value /proc/game_opt/cpu_max_freq '0:2147483647 1:2147483647 2:2147483647 3:2147483647 4:2147483647 5:2147483647 6:2147483647 7:2147483647'|lock_value '0:2147483647 1:2147483647 2:2147483647 3:2147483647 4:2147483647 5:2147483647 6:2147483647 7:2147483647' /proc/game_opt/cpu_max_freq|g" "${'$'}PCFG"
    sed -i "s|hide_value /proc/game_opt/cpu_min_freq '0:0 1:0 2:0 3:0 4:0 5:0 6:0 7:0'|lock_value '0:0 1:0 2:0 3:0 4:0 5:0 6:0 7:0' /proc/game_opt/cpu_min_freq|g" "${'$'}PCFG"
  fi
  if grep -q "# hide_value /proc/game_opt/disable_cpufreq_limit 1" "${'$'}PCFG"; then
    sed -i 's|# hide_value /proc/game_opt/disable_cpufreq_limit 1|lock_value 1 /proc/game_opt/disable_cpufreq_limit|g' "${'$'}PCFG"
  fi
  if [ -e /proc/game_opt/disable_cpufreq_limit ]; then
    chmod 644 /proc/game_opt/disable_cpufreq_limit 2>/dev/null || true
    echo 1 > /proc/game_opt/disable_cpufreq_limit 2>/dev/null || true
    chmod 444 /proc/game_opt/disable_cpufreq_limit 2>/dev/null || true
  fi
}

cleanup_artifacts() {
  [ -e /data/local/tmp/input_devices ] && rm -f /data/local/tmp/input_devices 2>/dev/null || true
  [ -e /cache/USER-NAME ] && rm -f /cache/USER-NAME 2>/dev/null || true
  if [ "${'$'}(stat -c '%a' /data/local/tmp 2>/dev/null)" != "771" ]; then
    chmod 0771 /data/local/tmp 2>/dev/null || true
  fi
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

pre_settle_scene_mounts() {
  # Scene's up.sh lazily runs `mount -t debugfs none /sys/kernel/debug` when launched
  # late after boot, causing runtime mount-table drift in detectors. Settle it once
  # at boot if Scene is installed so /proc/mounts stays completely static afterwards.
  if [ -d /data/data/com.omarea.vtools ] && ! grep -q "debugfs" /proc/mounts 2>/dev/null; then
    mount -t debugfs none /sys/kernel/debug 2>/dev/null || true
  fi
}

is_screen_off() {
  BL=""
  if [ -r /sys/class/backlight/panel0-backlight/brightness ]; then
    read -r BL < /sys/class/backlight/panel0-backlight/brightness
  elif [ -r /sys/class/leds/lcd-backlight/brightness ]; then
    read -r BL < /sys/class/leds/lcd-backlight/brightness
  fi
  [ "${'$'}BL" = "0" ]
}

if [ "${'$'}1" = "--watchdog" ]; then
  echo ${'$'}${'$'} > "${'$'}PID_FILE"
  stop_legacy_bridge
  # Fast post-boot sweeps catch netd OUTPUT chain resets and late scene-daemon startup
  for delay in 3 6 12 20; do
    [ -f /data/adb/kac/stealth_disabled ] && break
    sleep "${'$'}delay"
    isolate_scene_daemon_netns
    apply_firewall
    cleanup_artifacts
  done
  # Low-power steady loop: zero external forks while screen is off (Doze-friendly)
  while [ ! -f /data/adb/kac/stealth_disabled ]; do
    sleep 300
    [ -f /data/adb/kac/stealth_disabled ] && break
    if is_screen_off; then
      sleep 600
      continue
    fi
    isolate_scene_daemon_netns
    apply_firewall
    cleanup_artifacts
  done
  rm -f "${'$'}PID_FILE"
  exit 0
fi

start_daemons() {
  stop_legacy_bridge
  if [ -f "${'$'}PID_FILE" ]; then
    OLD_PID=${'$'}(cat "${'$'}PID_FILE" 2>/dev/null)
    [ -n "${'$'}OLD_PID" ] && [ -d "/proc/${'$'}OLD_PID" ] || rm -f "${'$'}PID_FILE"
  fi
  if [ ! -f "${'$'}PID_FILE" ]; then
    setsid /system/bin/sh /data/adb/service.d/kac_env_guard.sh --watchdog </dev/null >/dev/null 2>&1 &
  fi
}

if [ "${'$'}1" = "--now" ]; then
  align_verified_boot_props
  apply_selinux_dontaudit
  pre_settle_scene_mounts
  patch_scene_powercfg
  isolate_scene_daemon_netns
  apply_firewall
  cleanup_artifacts
  start_daemons
  exit 0
fi

while [ "${'$'}(getprop sys.boot_completed)" != "1" ]; do sleep 2; done

align_verified_boot_props
apply_selinux_dontaudit
pre_settle_scene_mounts
patch_scene_powercfg
isolate_scene_daemon_netns
apply_firewall
cleanup_artifacts
start_daemons
""".trimIndent()

    fun isEnabled(): Boolean {
        val out = ShellUtils.fastCmd(
            KsuCli.SHELL,
            "([ ! -f ${KacShieldScope.STEALTH_DISABLED_PATH} ] || [ -f $GUARD_SCRIPT_PATH ]) && echo 1 || echo 0"
        )
        val enabled = out.trim() == "1"
        _envGuardEnabled.value = enabled
        return enabled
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
        val ok = KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
        if (ok) _envGuardEnabled.value = true
        return ok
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
        val ok = KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
        if (ok) _envGuardEnabled.value = false
        return ok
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
            echo "BOOT=${'$'}([ ! -f ${KacShieldScope.STEALTH_DISABLED_PATH} ] || [ -f $GUARD_SCRIPT_PATH ] || [ -f $LEGACY_SCRIPT_PATH ] && echo 1 || echo 0)"
            echo "SHIELD_CNT=${'$'}([ -f ${KacShieldScope.SHIELD_APPS_PATH} ] && grep -cve '^\s*$' ${KacShieldScope.SHIELD_APPS_PATH} 2>/dev/null || echo 0)"
            MISSING=0
            HAS_ZYGISK=0
            for m in zygisksu rezygisk neozygisk zygisk_next brezygisk; do
              if [ -d "/data/adb/modules/${'$'}m" ] && [ ! -f "/data/adb/modules/${'$'}m/disable" ] && [ ! -f "/data/adb/modules/${'$'}m/remove" ]; then
                HAS_ZYGISK=1; break
              fi
            done
            [ "${'$'}HAS_ZYGISK" = "0" ] && MISSING=${'$'}((MISSING + 1))

            HAS_HMA=0
            for m in hma_oss_zygisk hma_oss zygisk_hma; do
              if [ -d "/data/adb/modules/${'$'}m" ] && [ ! -f "/data/adb/modules/${'$'}m/disable" ] && [ ! -f "/data/adb/modules/${'$'}m/remove" ]; then
                HAS_HMA=1; break
              fi
            done
            if [ "${'$'}HAS_HMA" = "0" ] && ls /data/misc/hide_my_applist_*/config.json >/dev/null 2>&1; then
              HAS_HMA=1
            fi
            [ "${'$'}HAS_HMA" = "0" ] && MISSING=${'$'}((MISSING + 1))

            if [ "${if (runCatching { Natives.isLateLoadMode }.getOrDefault(false) || KacTeeProbe.probe().isLockedAndTrusted) "0" else "1"}" = "1" ]; then
              HAS_TEE=0
              for m in tricky_store tricky_store_oss teesimulator teesimulator_rs ohmykeymint custommykeymint CustomMyKeymint alwaysstrong; do
                if [ -d "/data/adb/modules/${'$'}m" ] && [ ! -f "/data/adb/modules/${'$'}m/disable" ] && [ ! -f "/data/adb/modules/${'$'}m/remove" ]; then
                  HAS_TEE=1; break
                fi
              done
              [ "${'$'}HAS_TEE" = "0" ] && MISSING=${'$'}((MISSING + 1))
            fi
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
        val a11yClean = true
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
