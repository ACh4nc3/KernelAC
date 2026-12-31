[简体中文](README_CN.md) | **English** | [繁體中文](README_TW.md) | [日本語](README_JP.md)

# KernelAC

<img src="../assets/logo.svg" width="96" height="96" alt="KernelAC Logo" />

A kernel-based root manager for Android GKI devices forked from [KernelSU](https://github.com/tiann/KernelSU) (package: `io.kac.core`).

[![Release](https://img.shields.io/github/v/release/ACh4nc3/KernelAC?logo=github&label=Release)](https://github.com/ACh4nc3/KernelAC/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-@MidzysNest-26A5E4?logo=telegram&logoColor=white)](https://t.me/MidzysNest)
[![Downloads](https://img.shields.io/github/downloads/ACh4nc3/KernelAC/total?logo=github&label=Downloads&color=28a745)](https://github.com/ACh4nc3/KernelAC/releases)
[![License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![License: GPL v3](https://img.shields.io/badge/License-GPL--3.0-orange.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0)

KernelAC hardens environment exposure and side-channel leaks found in stock KernelSU during daily and gaming use, and integrates per-app hiding, a dual-pane root file manager, a native PTY terminal, module risk scanning, and a visual skin studio directly in the manager.

## Key Features

- **Kernel-Level Stealth (LKM)**
  - Enables 5-path SELinux `setprocattr` cloaking by default and appends `dontaudit` rules to reduce `/proc/self/attr/*` and AVC audit log exposure.
  - Adds `kac_path_hide`: uses LSM inode hooks to hide common Soter paths from isolated apps without affecting system services or payment apps.
  - Scopes cross-UID `getpriority` / `ioprio_get` isolation strictly to the manager, root-granted apps, and UIDs in `/data/adb/kac/hidden_uids.txt`, leaving system UIDs and regular apps untouched.
- **Daemon Improvements (`ksud`)**
  - Aligns debug/boot properties in `post-fs-data` before `zygote` starts and automatically syncs `/data/adb/kac/hidden_uids.txt`.
  - Fixes `/data/local/tmp` permissions, cleans up mount leftovers, and isolates local daemon ports in `boot-completed`.
- **App Shield & Flash Safety**
  - Built-in **App Shield** screen to toggle isolation per app for games and daily apps, verify Keyboxes online, adapt to late-load/jailbreak mode, and manage companion components.
  - Automatic pre-flash module risk and stealth-conflict scanner.
- **Dual-Pane FileBox & Native PTY Terminal**
  - Integrated dual-pane root file manager with multi-select batch operations, text editor, ZIP browsing/packing/extraction, APK inspector & direct install, module ZIP flashing, Keybox import, SQLite viewer, hex preview, and hash verification.
  - Native POSIX PTY interactive terminal supporting Root/Shell switching, live streaming execution for scripts and ELF binaries, interactive stdin, and multi-session tabs.
- **Visual Skin Studio & Dual UI Engines**
  - Full Miuix and Material 3 support across phones and portrait/landscape tablets, with a frameless cold-start animation.
  - Multiple visual skins (*Sakura Glass*, *Starrail HUD*, *Neon Miku*), custom wallpapers & home banners, custom fonts, launcher icon disguise, update mirror switching, and one-tap config backup/restore.

## Supported GKI Kernels

Release APKs bundle arm64 LKMs for:

- `android12-5.10`
- `android13-5.10` / `android13-5.15`
- `android14-5.15` / `android14-6.1`
- `android15-6.6`
- `android16-6.12`
- `android17-6.18` (kg5 / kg6)

## Installation

### Fresh Install

1. Download and install the latest APK from [Releases](https://github.com/ACh4nc3/KernelAC/releases).
2. Open Kernel Management and patch your stock `init_boot.img` (Android 13+) or `boot.img`.
3. Flash the patched image with `fastboot` and reboot.
4. Open **App Shield** and select the games or daily apps you want to isolate.

### Switching from Stock KernelSU

If your device already runs stock KernelSU, install KernelAC and grant it root access in your existing KernelSU manager. Open KernelAC and follow the prompt at the top of the home screen to replace the kernel directly (automatically backs up the current partition and verifies writes with byte-for-byte SHA-256 read-back while keeping all existing modules and configs).

## Notice & License

- Flashing `boot` / `init_boot` carries risk. Always keep a copy of your stock boot image before flashing.
- Licensed under **GPL-3.0** (userspace & manager) and **GPL-2.0-only** (`kernel/`).
- Credits to [tiann/KernelSU](https://github.com/tiann/KernelSU) and the Android kernel community.
