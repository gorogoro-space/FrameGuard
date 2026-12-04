# FrameGuard

額縁(輝く額縁を含む)と絵画をロックして、他のプレイヤーに壊されたり中身を取られたりしないようにする Paper 用プラグイン(Paper 1.21.11 以降・Java 21 必須)。
リポジトリ: https://github.com/gorogoro-space/FrameGuard (LGPL-3.0)

## 作業の進め方(必ず守ること)

- **設計が確定するまで実装しない。** 機能追加や仕様変更は、まず設計案(何を・なぜ・どう変えるか、影響範囲)を提示し、承認を得てからコードを書く。
- 判断が必要な点は、選択肢を示して質問する。勝手に決めない。
- やり取りは日本語で行う。新しく書くコードのコメントは日本語でよい。既存の英語のコメントは、頼まれない限り書き換えない。
- 変更は必要最小限にする。頼まれていないリファクタリングや機能追加はしない。
- 作業後は、変更・追加・削除したファイルの一覧と変更内容を報告する。
- 仕様を変えたら README.md と CLAUDE.md も合わせて更新する。
- `git push` の前には必ず確認を取る。コミットは意味のある単位で分ける。
- リポジトリへの初回の `git push` の前には、「GitHub で Watch 設定(Custom → Issues・Pull requests・Security alerts)と、Private vulnerability reporting・CodeQL・Secret scanning(Push protection を含む)・Dependabot alerts の有効化はしましたか?」と日本語で確認する。自動 Watch は廃止されており、設定しないと issue や PR の通知が届かない。
- コミットメッセージや PR に `Co-Authored-By: Claude` などの署名を付けない。`.claude/` は Git に入れない(`.git/info/exclude` で除外済み)。
- 実装中に設計の抜けや穴に気づいたら、黙って対処せず報告して相談する。
- プルリクエストをチェックするときは、次の観点で確認して報告する。
  - 変更概要(何を・なぜ変えているか)
  - 脆弱性(権限チェックの漏れ、入力値の検証、パスの扱いなど)
  - 安全面(データの破損・消失、再読み込み時の後始末、他プラグインの妨げなど)
  - 性能(TPS など)の低下(高頻度イベントでの重い処理、メインスレッドでの同期 I/O、定期タスクの追加など。「最重要の設計方針」に沿っているか)

## 環境

- Paper 1.21.11(`io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT`、`compileOnly`)/ `plugin.yml` の `api-version: '1.21.11'`(1.21.11 未満のサーバーでは読み込まれない)。勝手に変えない
- **Java 21 必須。** `build.gradle.kts` の toolchain で JDK 21 を使い、Java 21 の class ファイルを出力する。勝手に変えない
- ビルド: Gradle(Kotlin DSL、wrapper 9.7.1)。`gradlew.bat clean build`(Windows)。**JDK 21 で実行する**(JDK の場所は `CLAUDE.local.md`)。「ビルドして」と言われたら常にクリーンビルドする。成果物は `build/libs/FrameGuard-<version>.jar`
  - IntelliJ の「アーティファクトのビルド」はクラスファイルが入らないことがある。必ず Gradle でビルドする
- バージョンは `gradle.properties` の `version` だけで管理する。`plugin.yml` の `version: '${version}'` は `processResources` でビルド時に置き換わる
- パッケージ: `space.gorogoro.frameguard`(**すべて小文字**。大文字が混ざると plugin.yml の main と一致せず起動しない)
- DB は SQLite(`plugins/FrameGuard/database.db`)。JDBC ドライバ(`org.sqlite.JDBC`)は Paper に同梱のものを使う
- 動作確認はサーバーを再起動して行う。PlugManX での読み込みは権限やコマンドの登録が不完全になることがある。jar を差し替えるときは先に古い jar を消す(同じ名前のプラグインが 2 つあると、どちらが読まれるかわからない)
- サーバーと開発 PC の環境情報は `CLAUDE.local.md`(Git に入れない)を参照する

## 最重要の設計方針

