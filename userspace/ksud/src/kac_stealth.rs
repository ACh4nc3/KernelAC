//! KernelAC (KAC) Zero-Module Native Stealth & Environment Hygiene Engine.
//!
//! Runs directly inside `ksud` during `post-fs-data` (before `zygote` starts) and
//! `boot-completed`, providing clean out-of-the-box environment protection even when
//! zero third-party root modules are installed.

use crate::defs;
use log::{info, warn};
use prop_rs_android::resetprop::ResetProp;
use prop_rs_android::sys_prop;
use std::fs::{self, Permissions};
use std::os::unix::fs::PermissionsExt;
use std::path::Path;
use std::process::Command;
use std::thread;
use std::time::Duration;

/// Properties aligned before `zygote` starts so unlocked bootloaders do not leak
/// non-stock Verified Boot or debug flags to unprivileged apps.
/// Only properties that already exist on the device and deviate from stock values
/// are updated; stock security patch dates are never fabricated or overwritten.
const VERIFIED_BOOT_PROPS: &[(&str, &str)] = &[
    ("ro.boot.verifiedbootstate", "green"),
    ("vendor.boot.verifiedbootstate", "green"),
    ("ro.boot.flash.locked", "1"),
    ("ro.boot.vbmeta.device_state", "locked"),
    ("ro.boot.veritymode", "enforcing"),
    ("ro.boot.warranty_bit", "0"),
    ("ro.warranty_bit", "0"),
    ("sys.oem_unlock_allowed", "0"),
    ("ro.debuggable", "0"),
    ("ro.secure", "1"),
];

const SELINUX_DONTAUDIT_RULES: &str = "\
dontaudit domain ksu * *\n\
dontaudit domain ksu_file * *";

/// Returns whether the built-in KernelAC zero-module stealth engine is active.
/// Enabled by default; users may opt out via `/data/adb/kac/stealth_disabled`.
#[must_use]
pub fn is_enabled() -> bool {
    !Path::new(defs::KAC_STEALTH_DISABLED_PATH).exists()
}

/// Early boot hygiene executed in `post-fs-data` before `zygote` spawns.
pub fn on_post_fs_data() {
    if !is_enabled() {
        info!("KernelAC stealth engine disabled by user opt-out marker");
        return;
    }

    if let Err(e) = crate::utils::ensure_dir_exists(defs::KAC_DIR) {
        warn!("KernelAC: failed to ensure config dir: {e}");
    }

    sanitize_verified_boot_props();
    apply_selinux_dontaudit();
}

/// Late boot hygiene executed after `sys.boot_completed=1` in a detached worker thread.
pub fn on_boot_completed() {
    if !is_enabled() {
        return;
    }

    if let Err(e) = thread::Builder::new()
        .name("kac-stealth".to_string())
        .spawn(run_post_boot_hygiene)
    {
        warn!("KernelAC: failed to spawn boot hygiene worker: {e}");
    }
}

fn sanitize_verified_boot_props() {
    if let Err(e) = sys_prop::init() {
        warn!("KernelAC: sys_prop::init failed during post-fs-data: {e}");
        return;
    }

    let rp = ResetProp {
        skip_svc: true,
        persistent: false,
        persist_only: false,
        verbose: false,
        show_context: false,
        rebuild: false,
    };

    let mut updated = 0usize;
    for &(name, target) in VERIFIED_BOOT_PROPS {
        if let Some(current) = rp.get(name)
            && !current.is_empty()
            && current != target
        {
            match rp.set(name, target) {
                Ok(_) => {
                    updated += 1;
                    info!("KernelAC: aligned prop {name} ({current} -> {target})");
                }
                Err(e) => {
                    warn!("KernelAC: failed to align prop {name}: {e}");
                }
            }
        }
    }

    info!("KernelAC: post-fs-data Verified Boot prop hygiene complete ({updated} updated)");
}

fn apply_selinux_dontaudit() {
    if let Err(e) = crate::sepolicy::live_patch(SELINUX_DONTAUDIT_RULES) {
        warn!("KernelAC: sepolicy dontaudit live_patch failed: {e}");
    } else {
        info!("KernelAC: SELinux AVC dontaudit rules active");
    }
}

