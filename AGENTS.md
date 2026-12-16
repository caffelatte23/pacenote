# Pacenote

週・月単位の回数目標を扱うルーティーン管理アプリ。Android専用（最低 Android 15）、Kotlin + Jetpack Compose。Android Studio は使わず、Gradle Wrapper とコマンドラインで開発する。

## 資料

- `docs/basic-design.md` — 仕様（機能・画面・データ・ペース計算・通知・アーキテクチャ・非機能要件）
- `docs/design/` — 画面モックと配色トークン。読み方は `docs/design/README.md`
- 作業の単位と順番は GitHub の issue（マイルストーン v1.0.0 = MVP）

## コマンド

ツールと環境変数は `mise.toml` で揃える（`mise install`）。

- `mise run check` — ktlint（Spotless 経由、Compose ルール込み）・detekt・Android Lint・単体テスト。警告もエラー扱い。CI も同じ `check` を回す
- `mise run format` — ktlint で整形
- `mise run install` — 実機にデバッグビルドを入れて起動
- `mise run release` — 署名したリリース版を実機に上書き導入して起動。署名鍵は `~/.pacenote/release.jks`、署名設定は同じ場所の `signing.properties`。鍵を失うと上書き更新できない

git フックは hk（`hk.pkl`、`hk install` で有効化）。コミット時に整形と detekt、push 時に CI と同じ全チェックが走る。GitHub Actions は PR のときだけ動かす。

## テスト

全モジュールで JUnit 4 を使う。①〜③は `mise run check`（CI 共通）で実行する。

| 層 | 置き場所 | 個別に実行 |
| --- | --- | --- |
| ① 純粋なロジック（JVM） | `core/src/test` | `gradlew :core:test` |
| ② Android を模す単体テスト（Robolectric） | `data/src/test` | `gradlew :data:testDebugUnitTest` |
| ③ 画面（Robolectric 上の Compose UI Test） | `app/src/test` | `gradlew :app:testDebugUnitTest` |
| ④ 主要な操作の流れだけを通す E2E（Compose UI Test ＋ UI Automator） | `app/src/androidTest` | 実機を接続して `mise run e2e`（CI 対象外） |

`gradlew :koverHtmlReport` で①〜③の行カバレッジをまとめ、`build/reports/kover/html/index.html` で確認する。`check` では core 単体の行カバレッジが 98% 未満なら失敗する。

## 守ること

- `docs/` が仕様の正本。仕様と食い違う実装をしない
- 仕様を変える必要があるときは、実装する前に確認する。合意したら `docs/` も同じプルリクエストで更新する
- 色は `tokens.json` のトークン名で参照し、カラーコードを直書きしない
- core モジュールは Android の API に依存させない
- issue のラベル `strict` は、pstack の poteto-mode スキルで厳格に進める（Claude Code・Codex 共通）。`needs-human-review` は人間がレビューするまでマージしない