### TPS に影響させない
- 高頻度イベント(PlayerInteractEvent、PlayerMoveEvent など)は、安い判定を先に行い、対象外なら即座に抜ける
- BlockPhysicsEvent、VehicleMoveEvent など発生頻度が極端に高いイベントは使わない
- メインスレッドでファイルや DB の同期 I/O をしない(起動時・リロード時に一度だけ行う小さなファイルの読み込みは除く)
  - ロックの判定は、メモリに持ったロックの一覧だけで行い、DB を読まない(1.4 で変更。ブロックの破壊やピストンが続くと、そのたびに SQLite を読んで TPS を下げていたため)
  - **書き込みは守れていない。** ロック・解除・purge・消えたときの後始末は、メインスレッドで SQLite に同期で書き込む(Maven のころからの実装。コマンドや額縁が消えたときだけなので頻度は低い)。直すときは設計案を出して相談する
- 定期タスクは最小限にし、追加するときは頻度と理由を設計案に書く

### データの保存
- プラグインフォルダ以外には何も書き込まない

### 他プラグインとの関係
- 既存の機能を妨げないこと。イベントをキャンセルする範囲は必要最小限にする

## 機能仕様

(現在の実装の動作。仕様を変えたらここを更新する)

- **対象**: 額縁(`ITEM_FRAME`)・輝く額縁(`GLOW_ITEM_FRAME`)・絵画(`PAINTING`)
- **ロックの記録**: `lockdata` テーブルに、ワールド・額縁のブロック座標(x, y, z)・向き(`block_face`)・取り付け先のブロックの座標と種類・ロックした人を記録する。**ロックは座標で管理する**(エンティティの UUID は記録しない)。同じ座標には 1 件だけ(`unique(world_id, x, y, z)`)
- **メモリ上のロック一覧**(`FrameGuardDatabase` の `lockCache` / `attachedCache`): 起動時(`initialize`)に `lockdata` を全件読み込み、`Loaded N locks.` をログに出す。保護の判定(`isLocked`・`isAttached`・`isLockedOwner`・取り付け先や向きの取得)と、持ち主の名前の表示(`informationLockData`)はこれだけを見る。持ち主の名前は `user.player_name`(最初に登録された名前)。文字列は `intern` して共有する。ロック・解除・消えたときの後始末では DB とメモリの両方を更新し、`/fgpurge` と `/fgreload` のあとは読み込み直す。読み込みに失敗したときは前の一覧を残し、SEVERE のログ(`Failed to load locks. ...`)を出す。本人の解除では、DB から 1 件以上消えたときだけメモリからも消す。DB を直接編集したときは `/fgreload` か再起動が必要
- **コマンド**(実行後に対象を殴って指定する。殴る操作はプレイヤーのメタデータで覚える)
  - `/fglock`(`frameguard.fglock` か OP) — ロックする。液体の中や、取り付け先が空気・液体のものはロックできない。すでにその座標にロックがあれば `message-already-locked`
  - `/fgunlock`(`frameguard.fgunlock` か OP) — ロックを外す。持ち主か OP だけ外せる
  - `/fginfo`(`frameguard.fginfo` か OP) — ロックした人を表示する
  - `/fgpurge <日数>`(OP) — 指定日数より古いロックを消す
  - `/fgreload`(OP) — config.yml とロックの一覧を読み直す
  - `/fgenable` / `/fgdisable`(OP) — `onEnable` / `onDisable` を呼ぶ
  - `/fgcontinue`(OP) — 確認待ちの kill を `Bukkit.dispatchCommand` で実行する。kill を打った本人(プレイヤーは UUID、それ以外は名前)だけ、30 秒以内。実行中は確認を出さない。保留はメモリだけ(定期タスクなし、期限は `/fgcontinue` のときに比べる)
