# KernelAC (KAC)

**KernelAC (KAC)** is a flagship hardened fork of [KernelSU](https://github.com/tiann/KernelSU) designed as a "KSU Pro Max" daily-driver root manager with built-in environment hygiene, real-time shield diagnostics, and expanded SELinux side-channel protection.

## Key Enhancements over Upstream KernelSU

1. **Full SELinux `setprocattr` Side-Channel Isolation (`kernel/feature/selinux_hide.c`)**
   - Extends `selinux_hide` from `current` alone to cover **all five** Linux SELinux procattr context-parsing paths (`current`, `sockcreate`, `fscreate`, `exec`, `keycreate`) using the stock `backup_sepolicy` for app UIDs (`>= 10000`).
   - Closes Socket SELinux context side-channel probes alongside upstream's `inode_setxattr` hook and single-pass timing-side-channel mitigation.
2. **Custom Manager Identity (`io.kac.core`)**
   - Branded as **KernelAC** (`KAC`) with dedicated package ID `io.kac.core` and dedicated APK v2 signing verification in `kernel/Kbuild`.
   - Sets `android:excludeFromRecents="true"` on `MainActivity` to prevent lingering Recent Tasks from triggering UID/package-visibility cross-checks when isolated by HMA-OSS.
3. **Built-in KAC Environment Guard (`Settings -> KAC Environment Guard`)**
   - Persists `/data/adb/service.d/kac_env_guard.sh` across reboots.
   - Restores stock `/data/local/tmp` (`0771`) permissions and cleans startup temp leftovers.
   - Replaces runtime bind-mounts on `/proc/game_opt/cpu_{max,min}_freq` with mount-free permission locking.
   - Applies Netfilter (`iptables` / `ip6tables`) UID-owner isolation for local Scene daemon ports (`8765` / `8788`), keeping Scene scheduling active with zero exposure to untrusted apps.

## License

Kernel components are licensed under **GPL-2.0**; userspace and manager components are licensed under **GPL-3.0**, preserving upstream [KernelSU](https://github.com/tiann/KernelSU) copyrights and `LICENSE`.
