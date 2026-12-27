# プライバシーポリシー — ShopFair

**発効日：** 2026年12月27日  
**開発者：** Northfield Software LTD (89 Queens Head Road, Birmingham, UK)  
**連絡先：** maanindersinghsidhu@gmail.com  
**オンラインURL：** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#shopfair

## 1. オフラインファースト設計
ShopFairは、すべての定額工賃ベンチマーク、重複分解検出、部品マークアップ分析、およびCSV/PDF出力を端末上でローカルに実行します。ShopFairを利用するためのアカウント登録は不要です。

## 2. オプション機能とデータ処理
- **カメラ＆共有ファイル（`CAMERA`権限 / 共有シート）：** スキャンするために整備士の見積もりを撮影または共有することを選択した場合にのみ使用されます。写真やPDFは、明示的なアクションを実行した時のみ処理されます。
- **AI見積もりスキャナー（Pro）：** オンラインかつお客様によって開始された場合、選択された見積もり画像、PDF、または貼り付けられたテキストは、構造化された修理明細を抽出する目的でのみFirebase AI Logic（Gemini 2.5 Flash）に送信されます。
- **オプショナルクラウド同期（Pro）：** 設定画面でGoogleアカウントに任意でサインインした場合、保存された修理見積もりと設定は、テナント分離されたユーザーレコード（Cloud Firestore：`fleet-03-maani` / `shopfair`）の下に保存されます。いつでもサインアウトして同期を停止できます。
- **Google Play課金：** サブスクリプションおよび買い切りはGoogle Playによって安全に処理されます。ShopFairは決済カード番号を収集・保存しません。

## 3. 広告・サードパーティ製トラッカーなし
ShopFairには、広告SDKや行動広告トラッキングは含まれておらず、個人データをデータブローカーに販売または共有することはありません。

## 4. データ削除と連絡先
アプリ内でローカル見積もりを直接削除するか、アプリのストレージをクリアできます。オプションのクラウド同期データの削除をリクエストするには、`maanindersinghsidhu@gmail.com`までメールでお問い合わせください。