fn run_post_boot_hygiene() {
    log_shield_scope_summary();
    cleanup_tmp_and_mounts();
    guard_scene_if_installed();

    // Follow-up sweeps catch late-starting background schedulers (e.g. Scene)
    for _ in 0..4 {
        thread::sleep(Duration::from_secs(15));
        if !is_enabled() {
            return;
        }
        cleanup_tmp_and_mounts();
        guard_scene_if_installed();
    }
}

fn log_shield_scope_summary() {
    let path = Path::new(defs::KAC_SHIELD_APPS_PATH);
    if let Ok(content) = fs::read_to_string(path) {
        let count = content
            .lines()
            .map(str::trim)
            .filter(|line| !line.is_empty() && !line.starts_with('#'))
            .count();
        info!("KernelAC: per-app shield scope active for {count} package(s)");
    }
}

fn cleanup_tmp_and_mounts() {
    for leftover in ["/data/local/tmp/input_devices", "/cache/USER-NAME"] {
        let path = Path::new(leftover);
        if path.exists() {
            let _ = fs::remove_file(path);
        }
    }

    let tmp_dir = Path::new("/data/local/tmp");
    if tmp_dir.is_dir() {
        let _ = fs::set_permissions(tmp_dir, Permissions::from_mode(0o771));
    }

    if let Ok(mounts) = fs::read_to_string("/proc/mounts")
        && (mounts.contains("/dev/scene") || mounts.contains("/proc/game_opt"))
    {
        let targets = [
            "/proc/game_opt/cpu_max_freq",
            "/proc/game_opt/cpu_min_freq",
            "/dev/scene/proc/game_opt/cpu_max_freq",
            "/dev/scene/proc/game_opt/cpu_min_freq",
        ];
        for _ in 0..3 {
            for target in targets {
                let _ = Command::new("umount").arg(target).status();
            }
        }
        if let Ok(after) = fs::read_to_string("/proc/mounts")
            && !after.contains("/dev/scene")
        {
            let _ = fs::remove_dir_all("/dev/scene");
        }
    }
}

fn guard_scene_if_installed() {
    let scene_dir = Path::new("/data/data/com.omarea.vtools");
    if !scene_dir.is_dir() {
        return;
    }

    // 1. Patch powercfg.sh to avoid bind-mounting /proc/game_opt
    let powercfg = Path::new("/data/data/com.omarea.vtools/files/powercfg.sh");
    if let Ok(content) = fs::read_to_string(powercfg)
        && content.contains("hide_value /proc/game_opt/cpu_max_freq")
    {
        let patched = content
            .replace(
                "hide_value /proc/game_opt/cpu_max_freq '0:2147483647 1:2147483647 2:2147483647 3:2147483647 4:2147483647 5:2147483647 6:2147483647 7:2147483647'",
                "lock_value '0:2147483647 1:2147483647 2:2147483647 3:2147483647 4:2147483647 5:2147483647 6:2147483647 7:2147483647' /proc/game_opt/cpu_max_freq",
            )
            .replace(
                "hide_value /proc/game_opt/cpu_min_freq '0:0 1:0 2:0 3:0 4:0 5:0 6:0 7:0'",
                "lock_value '0:0 1:0 2:0 3:0 4:0 5:0 6:0 7:0' /proc/game_opt/cpu_min_freq",
            );
        if patched != content {
            let _ = fs::write(powercfg, patched);
        }
    }

    // 2. Isolate scene-daemon in its own Linux network namespace if listening in host netns
    let scene_bin = "/data/data/com.omarea.vtools/files/scene-daemon";
    if Path::new(scene_bin).is_file() {
        let isolate_cmd = format!(
            "if ss -lnt 2>/dev/null | grep -qE ':(8765|8788)\\b'; then \
               killall scene-daemon 2>/dev/null || true; \
               sleep 0.4; \
               nohup unshare -n /system/bin/sh -c 'ip link set lo up; exec {scene_bin}' >/dev/null 2>&1 < /dev/null & \
               sleep 0.6; \
             fi"
        );
        let _ = Command::new("/system/bin/sh")
            .args(["-c", &isolate_cmd])
            .status();
    }
}
