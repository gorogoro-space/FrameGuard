# FrameGuard
[![Paper 1.21.11](https://img.shields.io/badge/Paper-1.21.11-brightgreen.svg)](https://fill-ui.papermc.io/projects/paper/version/1.21.11)
[![GitHub release](https://img.shields.io/github/release/gorogoro-space/FrameGuard.svg)](https://github.com/gorogoro-space/FrameGuard/releases)
[![contributions welcome](https://img.shields.io/badge/contributions-welcome-brightgreen.svg?style=flat)](https://github.com/gorogoro-space/FrameGuard/issues)
[![License: LGPL v3](https://img.shields.io/badge/License-LGPL%20v3-blue.svg)](https://github.com/gorogoro-space/FrameGuard/blob/master/LICENSE)

Protect picture frames and paintings from other players with Minecraft game.

額縁(輝く額縁を含む)と絵画をロックして、他のプレイヤーに壊されたり、中身を取られたりしないようにするプラグインです。

# Requirements
- Paper 1.21.11 以降(1.21.11 未満のサーバーでは読み込まれません)
- Java 21

# Installation method
Please put jar in the plugins folder.

.jar ファイルを Paper の plugins フォルダに置き、サーバーを再起動してください。

# Usage
コマンドを実行してから、対象の額縁・絵画を殴ってください。
```
/fglock   lock
/fgunlock unlock(OP authority can be unlocked by anyone.)
/fginfo   information
```

- `/fglock` — ロックします
- `/fgunlock` — ロックを外します(ロックした本人か OP だけ)
- `/fginfo` — ロックした人を表示します

ロックした額縁・絵画が `/kill` などで消えると、そのロックも自動で消えます。

`/kill @e` などの対象にロックした額縁・絵画が含まれているときは、実行する前に確認が出ます(`/execute` の中の kill は常に確認が出ます)。30 秒以内に `/fgcontinue` を実行すると続行します。プレイヤー・コンソール・RCON から打ったときだけで、コマンドブロックやデータパックの kill は確認なしで実行されます。

OP 用のコマンド
- `/fgpurge <日数>` — 指定した日数より古いロックを消します
- `/fgreload` — config.yml とロックの一覧を読み直します
- `/fgenable` / `/fgdisable` — プラグインを有効 / 無効にします
- `/fgcontinue` — 確認待ちの kill を実行します(kill を打った本人だけ)

# Permission
```
frameguard.fglock
frameguard.fgunlock
frameguard.fginfo
```

OP はこれらの権限が無くても使えます。

# Config
`plugins/FrameGuard/config.yml`

A message is defined in the configuration file.
Please refer to the wiki for each language setting.

メッセージは config.yml で変更できます。ロックのデータは `plugins/FrameGuard/database.db`(SQLite)に保存されます。

# Disclaimer
Do not assume any responsibility by use. Please use it at your own risk.

## ビルド

JDK 21 が必要です。Gradle はラッパー(`gradlew`)が自動でダウンロードするので、別途インストールする必要はありません。

```
gradlew.bat clean build
```

(macOS / Linux では `./gradlew clean build`)

## IntelliJ IDEA でのビルド手順

本プロジェクトはビルドツールに Gradle を使用しています。
IntelliJ IDEA 上で正しくプラグイン（JARファイル）を生成するには、以下の手順を実行してください。
「ビルド → アーティファクトのビルド」はクラスファイルが入らないことがあるので使わないでください。

### 🛠️ ビルド手順

1. IntelliJ IDEA の画面右端にある **「Gradle」タブ** をクリックして開きます。
2. プロジェクト名（FrameGuard）を展開し、 **`Tasks`** ツリーを開きます。
3. リスト内にある **`clean`** をダブルクリックして実行します（古いビルドキャッシュを削除します）。
4. 続けてリスト内にある **`build`** をダブルクリックして実行します。

### 📦 生成されたファイルの場所
ビルドが成功すると、プロジェクトのルート直下に `build/libs` フォルダが作成（または更新）され、その中に中身の詰まった正しい JAR ファイルが生成されます。

* **生成先:** `build/libs/FrameGuard-<version>.jar`(バージョンは `gradle.properties` の `version`)

この JAR ファイルを Minecraft サーバーの `plugins` フォルダに配置してください。

## 開発(IntelliJ IDEA で Claude Code を使う)

このリポジトリには、AI コーディングツール [Claude Code](https://docs.claude.com/ja/docs/claude-code/overview) 向けの作業ルールを書いた `CLAUDE.md` があります。IntelliJ IDEA で使う手順は次のとおりです。

1. Claude の有料プラン(Pro / Max)か、Anthropic API のアカウントを用意します。
2. Windows では、先に [Git for Windows](https://git-scm.com/downloads/win) をインストールします。
3. Claude Code 本体をインストールします。Windows では PowerShell で次を実行します。
   ```
   irm https://claude.ai/install.ps1 | iex
   ```
4. IntelliJ IDEA の「設定 → プラグイン → Marketplace」で「Claude Code」を検索してインストールし、IDE を再起動します。検索結果には Anthropic 以外が作った似た名前のプラグインも表示されます。プラグイン名の下に書かれた提供元が「Anthropic」になっているものを選んでください。
5. プロジェクトを開いて、ターミナルで `claude` を実行します(`Ctrl+Esc` でも起動できます)。初回はブラウザでログインします。

起動すると `CLAUDE.md` が自動で読み込まれ、このプロジェクトの設計方針に沿って作業します。

## ライセンス

[LICENSE](LICENSE) を参照してください。

## kubotan へのメモ

リポジトリを新規作成したら、**必ず Watch を設定すること**(忘れない!)。
GitHub の自動 Watch 機能は 2025 年 5 月に廃止されたため、設定しないと他の人が立てた issue や PR の通知が届かない。

1. リポジトリのページ右上の **「Watch」** を押す
2. **「Custom」** を選び、**Issues**、**Pull requests**、**Security alerts** にチェックを入れる

あわせて、リポジトリの **Settings → Advanced Security** で次の項目を ON にすること。

- **Private vulnerability reporting**: 脆弱性を非公開で報告してもらえるようにする
- **CodeQL analysis**: 「Set up」から **Default** を選び、コードの脆弱性を自動で検査する
- **Secret Protection**(Secret scanning)と **Push protection**: トークンなどの秘密情報がコミットに含まれていないか検査し、含まれる push を止める
- **Dependabot alerts**: 依存ライブラリの既知の脆弱性を知らせる(自作のリポジトリと、独自の変更を入れたフォークだけ。変更のないフォークは OFF のまま)
