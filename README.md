# KernelAC

基于 [KernelSU](https://github.com/tiann/KernelSU) 修改的 Android GKI 内核级 Root 管理器（包名 `io.kac.core`）。

做这个分支的原因很简单：原版 KernelSU 装完之后，想把日常环境弄干净通常得自己满世界找模块、配属性、折腾隐藏列表。KernelAC 把常见环境隔离直接做到内核 LKM 和 `ksud` 里，并重写了管理器界面，尽量做到装上就能用。

## 和原版 KernelSU 的区别

- **内核层（LKM）**
  - 内置 5 路径 SELinux `setprocattr` 隐匿（默认开启）与 `dontaudit` 策略，减少对 `/proc/self/attr/*` 和 AVC 日志的暴露。
  - 内置 `kac_path_hide`：通过 LSM inode hook 对隔离应用隐藏常见 Soter 路径，不影响系统服务以及微信、支付宝等正常使用。
  - 针对性处理 `getpriority` / `ioprio_get` 跨 UID 探测：只对管理器、已授权 Root 的应用及隐藏列表中的 UID 返回 `-ESRCH`，不拦截系统 UID 和普通应用。
- **用户态守护进程（`ksud`）**
  - `post-fs-data` 阶段在 `zygote` 启动前对齐调试/启动相关属性，并同步 `/data/adb/kac/hidden_uids.txt`。
  - `boot-completed` 阶段修正 `/data/local/tmp` 权限、清理临时挂载残留。
- **管理器**
  - 支持从原版 KernelSU（或其他 Root）**免电脑一键转换**，转换前会完整备份当前分区并在写入后做 SHA-256 回读校验，原有模块和配置都会保留。
  - 新增「应用护盾」页面，可以按应用勾选需要隔离的目标，也支持在线拉取常用配套模块和导入 Keybox。
  - 重写了首页与分栏布局，适配手机竖屏和平板横竖屏（支持 Miuix / Material 主题）。

## 支持的内核

正式版 APK 默认打包了以下 arm64 GKI 内核的 LKM：

- `android12-5.10`
- `android13-5.10` / `android13-5.15`
- `android14-5.15` / `android14-6.1`
- `android15-6.6`
- `android16-6.12`
- `android17-6.18`（kg5 / kg6）

## 安装与迁移

### 已经在用原版 KernelSU

不需要连电脑，直接在手机上就能切过来：

1. 去 [Releases](https://github.com/ACh4nc3/KernelAC/releases) 下载最新 APK 并安装。
2. 在原来的 KernelSU 管理器里给 `KernelAC` 授予 Root 权限。
3. 打开 `KernelAC`，点首页顶部的转换提示，确认目标分区和 KMI 后开始转换。
4. 等备份、修补和校验全部走完，重启即可。原来的模块和设置不会丢。

### 全新安装

1. 安装 `KernelAC` APK，在「内核管理」里选择原厂 `init_boot.img`（Android 13 及以上）或 `boot.img` 修补。
2. 用 `fastboot` 刷入修补后的镜像并重启。
3. 重启后进「应用护盾」按自己需要勾选应用即可。

## 说明与开源协议

- 刷写 `boot` / `init_boot` 分区始终存在变砖风险，操作前建议自行保留一份对应系统版本的原厂镜像。
- 代码遵循上游协议：用户态与管理器采用 **GPL-3.0**，`kernel/` 采用 **GPL-2.0-only**。
- 感谢 [tiann/KernelSU](https://github.com/tiann/KernelSU) 及相关开源社区项目。
