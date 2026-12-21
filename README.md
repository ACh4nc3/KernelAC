**简体中文** | [English](docs/README.md) | [繁體中文](docs/README_TW.md) | [日本語](docs/README_JP.md)

# KernelAC

<img src="assets/logo.svg" width="96" height="96" alt="KernelAC Logo" />

基于 [KernelSU](https://github.com/tiann/KernelSU) 的 Android GKI 内核级 Root 管理器（包名 `io.kac.core`）。

[![Release](https://img.shields.io/github/v/release/ACh4nc3/KernelAC?logo=github&label=Release)](https://github.com/ACh4nc3/KernelAC/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-@MidzysNest-26A5E4?logo=telegram&logoColor=white)](https://t.me/MidzysNest)
[![Downloads](https://img.shields.io/github/downloads/ACh4nc3/KernelAC/total?logo=github&label=Downloads&color=28a745)](https://github.com/ACh4nc3/KernelAC/releases)
[![License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![License: GPL v3](https://img.shields.io/badge/License-GPL--3.0-orange.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0)

本项目主要针对原版 KernelSU 在日常和游戏环境中的暴露与侧漏问题进行了修复和完善，并在管理器中加入了面向游戏及日常应用的针对性隐藏管理，减少额外折腾模块的成本。

## 主要改动

- **内核层环境侧漏修复（LKM）**
  - 默认开启 5 路径 SELinux `setprocattr` 隐匿并追加 `dontaudit` 策略，收口 `/proc/self/attr/*` 与 AVC 审计日志泄露。
  - 新增 `kac_path_hide`：通过 LSM inode hook 对隔离应用隐藏常见 Soter 路径，不影响系统服务以及微信、支付宝等正常使用。
  - 针对性处理 `getpriority` / `ioprio_get` 跨 UID 探测：只对管理器、已授权 Root 的应用及隐藏列表中的 UID 返回 `-ESRCH`，不干扰系统 UID 和普通应用。
- **守护进程完善（`ksud`）**
  - `post-fs-data` 阶段在 `zygote` 启动前对齐调试/启动相关属性，并自动同步 `/data/adb/kac/hidden_uids.txt`。
  - `boot-completed` 阶段修正 `/data/local/tmp` 权限，清理残留挂载状态。
- **面向游戏与日常场景的隐藏管理**
  - 管理器内置「应用护盾」页面，可针对游戏及日常软件单独勾选隐藏与隔离范围，同时支持按需配置配套组件与 Keybox。
  - 重写了管理器首页与分栏布局，适配手机竖屏和平板横竖屏（支持 Miuix / Material 双主题）。

## 支持的内核

正式版 APK 内置了以下 arm64 GKI 内核的 LKM：

- `android12-5.10`
- `android13-5.10` / `android13-5.15`
- `android14-5.15` / `android14-6.1`
- `android15-6.6`
- `android16-6.12`
- `android17-6.18`（kg5 / kg6）

## 安装方式

### 全新安装

1. 从 [Releases](https://github.com/ACh4nc3/KernelAC/releases) 下载最新 APK 并安装。
2. 在「内核管理」中选择对应系统的原厂 `init_boot.img`（Android 13 及以上）或 `boot.img` 进行修补。
3. 使用 `fastboot` 刷入修补后的镜像并重启。
4. 重启后打开「应用护盾」，勾选需要隐藏环境的游戏或日常应用即可。

### 从原版 KernelSU 切换

如果设备已经安装原版 KernelSU，也可以直接安装本管理器并在原管理器中授予 Root 权限，打开后按首页提示直接替换内核并重启（操作前会自动备份原分区并进行 SHA-256 回读校验，原有模块与配置不受影响）。

## 说明与开源协议

- 刷写 `boot` / `init_boot` 分区存在变砖风险，操作前建议自行保留一份对应系统版本的原厂镜像。
- 代码遵循上游协议：用户态与管理器采用 **GPL-3.0**，`kernel/` 采用 **GPL-2.0-only**。
- 感谢 [tiann/KernelSU](https://github.com/tiann/KernelSU) 及相关开源社区项目。