- **kill の確認**(`PlayerCommandPreprocessEvent` / `ServerCommandEvent` / `RemoteServerCommandEvent`、`HIGHEST`・`ignoreCancelled`。1.4 で追加。RCON のイベントは別の HandlerList を持つので、`ServerCommandEvent` だけでは届かない): `kill` / `minecraft:kill` の引数を `Bukkit.selectEntities` で調べ、ロック済みの座標にある対象が 1 個以上なら止めて `message-kill-confirm`(`__COUNT__`)を出す。`execute` の中に `run kill` があれば、対象を調べず常に止めて `message-kill-confirm-execute` を出す。引数なし・セレクターが正しくない・`minecraft.command.kill`(`execute`)の権限がないときはそのまま実行させる。コマンドブロック(`BlockCommandSender`・`CommandMinecart`)は止めない。データパックの関数はイベントが来ないので止められない。続行して消えたロックは後始末で消える
- **保護**(`FrameGuardListener`。すべて `EventPriority.HIGHEST`)
  - 持ち主以外が殴る・右クリックする(中身を取る・入れる・回す)のを止める。矢などプレイヤー以外による攻撃も止める
  - ロック済みの額縁の破壊(`HangingBreakByEntityEvent`)は、持ち主でも止める。持ち主以外には `message-lock-by-player` を出す
  - それ以外の原因の破壊(`HangingBreakEvent`)では、取り付け先のブロックを記録した種類に戻し、向きが記録と同じなら破壊を止める
  - ロック済みの額縁の座標や取り付け先のブロックを壊す・燃やす・消す(`BlockFade`)のを止める。額縁の座標にブロックを置くのも止める
  - ピストン(伸び・縮みとも `getBlocks()` の各ブロック): ロック済みの額縁の座標・取り付け先(上下を含む 6 方向)・移動先(向きの前後)・東西南北の隣にロックがあれば止める。縮みでは、ヘッドの先のブロックの東西南北も見る(従来の判定)
  - ロック済みの座標に、持ち主以外が新しい額縁を置くのを止める
- **額縁が消えたときの後始末**(`EntityRemoveEvent`、`EventPriority.MONITOR`): `/kill` などで対象が消えたら、座標と向きが一致するロックを消し、INFO ログ(`Removed the lock because the wall hanging disappeared: ...`)を出す。チャンクの読み込み解除(`Cause.UNLOAD`)では消さない。同じ位置・同じ向きの対象がほかに残っているとき(重複したエンティティの削除など)も消さない(1.4 で追加。issue #10 の調査で、消えた額縁のロックが残り、同じ座標に置いた新しい額縁が元の持ち主のロックで守られることがわかったため)
  - 1.3 以前に残ったロックは消さない(必要なら `/fgunlock` を OP が実行する)
- `/fgpurge` の日付の比較は、`created_at` と同じくローカル時刻で行う
- 新しい人・新しいワールドの ID は、`INSERT` のあとに `SELECT` し直して取る(Paper 1.21.11 同梱の sqlite-jdbc では、`executeBatch` のあとの `getGeneratedKeys` が空になるため)
- 例外は `FrameGuardUtility.logStackTrace` でスタックトレースを警告ログに出す

## 過去にハマった点(他プロジェクトでの経験)

- `config.getString(path, "")` のように既定値を渡すと、jar 内 config.yml の既定値が参照されない。既定値なしで取得して null を判定すること
- plugin.yml で `default: true` にした権限でも、登録されないと Bukkit は「OP のみ」として扱う。全員向けの機能を権限で縛らない

## ファイル構成(src/main/java/space/gorogoro/frameguard/)

- `FrameGuard.java` — メインクラス。起動・停止とコマンドの振り分け
- `FrameGuardCommand.java` — 各コマンドの処理
- `FrameGuardListener.java` — 保護のためのイベント処理
- `FrameGuardDatabase.java` — SQLite の読み書き
- `FrameGuardUtility.java` — 対象の判定やメッセージ送信などの共通処理
- `src/main/resources/plugin.yml` — プラグイン定義
- `src/main/resources/config.yml` — メッセージなどの設定
- `build.gradle.kts` / `settings.gradle.kts` / `gradle.properties` — Gradle の設定(バージョンは `gradle.properties`)
