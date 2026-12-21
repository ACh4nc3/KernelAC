//! KernelAC (KAC) Zero-Module Native Stealth & Environment Hygiene Engine.
//!
//! Runs directly inside `ksud` during `post-fs-data` (before `zygote` starts) and
//! `boot-completed`, providing clean out-of-the-box environment protection even when
//! zero third-party root modules are installed.

use crate::defs;
use log::{info, warn};
use prop_rs_android::resetprop::ResetProp;
use prop_rs_android::sys_prop;
use std::collections::{BTreeSet, HashMap};
use std::fmt::Write as _;
use std::fs::{self, Permissions};
use std::os::unix::fs::PermissionsExt;
use std::path::Path;
use std::process::Command;
use std::thread;
use std::time::Duration;

/// Base properties that are always safe to align before `zygote` starts.
const BASE_HYGIENE_PROPS: &[(&str, &str)] = &[
    ("ro.boot.warranty_bit", "0"),
    ("ro.warranty_bit", "0"),
    ("sys.oem_unlock_allowed", "0"),
    ("ro.debuggable", "0"),
    ("ro.secure", "1"),
];

/// Bootloader / Verified Boot properties aligned only when a TEE attestation
/// keybox provider is active, preventing cross-check contradictions between
/// `getprop` and raw unlocked KeyMint certificates when no TEE provider is running.
const TEE_DEPENDENT_BOOT_PROPS: &[(&str, &str)] = &[
    ("ro.boot.verifiedbootstate", "green"),
    ("vendor.boot.verifiedbootstate", "green"),
    ("ro.boot.flash.locked", "1"),
    ("ro.boot.vbmeta.device_state", "locked"),
    ("ro.boot.veritymode", "enforcing"),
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
    sync_hidden_uids_file();
    apply_selinux_dontaudit();
}

const DEFAULT_HIDDEN_PACKAGES: &[&str] = &[
    "io.kac.core",
    "me.weishu.kernelsu",
    "com.tencent.soter.soterserver",
    "com.omarea.vtools",
    "org.frknkrc44.hma_oss",
    "com.tsng.hidemyapplist",
    "bin.mt.plus",
    "bin.mt.plus.canary",
    "bin.mt.termex",
    "io.github.xiaotong6666.fusehide",
    "com.houvven.impad",
    "com.zhenxi.hunter",
    "icu.nullptr.applistdetector",
    "icu.nullptr.nativetest",
    "io.github.vvb2060.keyattestation",
    "com.maple.detect",
];

fn sync_hidden_uids_file() {
    let Ok(pkg_list) = fs::read_to_string("/data/system/packages.list") else {
        return;
    };

    let mut pkg_to_uid: HashMap<&str, u32> = HashMap::new();
    for line in pkg_list.lines() {
        let mut parts = line.split_whitespace();
        if let (Some(pkg), Some(uid_str)) = (parts.next(), parts.next())
            && let Ok(uid) = uid_str.parse::<u32>()
            && uid >= 10000
        {
            pkg_to_uid.insert(pkg, uid);
        }
    }

    let mut target_pkgs: BTreeSet<String> = DEFAULT_HIDDEN_PACKAGES
        .iter()
        .copied()
        .map(str::to_owned)
        .collect();

    // Also include every package listed in HMA-OSS blacklist templates / extraAppList if installed
    if let Ok(entries) = fs::read_dir("/data/misc") {
        for entry in entries.flatten() {
            let name = entry.file_name();
            if name.to_string_lossy().starts_with("hide_my_applist_") {
                let cfg_path = entry.path().join("config.json");
                if let Ok(raw) = fs::read_to_string(cfg_path)
                    && let Ok(val) = serde_json::from_str::<serde_json::Value>(&raw)
                {
                    if let Some(templates) =
                        val.get("templates").and_then(serde_json::Value::as_object)
                    {
                        for tpl in templates.values() {
                            let is_wl = tpl
                                .get("isWhitelist")
                                .and_then(serde_json::Value::as_bool)
                                .unwrap_or(false);
                            if !is_wl
                                && let Some(list) =
                                    tpl.get("appList").and_then(serde_json::Value::as_array)
                            {
                                for item in list {
                                    if let Some(p) = item.as_str() {
                                        target_pkgs.insert(p.to_string());
                                    }
                                }
                            }
                        }
                    }
                    if let Some(scope) = val.get("scope").and_then(serde_json::Value::as_object) {
                        for sc in scope.values() {
                            if let Some(extra) =
                                sc.get("extraAppList").and_then(serde_json::Value::as_array)
                            {
                                for item in extra {
                                    if let Some(p) = item.as_str() {
                                        target_pkgs.insert(p.to_string());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    let mut uids: BTreeSet<u32> = BTreeSet::new();
    for pkg in &target_pkgs {
        if let Some(&uid) = pkg_to_uid.get(pkg.as_str()) {
            uids.insert(uid);
        }
    }

    if !uids.is_empty() {
        let mut content = String::new();
        for u in &uids {
            let _ = writeln!(content, "{u}");
        }
        let out_path = Path::new(defs::KAC_DIR).join("hidden_uids.txt");
        if let Err(e) = fs::write(&out_path, content) {
            warn!("KernelAC: failed to write hidden_uids.txt: {e}");
        } else {
            let _ = fs::set_permissions(&out_path, Permissions::from_mode(0o644));
            info!(
                "KernelAC: synced {} targeted hidden UID(s) to hidden_uids.txt",
                uids.len()
            );
        }
    }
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

fn has_active_tee_provider() -> bool {
    if Path::new("/data/adb/kac/keybox.xml").is_file() {
        return true;
    }
    Path::new("/data/adb/tricky_store/keybox.xml").is_file()
        && Path::new("/data/adb/modules/tricky_store").is_dir()
        && !Path::new("/data/adb/modules/tricky_store/disable").exists()
}

fn apply_prop_table(rp: &ResetProp, table: &[(&str, &str)]) -> usize {
    let mut updated = 0usize;
    for &(name, target) in table {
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
    updated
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

    let mut updated = apply_prop_table(&rp, BASE_HYGIENE_PROPS);
    if has_active_tee_provider() {
        updated += apply_prop_table(&rp, TEE_DEPENDENT_BOOT_PROPS);
    } else {
        info!("KernelAC: no active TEE provider detected, keeping raw Verified Boot props consistent");
    }

    info!("KernelAC: post-fs-data prop hygiene complete ({updated} updated)");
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
