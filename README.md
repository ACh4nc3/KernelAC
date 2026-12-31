**简体中文** | [English](docs/README.md) | [繁體中文](docs/README_TW.md) | [日本語](docs/README_JP.md)

# KernelAC

<img src="assets/logo.svg" width="96" height="96" alt="KernelAC Logo" />

基于 [KernelSU](https://github.com/tiann/KernelSU) 的 Android GKI 内核级 Root 管理器（包名 `io.kac.core`）。

[![Release](https://img.shields.io/github/v/release/ACh4nc3/KernelAC?logo=github&label=Release)](https://github.com/ACh4nc3/KernelAC/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-@MidzysNest-26A5E4?logo=telegram&logoColor=white)](https://t.me/MidzysNest)
[![Downloads](https://img.shields.io/github/downloads/ACh4nc3/KernelAC/total?logo=github&label=Downloads&color=28a745)](https://github.com/ACh4nc3/KernelAC/releases)
[![License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![License: GPL v3](https://img.shields.io/badge/License-GPL--3.0-orange.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0)

本项目主要针对原版 KernelSU 在日常和游戏环境中的暴露与侧漏问题进行了修复和完善，同时在管理器中集成了针对性应用隐藏、双栏文件箱、原生终端、刷入风险扫描与视觉皮肤工坊等功能。

## 核心特性

- **内核层环境隐匿（LKM）**
  - 默认开启 5 路径 SELinux `setprocattr` 隐匿并追加 `dontaudit` 策略，收口 `/proc/self/attr/*` 与 AVC 审计日志泄露。
  - 新增 `kac_path_hide`：通过 LSM inode hook 对隔离应用隐藏常见 Soter 路径，不影响系统服务以及微信、支付宝等正常使用。
  - 针对性处理 `getpriority` / `ioprio_get` 跨 UID 探测：只对管理器、已授权 Root 的应用及隐藏列表中的 UID 返回 `-ESRCH`，不干扰系统 UID 和普通应用。
- **守护进程完善（`ksud`）**
  - `post-fs-data` 阶段在 `zygote` 启动前对齐调试/启动相关属性，并自动同步 `/data/adb/kac/hidden_uids.txt`。
  - `boot-completed` 阶段修正 `/data/local/tmp` 权限，清理残留挂载状态并隔离本地监听端口。
- **应用护盾与刷入安全**
  - 内置「应用护盾」页面，支持按需勾选游戏与日常应用的隐藏范围、在线校验 Keybox、越狱模式适配以及按需管理配套组件；在设置中可自由开关环境护盾。
  - 模块刷入前自动执行高危脚本与隐匿冲突扫描预警。
- **内置双栏文件箱与原生 PTY 终端**
  - 集成左右双栏 Root 文件管理器（FileBox），支持多选批量操作、文本编辑、压缩包浏览/解压/打包、APK 查看与直装、模块 ZIP 直刷、Keybox 导入、SQLite 查看、十六进制预览与哈希校验。
  - 内置基于原生 POSIX PTY 的交互式终端，支持 Root / 普通权限切换、ELF 二进制与脚本实时运行输出、交互输入及多会话管理。
- **视觉皮肤工坊与双引擎界面**
  - 全面适配 Miuix 与 Material 3 双界面及手机/平板横竖屏布局，内置无框冷启动动效。
  - 提供「樱花琉璃」「星穹终端」「音域幻境」等视觉皮肤，支持自定义壁纸、主页头图、字体、桌面图标伪装、更新加速源切换及配置备份还原。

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
