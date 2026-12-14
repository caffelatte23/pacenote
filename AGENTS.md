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

git フックは hk（`hk.pkl`、`hk install` で有効化）。コミット時に整形と detekt、push 時に CI と同じ全チェックが走る。GitHub Actions は PR のときだけ動かす。

## 守ること

- `docs/` が仕様の正本。仕様と食い違う実装をしない
- 仕様を変える必要があるときは、実装する前に確認する。合意したら `docs/` も同じプルリクエストで更新する
- 色は `tokens.json` のトークン名で参照し、カラーコードを直書きしない
- core モジュールは Android の API に依存させない
