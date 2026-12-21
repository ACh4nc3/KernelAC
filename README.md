# KernelAC (KAC)

> **Kernel-based Root & Native Environment Shield for Android GKI Devices**
>
> 基于 [KernelSU](https://github.com/tiann/KernelSU) 深度演进的开源内核级 Root 与原生环境隔离管理器。

---

## 核心特性 / Highlights

- **原生内核环境隐匿（LKM 内置，零外部内核补丁）**
  - **5 路径 SELinux `setprocattr` 隐匿**：默认开箱即用，封堵 `/proc/self/attr/*` 与 `/sys/fs/selinux` 侧信道。
  - **SELinux AVC 日志静默**：内核策略自动追加 `dontaudit domain -> ksu / ksu_file`，彻底消除实时检测的 AVC 审计日志泄露。
  - **原生 Soter 路径隐匿（`kac_path_hide`）**：通过 LSM `inode_getattr` / `inode_permission` 按 inode 精准对隔离应用隐藏 Soter 路径，不影响系统与微信/支付宝支付。
  - **精准隐藏 UID 靶向优先级隔离**：仅对真正被隐藏的 Root/工具 UID 返回 `-ESRCH`，放行系统 UID 与正常可见应用，彻底告别通用 `fgetpriority` 行为特征。
- **开箱即用 `ksud` 原生守护引擎 (`kac_stealth`)**
  - `post-fs-data`（`zygote` 启动前）智能对齐 Verified Boot 与调试属性、自动同步精准隐藏 UID 列表 `/data/adb/kac/hidden_uids.txt`。
  - `boot-completed` 自动维护 `/data/local/tmp` `0771` 权限、清理挂载残留并支持 Scene `netns` 端口隔离。
- **一键无缝迁移（原版 KernelSU → KernelAC）**
  - 已有 KernelSU 用户无需连接电脑：直接安装 KernelAC APK → 在原管理器中授予 KernelAC 超级用户权限 → 打开 KernelAC 点击顶部 **「一键转换」** → 自动备份分区、修补对应 KMI 内核、SHA-256 逐字节回读校验、保留全部现有模块并重启切换完成。
- **专属「应用护盾（App Shield）」控制中心**
  - 勾选目标应用即自动生效 KernelAC 内核隔离与模块卸载；
  - 内置 **云端护盾套件自动初始化**（直连官方 GitHub/GitLab 发布源部署与调优 `Zygisk Next`、`AlwaysStrong`、`HMA-OSS`、`FuseHide`）与 **Keybox 一键导入**；
  - 支持手机竖屏、平板竖屏、平板横屏全尺寸齐平 Bento 旗舰视觉布局（Miuix & Material 双主题）。

---

## 支持内核 / Supported GKI KMIs

Universal builds bundle arm64 LKMs for all major Android GKI kernels:
`android12-5.10` · `android13-5.10` · `android13-5.15` · `android14-5.15` · `android14-6.1` · `android15-6.6` · `android16-6.12` · `android17-6.18`

---

## 快速上手 / Quick Start

### 方式一：已安装原版 KernelSU / 其他 Root（推荐，免电脑一键转换）
1. 从 [Releases](https://github.com/ACh4nc3/KernelAC/releases) 下载最新正式签名版 `KernelAC` APK 并安装。
2. 在你原有的 KernelSU 管理器中授予 **`KernelAC`** 超级用户权限。
3. 打开 **KernelAC**，点击首页顶部的 **「检测到 KernelSU，可一键无缝转换至 KernelAC」** → **「开始转换」**。
4. 等待自动备份、修补与 SHA-256 回读校验完成，点击 **「立即重启进入 KernelAC」** 即可（原有模块与配置 100% 保留）。

### 方式二：全新安装（修补 `init_boot` / `boot`）
1. 安装 `KernelAC` APK，进入 **「内核管理」** 选择官方原厂 `init_boot.img`（Android 13+）或 `boot.img` 执行修补。
2. 通过 `fastboot flash init_boot kernelsu_patched_*.img` 刷入并重启。
3. 打开 **KernelAC → 应用护盾**，按需勾选保护应用或使用一键云端初始化套件。

---

## 开源许可与致谢 / License & Credits

- KernelAC is licensed under **GPL-3.0** (`kernel/` under **GPL-2.0-only**), strictly honoring upstream open-source licensing.
- Built upon [tiann/KernelSU](https://github.com/tiann/KernelSU). Huge thanks to the KernelSU maintainers and the Android kernel security community.
