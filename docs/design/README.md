# デザイン

MVPの画面モックと配色トークン。画面とファイルの対応は `docs/basic-design.md` の3章。

## アプリアイコン

「あなたのペースで続けていこう」を、丘を散歩するかたつむりで表した。配色は `peach`。背景と殻の地に `accentSoft`、丘に `ringMonth`、体とつのに `ink`、殻の輪に `surface`、進みぐあいと中心の丸に `ringWeek` を使う。

## 画面モック（screens/*.dc.html）

- 1ファイル1画面、幅390×高さ844。レイアウト・余白・文言・色の参照元として読む（キャンバスのランタイムが要るので単体では表示できない）
- 見た目はHTMLとインラインCSS。表示する値は末尾の `<script type="text/x-dc">` 内の `renderVals()`
- `{{name}}` はテンプレート変数、`<sc-for>` は繰り返し、`<sc-if>` は条件分岐
- `data-props` で状態を切り替える
  - `SoftMain`: `scenario` = normal / logged（記録直後・取り消し）/ allDone / empty
  - `SoftSummary`: `period` = week / month
  - `SoftEdit`: `mode` = edit / new
  - `SoftArchive`: `scenario` = list / confirm（完全削除の確認）
  - `SoftOnboarding`: `step` = 1 / 2 / 3
  - `theme` は確認用。実装では設定に従う

## 配色トークン（tokens.json）

テーマは peach（既定）/ mint / lavender / night（よる）/ simple。きせかえの見本は上が昼、下が夜。

ダークモード連動がオンで端末がダークモードのときは、選んだテーマに対応する peachNight / mintNight / lavenderNight / simpleNight を使う。それ以外は昼の配色を使う。night は常に同じ配色。昼夜で `pairs` の色の順序を揃え、同じ `color_slot` の色合いを保つ。

| トークン | 用途 |
| --- | --- |
| `bg` `surface` `ink` `muted` `track` | 背景・面・文字・補助文字・バーの下地 |
| `accentSoft` `accentStrong` | 強調の淡色・濃色 |
| `ringWeek` `ringMonth` | 週／月の進捗リング |
| `lateBg/lateFg` `okBg/okFg` `doneBg/doneFg` | 「すこし遅れ」「いい調子」「できた」 |
| `pairs` | ルーティーンの色。[淡色, 濃色] × 7、添字が `color_slot` |

simple と simpleNight だけ `line` `shadow` などの追加トークンを持つ。

文字のコントラストを 4.5:1 以上に保つため、次の箇所はモックから配色を調整する。

- 管理一覧の頭文字は全テーマで `pairs` の淡色の上に `ink` で描く。
- simple の `track` 上と、並べ替え中の peach・lavender・simple の `accentSoft` 上では、補助文字に `ink` を使う。
- 「いま」の背景の小さな円は peach・lavender で `track` を使い、スクロールで重なる補助文字を読みやすくする。
