[简体中文](README_CN.md) | [English](README.md) | **繁體中文** | [日本語](README_JP.md)

# KernelAC

<img src="../assets/logo.svg" width="96" height="96" alt="KernelAC Logo" />

基於 [KernelSU](https://github.com/tiann/KernelSU) 修改的 Android GKI 核心級 Root 管理器（套件名稱 `io.kac.core`）。

[![Release](https://img.shields.io/github/v/release/ACh4nc3/KernelAC?logo=github&label=Release)](https://github.com/ACh4nc3/KernelAC/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-@MidzysNest-26A5E4?logo=telegram&logoColor=white)](https://t.me/MidzysNest)
[![Downloads](https://img.shields.io/github/downloads/ACh4nc3/KernelAC/total?logo=github&label=Downloads&color=28a745)](https://github.com/ACh4nc3/KernelAC/releases)
[![License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![License: GPL v3](https://img.shields.io/badge/License-GPL--3.0-orange.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0)

本專案針對原版 KernelSU 在日常與遊戲環境中的暴露與側漏問題進行強化，同時在管理器中整合應用隱藏、雙欄檔案箱、原生終端、模組刷入風險掃描與視覺皮膚工坊等功能。

## 核心特性

- **核心層環境隱匿（LKM）**
  - 預設開啟 5 路徑 SELinux `setprocattr` 隱匿並追加 `dontaudit` 策略，收斂 `/proc/self/attr/*` 與 AVC 稽核日誌外洩。
  - 新增 `kac_path_hide`：透過 LSM inode hook 對隔離應用隱藏常見 Soter 路徑，不影響系統服務及日常支付應用。
  - 針對性處理 `getpriority` / `ioprio_get` 跨 UID 探測：僅對管理器、已授權 Root 的應用及隱藏清單中的 UID 回傳 `-ESRCH`，不干擾系統 UID 與一般應用。
- **守護行程完善（`ksud`）**
  - `post-fs-data` 階段於 `zygote` 啟動前對齊除錯／啟動相關屬性，並自動同步 `/data/adb/kac/hidden_uids.txt`。
  - `boot-completed` 階段修正 `/data/local/tmp` 權限、清理殘留掛載並隔離本機監聽連接埠。
- **應用護盾與刷入安全**
  - 內建「應用護盾」頁面，可針對遊戲與日常軟體個別勾選隱藏與隔離範圍，支援 Keybox 線上校驗、越獄模式適配與配套元件管理。
  - 模組刷入前自動執行高危腳本與隱匿衝突掃描預警。
- **內建雙欄檔案箱與原生 PTY 終端**
  - 整合左右雙欄 Root 檔案管理器（FileBox），支援多選批次操作、文字編輯、壓縮檔瀏覽／解壓／打包、APK 資訊與直裝、模組 ZIP 直刷、Keybox 匯入、SQLite 瀏覽、十六進位預覽與雜湊校驗。
  - 內建原生 POSIX PTY 互動終端，支援 Root／一般權限切換、腳本與 ELF 執行檔即時輸出、互動輸入及多工作階段管理。
- **視覺皮膚工坊與雙引擎介面**
  - 完整適配 Miuix 與 Material 3 雙介面及手機／平板橫直向排版，內建無框冷啟動動效。
  - 提供「櫻花琉璃」「星穹終端」「音域幻境」等視覺皮膚，支援自訂桌布、首頁頭圖、字體、桌面圖示偽裝、更新加速來源切換及設定備份還原。

## 支援的核心

正式版 APK 內建以下 arm64 GKI 核心的 LKM：

- `android12-5.10`
- `android13-5.10` / `android13-5.15`
- `android14-5.15` / `android14-6.1`
- `android15-6.6`
- `android16-6.12`
- `android17-6.18`（kg5 / kg6）

## 安裝方式

### 全新安裝

1. 從 [Releases](https://github.com/ACh4nc3/KernelAC/releases) 下載最新 APK 並安裝。
2. 於「核心管理」中選擇對應系統的原廠 `init_boot.img`（Android 13 及以上）或 `boot.img` 進行修補。
3. 使用 `fastboot` 刷入修補後的映像檔並重新啟動。
4. 重啟後開啟「應用護盾」，勾選需要隱藏環境的遊戲或日常應用即可。

### 從原版 KernelSU 切換

若裝置已安裝原版 KernelSU，可直接安裝本管理器並於原管理器授予 Root 權限，開啟後依首頁提示直接替換核心並重啟（操作前會自動備份原分區並執行 SHA-256 回讀校驗，原有模組與設定不受影響）。

## 說明與開源授權

- 刷寫 `boot` / `init_boot` 分區存在變磚風險，操作前建議自行保留對應系統版本的原廠映像檔。
- 程式碼遵循上游授權：使用者空間與管理器採用 **GPL-3.0**，`kernel/` 採用 **GPL-2.0-only**。
- 感謝 [tiann/KernelSU](https://github.com/tiann/KernelSU) 及相關開源社群專案。
