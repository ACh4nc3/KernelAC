[简体中文](README_CN.md) | [English](README.md) | [繁體中文](README_TW.md) | **日本語**

# KernelAC

<img src="../assets/logo.svg" width="96" height="96" alt="KernelAC Logo" />

[KernelSU](https://github.com/tiann/KernelSU) をベースにした Android GKI カーネルレベル Root マネージャー（パッケージ名: `io.kac.core`）。

[![Release](https://img.shields.io/github/v/release/ACh4nc3/KernelAC?logo=github&label=Release)](https://github.com/ACh4nc3/KernelAC/releases/latest)
[![Telegram](https://img.shields.io/badge/Telegram-@MidzysNest-26A5E4?logo=telegram&logoColor=white)](https://t.me/MidzysNest)
[![Downloads](https://img.shields.io/github/downloads/ACh4nc3/KernelAC/total?logo=github&label=Downloads&color=28a745)](https://github.com/ACh4nc3/KernelAC/releases)
[![License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-orange.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![License: GPL v3](https://img.shields.io/badge/License-GPL--3.0-orange.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0)

本プロジェクトは、標準の KernelSU における日常利用・ゲーム環境での環境露出やサイドチャネル漏洩をカーネルおよびデーモンレベルで強化し、アプリ単位の隠蔽管理、2 ペインファイルマネージャー、ネイティブ PTY ターミナル、モジュールリスクスキャン、ビジュアルスキンスタジオをマネージャーへ統合したフォークです。

## 主な機能

- **カーネル層の隠蔽対策（LKM）**
  - 5 経路の SELinux `setprocattr` 隠蔽をデフォルト有効化し、`dontaudit` ルールを追加して `/proc/self/attr/*` および AVC 監査ログの露出を抑制。
  - `kac_path_hide` を追加：LSM inode フックにより隔離対象アプリから一般的な Soter 関連パスを隠蔽（システムサービスや決済アプリには影響しません）。
  - `getpriority` / `ioprio_get` の UID 横断探索を、マネージャー・Root 許可アプリ・`/data/adb/kac/hidden_uids.txt` に記載された UID のみに限定して `-ESRCH` を返却。
- **デーモンの改善（`ksud`）**
  - `post-fs-data` 段階（`zygote` 起動前）でデバッグ／ブート関連プロパティを整合させ、`/data/adb/kac/hidden_uids.txt` を自動同期。
  - `boot-completed` 段階で `/data/local/tmp` の権限修正、残留マウントの整理、ローカルポート隔離を実施。
- **App Shield と安全なフラッシュ**
  - マネージャー内に「App Shield（应用护盾）」画面を実装し、ゲームや日常アプリごとに隔離対象を個別に選択可能。Keybox のオンライン検証、ジェイルブレイクモード対応、関連コンポーネント管理にも対応。
  - モジュール導入前に危険なスクリプトや隠蔽競合を自動スキャンして警告。
- **2 ペイン FileBox とネイティブ PTY ターミナル**
  - 左右 2 ペインの Root ファイルマネージャー（FileBox）を内蔵。複数選択の一括操作、テキスト編集、ZIP 閲覧・展開・圧縮、APK 解析・直接インストール、モジュール直接フラッシュ、Keybox インポート、SQLite ビューア、16 進数プレビュー、ハッシュ検証に対応。
  - ネイティブ POSIX PTY ベースの対話型ターミナルを内蔵し、Root／一般権限切替、スクリプト・ELF バイナリのリアルタイム実行出力、対話入力、マルチセッション管理に対応。
- **ビジュアルスキンスタジオとデュアル UI エンジン**
  - Miuix と Material 3 の両 UI エンジンおよびスマートフォン／タブレット縦横表示に完全対応し、フレームレス起動アニメーションを内蔵。
  - 複数のビジュアルスキン、カスタム壁紙・ホームバナー・フォント、アプリアイコン偽装、アップデートミラー切替、設定の一括バックアップ／復元に対応。

## 対応 GKI カーネル

リリース APK には以下の arm64 GKI カーネル用 LKM を同梱しています：

- `android12-5.10`
- `android13-5.10` / `android13-5.15`
- `android14-5.15` / `android14-6.1`
- `android15-6.6`
- `android16-6.12`
- `android17-6.18`（kg5 / kg6）

## インストール方法

### 新規インストール

1. [Releases](https://github.com/ACh4nc3/KernelAC/releases) から最新の APK をダウンロードしてインストールします。
2. マネージャー内のカーネル管理から、端末の純正 `init_boot.img`（Android 13 以降）または `boot.img` にパッチを当てます。
3. パッチ済みイメージを `fastboot` で焼き、再起動します。
4. 再起動後、App Shield から隠蔽したいゲームやアプリを選択してください。

### 標準 KernelSU からの移行

すでに標準の KernelSU を導入している場合は、KernelAC をインストールして既存マネージャーで Root 権限を付与するだけで、ホーム画面上部の案内から直接カーネルを置き換えて再起動できます（書き込み前にパーティションを自動バックアップし、SHA-256 による読み戻し検証を実施。既存のモジュールや設定は維持されます）。

## 注意事項とライセンス

- `boot` / `init_boot` の書き換えにはリスクが伴います。作業前に必ず純正イメージのバックアップを保管してください。
- ユーザー空間およびマネージャーは **GPL-3.0**、`kernel/` は **GPL-2.0-only** に従います。
- [tiann/KernelSU](https://github.com/tiann/KernelSU) および関連コミュニティに感謝します。
