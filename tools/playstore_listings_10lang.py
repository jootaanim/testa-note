#!/usr/bin/env python3
"""테스타 투자노트 Play Store 등록정보 10개 언어 생성기.

출력: downloads/testa-note-store-v1.0.2/playstore_listings_10lang.json / .md
"""
import json
import os

OUT_DIR = "/workspace/downloads/testa-note-store-v1.0.2"
APP = "테스타 투자노트"
PACKAGE = "com.jootaanim.testanote"
VERSION_NAME = "1.0.2"
VERSION_CODE = 3
PRIVACY_URL = "https://jootaanim.github.io/testa-note/privacy-policy.html"
CONTACT_URL = "https://jootaanim.github.io/testa-note/contact.html"
CONTACT_EMAIL = "psdus0331@gmail.com"

LOCALE_TAGS = {
    "ko": "ko-KR", "en": "en-US", "ja": "ja-JP", "zh-TW": "zh-TW",
    "es": "es-ES", "pt-BR": "pt-BR", "de": "de-DE", "fr": "fr-FR",
    "id": "id", "vi": "vi-VN",
}

L = {}

L["ko"] = {
    "title": "테스타 투자노트",
    "short_description": "일본 슈퍼개미 테스타의 매매법 5·25·75일 이평선, 나라별 종목·백테스트·손익비 계산기.",
    "full_description": """일본 슈퍼개미 테스타의 매매법을 정리한 학습·기록 앱, 테스타 투자노트입니다.

⚠️ 투자 주의 · 참고용으로만 활용해 주세요. 투자 판단과 책임은 본인에게 있습니다.
※ 본 앱은 테스타 본인 및 공식 제휴 앱이 아닌, 공개된 매매 원칙을 정리한 비공식 학습·기록 도구입니다.

■ 종목 탭 — 나라별 시장 선택
• 한국 · 일본 · 미국 · 대만 · 브라질 · 독일 · 프랑스 · 스페인 · 인도네시아 · 베트남 10개 시장을 칩으로 언제든 전환
• 처음 실행하면 기기 언어에 맞는 시장이 자동 선택됩니다 (한국어→한국, 日本語→일본, English→미국 등)
• 5·25·75일 정배열·거래량·눌림·양봉 회복 조건으로 실제 일봉 시세를 걸러낸 종목 카드 (전체/완벽 일치/근접 필터)
• 거래량 배수 · 손절가(손절폭) · 3:1 목표가 · 주의 포인트 표시
• 종목 카드를 누르면 그 나라에 맞는 증권 사이트가 바로 열립니다: 한국 네이버 증권, 일본 Yahoo!ファイナンス, 미국·스페인·브라질·독일·프랑스·인도네시아 Yahoo Finance, 대만 Yahoo!奇摩股市, 베트남 TradingView
• ‘계산기에 넣기’를 누르면 진입가·손절가가 계산기 탭에 자동 입력됩니다
• 다른 종목 티커를 직접 입력해 해당 국가 증권 페이지를 열 수 있는 검색창 제공
• 종목 가격은 모두 실제 조회값이며 지어낸 수치는 없습니다 (한국: 2026-12-24 종가 검증 완료, 해외: 대표 후보 목록을 실제 일봉으로 검증)
    • 기준일 카드 오른쪽과 백테스트 상단의 ‘갱신’ 버튼을 누르면 공개 시세(Yahoo Finance)에서 최신 가격·등락률·거래량을 불러와 화면과 백테스트에 반영하고 조회 시각을 표시합니다. 네트워크 오류 시에는 기존 데이터를 그대로 두고 안내합니다

■ 백테스트 탭
• 추천 회차별(1회차: 2026-12-24 종가) 일별 수익률 추적 — 2026-12-28 장중(13:19 기준) 가격 포함, 장중/종가/수동 태그 표시
• 투자 원금 입력(시장별 기본값), 동일비중 포트폴리오 수익률·평가손익·평가금액·MFE/MAE
• 상태 배지: 보유 중 / 손절 도달 / +1R 도달 / +3R 목표 도달
• 네이티브 그래프로 포트폴리오·종목별 일별 수익률 비교, 차트를 눌러 날짜 선택
• 일별 가격을 직접 추가·수정·삭제(기기 내부 저장), 같은 날짜를 다시 넣으면 수정됩니다
• 추천일 이후 데이터가 아직 없는 시장은 수익률을 지어내지 않고 ‘아직 없음’으로 표시합니다

■ 원칙 탭
• 매수 전 인터랙티브 7항목 체크리스트(진행률 바·초기화, 기기 내부 저장)
• A. 5·25·75일 정형화 룰: 정배열·거래량·눌림·양봉 회복 진입, 진입 금지 함정 2가지, 손절·3:1 익절·저항대 절반 익절, 매수 전 3가지 체크와 포지션 사이징
• B. 일본 원문 인터뷰 실전 원칙 7가지: 기댓값·재현성, 이유 소멸 시 즉시 매도, 위화감 체크, 거래량 신뢰도·재료 지속성, 리스크 한도, 심리 리셋, 스윙/중장기 구분
• 사실 보완 안내와 원문 출처 링크

■ 계산기 탭
• 총 계좌 금액 · 1회 허용 손실 % · 진입가 · 손절가 · 저항대(선택) 입력
• 최대 허용 손실액, 손절폭 %, 권장 수량, 투입 금액(계좌 대비 %), +1R 본전선, +3R 목표가, 예상 수익금
• 저항대가 3:1 목표보다 낮으면 절반 익절 안내, 목표 이상이면 통과 안내

■ 개인정보와 광고
• 입력한 시장 선택·체크리스트·투자 원금·수동 일별 가격은 기기 내부에만 저장되며 서버로 전송하지 않습니다
• 회원가입·로그인·계정이 없습니다
• 하단 전용 슬롯에 Google AdMob 배너 광고가 표시됩니다(로드되지 않으면 자리 없음)
• 설정(⚙) → ‘광고 제거’ 인앱 결제(1회성 · ₩2,900)로 광고를 영구히 없앨 수 있습니다. 결제는 Google Play에서 처리되며, 재설치 후에는 ‘구매 복원’으로 되살립니다
• 문의하기: 앱 상단 ⓘ 버튼 → 운영자 psdus · psdus0331@gmail.com · 문의 페이지 / 개인정보처리방침

10개 언어를 지원합니다: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 업데이트 — 인앱 결제 ‘광고 제거’(₩2,900, 1회성 영구) 추가: 설정(⚙)에서 구매·구매 복원, 구매 즉시 배너가 사라지고 ‘광고 제거 완료 ✓’ 표시. Google Play에서 실시간 가격을 불러옵니다.",
}

L["en"] = {
    "title": "Testa Trading Note",
    "short_description": "Testa 5·25·75 rules, country picks, backtest & 3:1 calculator. Reference only.",
    "full_description": """Testa Trading Note is a study and journal app that organizes Japanese super-investor Testa's publicly known trading rules.

⚠️ Disclaimer · For reference only. All investment decisions and risks are your own.
This app is an unofficial study & journal tool that summarizes publicly available trading principles. It is not affiliated with Testa himself or any official app.

■ Stocks tab — choose a market by country
• Switch anytime between 10 markets: Korea, Japan, US, Taiwan, Brazil, Germany, France, Spain, Indonesia, Vietnam
• On first launch the market is chosen automatically from your device language (Korean→Korea, Japanese→Japan, English→US, etc.)
• Stock cards screened from real daily prices using the 5·25·75 alignment, volume, pullback and bullish recovery conditions (All / Perfect match / Near filters)
• Volume ratio, stop price (stop width), 3:1 target and watch-out notes
• Tap a stock card to open the quote page that fits that country: Naver Finance (Korea), Yahoo! Finance Japan, Yahoo Finance (US, Spain, Brazil, Germany, France, Indonesia), Yahoo! Taiwan Finance, TradingView (Vietnam)
• "Use in calculator" fills the entry and stop prices into the calculator tab
• A ticker search box opens any other stock on that country's quote site
• All prices are real retrieved values — nothing is fabricated (Korea: verified 2026-12-24 close; other markets: representative candidate lists screened from real daily data)
    • Tap "Refresh" on the basis card and at the top of Backtest to load the latest price, change and volume from public quotes (Yahoo Finance) into the screen and backtest, with the fetch time shown. On network errors the existing data is kept

■ Backtest tab
• Daily return tracking per recommendation round (Round 1: 2026-12-24 close), including the 2026-12-28 intraday price (as of 13:19) with Intraday/Close/Manual tags
• Investment amount, equal-weight portfolio return, P&L, value, MFE/MAE
• Status badges: Holding / Stop hit / +1R reached / +3R target reached
• Native chart comparing the portfolio and each stock, tap to select a day
• Add, edit or delete daily prices manually (stored on device); re-entering a date edits it
• Markets with no post-recommendation days yet show "no data" instead of made-up returns

■ Principles tab
• Pre-purchase interactive 7-item checklist (progress bar, reset, stored on device)
• A. The 5·25·75 rule: alignment, volume, pullback, bullish recovery entry, two entry traps, stop / 3:1 target / partial exit at resistance, three checks and position sizing
• B. Seven real-world principles from Japanese interviews: expectancy & repeatability, sell when the reason disappears, discomfort check, volume credibility & catalyst durability, risk limit & shock preparation, mental reset, swing vs medium/long-term
• Fact-check note and original source links

■ Calculator tab
• Inputs: total account, max loss % per trade, entry, stop, resistance (optional)
• Outputs: max allowed loss, stop width %, recommended quantity, investment amount and % of account, +1R break-even line, +3R target, expected profit
• Warns to take half off when resistance sits below the 3:1 target

■ Privacy & ads
• Your market choice, checklist, principal and manual daily prices are stored only on your device; nothing is sent to a server
• No sign-up, login or account
• A Google AdMob banner appears only in a dedicated bottom slot (collapses when not loaded)
• Settings (⚙) → "Remove ads" one-time in-app purchase (₩2,900, shown in your local currency on Google Play) removes ads permanently. Payment is handled by Google Play; after reinstalling, use "Restore purchase"
• Contact: ⓘ button at the top of the app → operator psdus · psdus0331@gmail.com · contact page / privacy policy

Available in 10 languages: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 update — Added the \"Remove ads\" in-app purchase (₩2,900, one-time permanent): buy or restore from Settings (⚙); ads disappear immediately and an \"Ads removed ✓\" badge appears. Price is loaded live from Google Play.",
}

L["ja"] = {
    "title": "テスタ投資ノート",
    "short_description": "テスタの5・25・75日売買法、国別銘柄・バックテスト・3:1計算。参考用の学習ツール。",
    "full_description": """日本のスーパー個人投資家テスタ氏の公開された売買原則をまとめた学習・記録アプリ「テスタ投資ノート」です。

⚠️ 投資注意・参考用としてご利用ください。投資判断と責任はご自身のものです。
※本アプリはテスタ氏本人・公式提携アプリではありません。公開された売買原則をまとめた非公式の学習・記録ツールです。

■ 銘柄タブ — 国別マーケット選択
• 韓国・日本・米国・台湾・ブラジル・ドイツ・フランス・スペイン・インドネシア・ベトナムの10市場をいつでも切替
• 初回起動時は端末の言語に合った市場を自動選択（日本語→日本、한국어→韓国、English→米国 など）
• 5・25・75日のパーフェクトオーダー・出来高・押し目・陽線回復の条件で実際の日足から抽出した銘柄カード（すべて／完全一致／近似）
• 出来高倍率・損切り価格（損切り幅）・3:1目標値・注意点を表示
• 銘柄カードをタップすると、その国の最適な相場サイトが開きます：韓国はNaver証券、日本はYahoo!ファイナンス、米国・スペイン・ブラジル・ドイツ・フランス・インドネシアはYahoo Finance、台湾はYahoo!台湾ファイナンス、ベトナムはTradingView
• 「計算ツールに入れる」で買値・損切り価格を計算ツールへ自動入力
• ティッカーを入力してその国の相場ページを開ける検索欄つき
• 価格はすべて実際の取得値で、ねつ造した数値はありません（韓国：2026-12-24終値で検証済み、海外：代表候補リストを実際の日足で検証）
    • 基準日カード右側とバックテスト上部の「更新」ボタンを押すと、公開相場（Yahoo Finance）から最新の株価・騰落率・出来高を取得して画面とバックテストに反映し、取得時刻を表示します。通信エラー時は既存データを維持

■ バックテストタブ
• 推奨回ごと（第1回：2026-12-24終値）の日次収益率を追跡。2026-12-28の場中価格（13:19時点）を含み、場中／終値／手動タグを表示
• 投資元本を入力（市場別の初期値）、均等配分ポートフォリオの収益率・評価損益・評価額・MFE/MAE
• 状態バッジ：保有中／損切り到達／+1R到達／+3R目標到達
• ネイティブグラフでポートフォリオと銘柄別の日次収益率を比較、タップで日付を選択
• 日次価格を手動で追加・修正・削除（端末内に保存）、同じ日付の再入力は修正
• 推奨日以降のデータがない市場は、収益率を作らず「まだデータなし」と表示

■ 原則タブ
• 買う前のインタラクティブ7項目チェックリスト（進捗バー・リセット・端末内保存）
• A. 5・25・75日ルール：パーフェクトオーダー・出来高・押し目・陽線回復エントリー、エントリー禁止の罠2つ、損切り・3:1利確・抵抗帯での半分利確、買う前の3つの確認とポジションサイズ
• B. 日本原文インタビューの実戦原則7つ：期待値・再現性、理由消失時の即売却、違和感チェック、出来高の信頼性・材料の持続性、リスク上限、メンタルリセット、スイングと中長期の区別
• 事実の補足と原文出典リンク

■ 計算ツールタブ
• 口座総額・1回の許容損失％・買値・損切り価格・抵抗帯（任意）を入力
• 最大許容損失額、損切り幅％、推奨数量、投資額（口座比％）、+1R建値ライン、+3R目標値、想定利益
• 抵抗帯が3:1目標より低い場合は半分利確の案内を表示

■ プライバシーと広告
• 選択した市場・チェックリスト・投資元本・手動の日次価格は端末内にのみ保存され、サーバーへ送信しません
• 会員登録・ログイン・アカウントはありません
• 下部の専用枠にGoogle AdMobのバナー広告を表示します（読み込めないときは場所を取りません）
• 設定(⚙) → 「広告を削除」アプリ内購入（1回限り・₩2,900、Google Play で現地通貨表示）で広告を永久に非表示にできます。支払いは Google Play で処理され、再インストール後は「購入を復元」で戻せます
• お問い合わせ：アプリ上部のⓘボタン → 運営 psdus・psdus0331@gmail.com・お問い合わせページ／プライバシーポリシー

10言語対応：한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 更新 — アプリ内購入「広告を削除」（₩2,900・1回限り永久）を追加：設定(⚙)から購入・購入を復元、購入するとすぐに広告が消えて「広告削除完了 ✓」と表示。価格は Google Play からリアルタイムに取得します。",
}

L["zh-TW"] = {
    "title": "Testa 投資筆記",
    "short_description": "テスタ交易法則 5·25·75 日均線、各國個股、回測與 3:1 計算器。僅供參考。",
    "full_description": """整理日本超級散戶テスタ公開交易原則的學習與記錄應用程式「Testa 投資筆記」。

⚠️ 投資警語 · 僅供參考。投資判斷與風險請自行承擔。
本應用程式並非テスタ本人或官方合作應用程式，而是整理公開交易原則的非官方學習與記錄工具。

■ 個股分頁 — 依國家選擇市場
• 可隨時切換 10 個市場：韓國、日本、美國、台灣、巴西、德國、法國、西班牙、印尼、越南
• 首次啟動會依裝置語言自動選擇市場（繁體中文→台灣、日本語→日本、한국어→韓國、English→美國）
• 以 5·25·75 日均線多頭排列、成交量、回測、紅 K 站回條件，從實際日線篩選出的個股卡片（全部／完全符合／接近）
• 顯示成交量倍數、停損價（停損幅度）、3:1 目標價與注意事項
• 點擊個股卡片即開啟適合該國的看盤網站：韓國 Naver 證券、日本 Yahoo!ファイナンス、美國・西班牙・巴西・德國・法國・印尼 Yahoo Finance、台灣 Yahoo!奇摩股市、越南 TradingView
• 「放入計算機」會把進場價與停損價自動填入計算機分頁
• 提供代號搜尋欄，可輸入其他個股代號開啟該國看盤頁
• 所有價格皆為實際查詢值，沒有編造數據（韓國：已依 2026-12-24 收盤價驗證；海外：以代表性候選名單依實際日線驗證）
    • 點擊基準日卡片右側與回測上方的「重新整理」按鈕，即可從公開行情（Yahoo Finance）取得最新股價、漲跌幅與成交量，更新畫面與回測並顯示查詢時間。網路錯誤時保留現有資料

■ 回測分頁
• 依推薦回次（第 1 次：2026-12-24 收盤）追蹤每日報酬率，包含 2026-12-28 盤中價（13:19 為準），並標示盤中／收盤／手動
• 輸入投資本金（各市場預設值），顯示等權重投資組合報酬率、未實現損益、評估金額、MFE/MAE
• 狀態標籤：持有中／觸及停損／觸及 +1R／觸及 +3R 目標
• 原生圖表比較投資組合與個股每日報酬率，點擊圖表可選擇日期
• 可手動新增、修改、刪除每日價格（儲存於裝置內），再次輸入同一天即可修改
• 尚無推薦日之後資料的市場，不會編造報酬率，而是顯示「尚無資料」

■ 原則分頁
• 買進前互動式 7 項檢查清單（進度條、重設、儲存於裝置內）
• A. 5·25·75 日均線規則：多頭排列、成交量、回測、紅 K 站回進場、兩種禁止進場陷阱、停損・3:1 止盈・壓力區先獲利一半、買進前三項檢查與部位規模
• B. 日本原文訪談實戰原則 7 項：期望值與可重複性、理由消失立即賣出、違和感檢查、成交量可信度與題材持續性、風險上限、心理重置、波段與中長期區分
• 事實補充說明與原文出處連結

■ 計算機分頁
• 輸入總帳戶金額、單次允許損失 %、進場價、停損價、壓力區（選填）
• 輸出最大允許損失、停損幅度 %、建議股數、投入金額（占帳戶 %）、+1R 保本價、+3R 目標價、預估獲利
• 若壓力區低於 3:1 目標，提示先獲利一半

■ 隱私與廣告
• 選擇的市場、檢查清單、投資本金與手動每日價格僅儲存在裝置內，不會傳送到伺服器
• 無需註冊、登入或帳號
• 底部專用欄位顯示 Google AdMob 橫幅廣告（未載入時不佔空間）
• 設定(⚙) → 「移除廣告」應用程式內購買（一次性 · ₩2,900，Google Play 會以當地貨幣顯示）可永久移除廣告。付款由 Google Play 處理，重新安裝後可用「還原購買」找回
• 聯絡我們：應用程式上方 ⓘ 按鈕 → 營運者 psdus・psdus0331@gmail.com・聯絡頁面／隱私權政策

支援 10 種語言：한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 更新 — 新增「移除廣告」應用程式內購買（₩2,900・一次性永久）：在設定(⚙)中購買或還原購買，購買後廣告立即消失並顯示「廣告已移除 ✓」徽章。價格即時從 Google Play 取得。",
}

L["es"] = {
    "title": "Testa Trading Note",
    "short_description": "Reglas 5·25·75 de Testa, acciones por país, backtest y calculadora 3:1.",
    "full_description": """Testa Trading Note es una app de estudio y diario que organiza las reglas de trading públicas de Testa, el superinversor japonés.

⚠️ Aviso · Solo como referencia. Las decisiones de inversión y sus riesgos son suyos.
Esta app no está afiliada a Testa ni a ninguna app oficial; es una herramienta no oficial de estudio y registro que resume principios de trading públicos.

■ Pestaña Acciones — elige un mercado por país
• Cambia en cualquier momento entre 10 mercados: Corea, Japón, EE. UU., Taiwán, Brasil, Alemania, Francia, España, Indonesia y Vietnam
• En el primer inicio el mercado se elige según el idioma del dispositivo (coreano→Corea, japonés→Japón, inglés→EE. UU.)
• Fichas filtradas con precios diarios reales según la alineación 5·25·75, volumen, corrección y recuperación con vela alcista (Todos / Exactos / Cercanos)
• Ratio de volumen, precio de stop (amplitud), objetivo 3:1 y notas de atención
• Toca una ficha para abrir la web de cotizaciones del país: Naver Finance (Corea), Yahoo! Finance Japan, Yahoo Finance (EE. UU., España, Brasil, Alemania, Francia, Indonesia), Yahoo! Taiwan Finance, TradingView (Vietnam)
• «Usar en calculadora» rellena entrada y stop en la pestaña Calculadora
• Caja de búsqueda de ticker para abrir cualquier acción en la web de ese país
• Todos los precios son reales, nada inventado (Corea: cierre 2026-12-24 verificado; otros: lista representativa de candidatos con datos diarios reales)
    • Pulsa «Actualizar» en la tarjeta de base y arriba del Backtest para cargar el último precio, variación y volumen desde cotizaciones públicas (Yahoo Finance) en la pantalla y el backtest, mostrando la hora de consulta. Si falla la red, se conservan los datos existentes

■ Pestaña Backtest
• Seguimiento diario por ronda (Ronda 1: cierre 2026-12-24), incluido el precio intradía 2026-12-28 (13:19) con etiquetas Intradía/Cierre/Manual
• Capital invertido, retorno equiponderado, G/P, valor, MFE/MAE
• Etiquetas: En cartera / Stop alcanzado / +1R alcanzado / Objetivo +3R alcanzado
• Gráfico nativo de la cartera y de cada acción; toca para elegir un día
• Añadir, editar o borrar precios diarios manualmente (guardados en el dispositivo)
• Los mercados sin días posteriores muestran «sin datos» en lugar de rendimientos inventados

■ Pestaña Principios
• Lista interactiva de 7 comprobaciones antes de comprar (barra de progreso, restablecer, guardado local)
• A. Regla 5·25·75: alineación, volumen, corrección, entrada con vela alcista, dos trampas, stop / objetivo 3:1 / salida parcial, tres comprobaciones y tamaño de posición
• B. Siete principios reales de entrevistas japonesas: esperanza y repetibilidad, vender cuando desaparece la razón, incomodidad, credibilidad del volumen, límite de riesgo, reinicio mental, swing vs medio/largo plazo
• Nota de verificación y fuentes originales

■ Pestaña Calculadora
• Entradas: cuenta total, pérdida máx. %, entrada, stop, resistencia (opcional)
• Resultados: pérdida máx. permitida, amplitud del stop %, cantidad recomendada, inversión y % de la cuenta, línea break-even +1R, objetivo +3R, ganancia esperada
• Avisa de vender la mitad si la resistencia está bajo el objetivo 3:1

■ Privacidad y anuncios
• El mercado, la lista, el capital y los precios manuales se guardan solo en el dispositivo; no se envían a ningún servidor
• Sin registro, inicio de sesión ni cuenta
• Anuncio de banner de Google AdMob solo en una franja inferior dedicada (se oculta si no carga)
• Ajustes (⚙) → compra dentro de la app «Quitar anuncios» (pago único · ₩2,900, mostrado en tu moneda local por Google Play): elimina los anuncios para siempre. El pago lo procesa Google Play; tras reinstalar, usa «Restaurar compra»
• Contacto: botón ⓘ arriba → operador psdus · psdus0331@gmail.com · página de contacto / política de privacidad

Disponible en 10 idiomas: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 actualización — Compra dentro de la app «Quitar anuncios» (₩2,900, pago único permanente): cómprala o restáurala en Ajustes (⚙); los anuncios desaparecen al instante y se muestra la insignia «Anuncios quitados ✓». El precio se carga en tiempo real desde Google Play.",
}

L["pt-BR"] = {
    "title": "Testa Trading Note",
    "short_description": "Regras 5·25·75 de Testa, ações por país, backtest e calculadora 3:1.",
    "full_description": """Testa Trading Note é um app de estudo e diário que organiza as regras de negociação públicas de Testa, o superinvestidor japonês.

⚠️ Aviso · Apenas para referência. As decisões de investimento e os riscos são seus.
Este app não é afiliado a Testa nem a qualquer app oficial; é uma ferramenta não oficial de estudo e registro que resume princípios de negociação públicos.

■ Aba Ações — escolha o mercado por país
• Alterne a qualquer momento entre 10 mercados: Coreia, Japão, EUA, Taiwan, Brasil, Alemanha, França, Espanha, Indonésia e Vietnã
• Na primeira abertura o mercado segue o idioma do aparelho (coreano→Coreia, japonês→Japão, inglês→EUA)
• Cartões filtrados com preços diários reais pela alinhamento 5·25·75, volume, correção e recuperação com candle de alta (Todos / Exatos / Próximos)
• Múltiplo de volume, preço de stop (largura), alvo 3:1 e pontos de atenção
• Toque no cartão para abrir a página de cotações do país: Naver Finance (Coreia), Yahoo! Finance Japan, Yahoo Finance (EUA, Espanha, Brasil, Alemanha, França, Indonésia), Yahoo! Taiwan Finance, TradingView (Vietnã)
• «Usar na calculadora» preenche entrada e stop na aba Calculadora
• Campo de ticker para abrir outra ação na página do país
• Todos os preços são reais, nada inventado (Coreia: fechamento 2026-12-24 verificado; demais: lista representativa de candidatos com dados diários reais)
    • Toque em «Atualizar» no cartão de base e no topo do Backtest para carregar o preço, a variação e o volume mais recentes de cotações públicas (Yahoo Finance) na tela e no backtest, mostrando o horário da consulta. Em erro de rede, os dados atuais são mantidos

■ Aba Backtest
• Acompanhamento diário por rodada (Rodada 1: fechamento 2026-12-24), incluindo o preço intradiário de 2026-12-28 (13:19) com marcas Intradiário/Fechamento/Manual
• Valor investido, retorno equiponderado, lucro/prejuízo, valor, MFE/MAE
• Selos: Em carteira / Stop atingido / +1R atingido / Alvo +3R atingido
• Gráfico nativo da carteira e de cada ação; toque para escolher um dia
• Adicionar, editar ou excluir preços diários manualmente (salvos no aparelho)
• Mercados sem dias após a recomendação mostram «sem dados» em vez de retornos inventados

■ Aba Princípios
• Checklist interativo de 7 itens antes de comprar (barra de progresso, redefinir, salvo localmente)
• A. Regra 5·25·75: alinhamento, volume, correção, entrada com candle de alta, duas armadilhas, stop / alvo 3:1 / saída parcial, três verificações e dimensionamento
• B. Sete princípios reais de entrevistas japonesas: expectativa e repetibilidade, vender quando a razão desaparece, incômodo, credibilidade do volume, limite de risco, reset mental, swing vs médio/longo prazo
• Nota de verificação e fontes originais

■ Aba Calculadora
• Entradas: conta total, perda máx. %, entrada, stop, resistência (opcional)
• Resultados: perda máx. permitida, largura do stop %, quantidade recomendada, investimento e % da conta, linha zero a zero +1R, alvo +3R, lucro esperado
• Avisa para realizar metade se a resistência ficar abaixo do alvo 3:1

■ Privacidade e anúncios
• Mercado, checklist, capital e preços manuais ficam salvos só no aparelho; nada é enviado a servidor
• Sem cadastro, login ou conta
• Banner do Google AdMob apenas em uma faixa inferior dedicada (recolhe se não carregar)
• Configurações (⚙) → compra no app «Remover anúncios» (pagamento único · ₩2,900, exibido na sua moeda local pelo Google Play): remove os anúncios para sempre. O pagamento é processado pelo Google Play; após reinstalar, use «Restaurar compra»
• Contato: botão ⓘ no topo → operador psdus · psdus0331@gmail.com · página de contato / política de privacidade

Disponível em 10 idiomas: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 atualização — Compra no app «Remover anúncios» (₩2,900, pagamento único permanente): compre ou restaure em Configurações (⚙); os anúncios somem na hora e aparece o selo «Anúncios removidos ✓». O preço é carregado em tempo real do Google Play.",
}

L["de"] = {
    "title": "Testa Trading Note",
    "short_description": "Testas 5·25·75-Regeln, Aktien nach Land, Backtest, 3:1-Rechner.",
    "full_description": """Testa Trading Note ist eine Lern- und Notiz-App, die die öffentlich bekannten Handelsregeln des japanischen Super-Investors Testa zusammenfasst.

⚠️ Hinweis · Nur zur Information. Anlageentscheidungen und Risiken liegen bei Ihnen.
Diese App ist weder mit Testa selbst noch mit einer offiziellen App verbunden; sie ist ein inoffizielles Lern- und Notizwerkzeug, das öffentliche Handelsprinzipien zusammenfasst.

■ Aktien-Tab — Markt nach Land wählen
• Jederzeit zwischen 10 Märkten wechseln: Korea, Japan, USA, Taiwan, Brasilien, Deutschland, Frankreich, Spanien, Indonesien, Vietnam
• Beim ersten Start wird der Markt nach Gerätesprache gewählt (Koreanisch→Korea, Japanisch→Japan, Englisch→USA)
• Karten aus echten Tageskursen nach 5·25·75-Anordnung, Volumen, Rücksetzer und bullischer Kerze (Alle / Perfekt / Knapp)
• Volumen-Verhältnis, Stop-Kurs (Stop-Breite), 3:1-Ziel und Hinweise
• Tippen auf eine Karte öffnet die passende Kursseite des Landes: Naver Finance (Korea), Yahoo! Finance Japan, Yahoo Finance (USA, Spanien, Brasilien, Deutschland, Frankreich, Indonesien), Yahoo! Taiwan Finance, TradingView (Vietnam)
• „Im Rechner verwenden“ füllt Einstieg und Stop im Rechner-Tab
• Ticker-Suchfeld, um jede andere Aktie auf der Landes-Seite zu öffnen
• Alle Kurse sind echt — nichts erfunden (Korea: Schlusskurs 2026-12-24 verifiziert; andere: repräsentative Kandidatenliste aus echten Tagesdaten)
    • Tippen Sie auf „Aktualisieren“ in der Basis-Karte und oben im Backtest, um den neuesten Kurs, die Veränderung und das Volumen aus öffentlichen Kursdaten (Yahoo Finance) in Ansicht und Backtest zu laden – mit Abrufzeit. Bei Netzwerkfehlern bleiben die vorhandenen Daten erhalten

■ Backtest-Tab
• Tägliche Rendite je Runde (Runde 1: Schlusskurs 2026-12-24), inklusive Intraday-Kurs 2026-12-28 (Stand 13:19) mit Tags Intraday/Schluss/Manuell
• Anlagebetrag, gleichgewichtete Rendite, G/V, Wert, MFE/MAE
• Badges: Gehalten / Stop erreicht / +1R erreicht / +3R-Ziel erreicht
• Natives Diagramm für Portfolio und Einzelaktien; Tippen wählt einen Tag
• Tageskurse manuell hinzufügen, bearbeiten oder löschen (lokal gespeichert)
• Märkte ohne Tage nach der Empfehlung zeigen „keine Daten“ statt erfundener Renditen

■ Prinzipien-Tab
• Interaktive 7-Punkte-Checkliste vor dem Kauf (Fortschrittsbalken, Zurücksetzen, lokal gespeichert)
• A. 5·25·75-Regel: Anordnung, Volumen, Rücksetzer, bullischer Einstieg, zwei Fallen, Stop / 3:1-Ziel / Teilverkauf, drei Prüfungen und Positionsgröße
• B. Sieben Praxisprinzipien aus japanischen Interviews: Erwartungswert & Wiederholbarkeit, bei Wegfall des Grundes verkaufen, Unbehagen-Check, Volumen-Glaubwürdigkeit, Risikolimit, mentaler Neustart, Swing vs. mittel-/langfristig
• Fakten-Hinweis und Originalquellen

■ Rechner-Tab
• Eingaben: Gesamtkonto, max. Verlust %, Einstieg, Stop, Widerstand (optional)
• Ausgaben: max. erlaubter Verlust, Stop-Breite %, empfohlene Menge, Einsatz und % des Kontos, +1R Break-even, +3R-Ziel, erwarteter Gewinn
• Hinweis zum Teilverkauf, wenn der Widerstand unter dem 3:1-Ziel liegt

■ Datenschutz & Anzeigen
• Markt, Checkliste, Kapital und manuelle Kurse werden nur auf dem Gerät gespeichert; nichts wird an Server gesendet
• Keine Registrierung, kein Login, kein Konto
• Google-AdMob-Banner nur in einer eigenen unteren Zone (klappt ein, wenn nicht geladen)
• Einstellungen (⚙) → In-App-Kauf „Werbung entfernen“ (Einmalkauf · ₩2,900, von Google Play in Ihrer Landeswährung angezeigt): entfernt Werbung dauerhaft. Die Zahlung wird über Google Play abgewickelt; nach einer Neuinstallation „Kauf wiederherstellen“ verwenden
• Kontakt: ⓘ-Button oben → Betreiber psdus · psdus0331@gmail.com · Kontaktseite / Datenschutzrichtlinie

Verfügbar in 10 Sprachen: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 Update — In-App-Kauf „Werbung entfernen“ (₩2,900, einmalig dauerhaft): Kauf und Wiederherstellung in den Einstellungen (⚙); Werbung verschwindet sofort, Badge „Werbung entfernt ✓“ erscheint. Der Preis wird live von Google Play geladen.",
}

L["fr"] = {
    "title": "Testa Trading Note",
    "short_description": "Règles 5·25·75 de Testa, actions par pays, backtest, calculateur 3:1.",
    "full_description": """Testa Trading Note est une application d'étude et de journal qui rassemble les règles de trading publiques de Testa, le super-investisseur japonais.

⚠️ Avertissement · À titre indicatif uniquement. Les décisions d'investissement et les risques vous appartiennent.
Cette application n'est ni affiliée à Testa ni à une application officielle ; c'est un outil non officiel d'étude et de journal qui résume des principes de trading publics.

■ Onglet Actions — choisir un marché par pays
• Basculez à tout moment entre 10 marchés : Corée, Japon, États-Unis, Taïwan, Brésil, Allemagne, France, Espagne, Indonésie, Viêt Nam
• Au premier lancement, le marché suit la langue de l'appareil (coréen→Corée, japonais→Japon, anglais→États-Unis)
• Cartes filtrées sur des cours quotidiens réels selon l'alignement 5·25·75, le volume, le repli et la bougie haussière (Tous / Parfaits / Proches)
• Ratio de volume, prix de stop (largeur), objectif 3:1 et points de vigilance
• Touchez une carte pour ouvrir la page de cotation du pays : Naver Finance (Corée), Yahoo! Finance Japan, Yahoo Finance (États-Unis, Espagne, Brésil, Allemagne, France, Indonésie), Yahoo! Taiwan Finance, TradingView (Viêt Nam)
• « Utiliser dans le calculateur » remplit l'entrée et le stop dans l'onglet Calculateur
• Champ de recherche de ticker pour ouvrir une autre action sur le site du pays
• Tous les cours sont réels, rien n'est inventé (Corée : clôture 2026-12-24 vérifiée ; autres : liste représentative de candidats sur données réelles)
    • Appuyez sur « Actualiser » sur la carte de base et en haut du Backtest pour charger le dernier cours, la variation et le volume depuis des cotations publiques (Yahoo Finance) dans l'écran et le backtest, avec l'heure de récupération. En cas d'erreur réseau, les données existantes sont conservées

■ Onglet Backtest
• Suivi quotidien par tour (Tour 1 : clôture 2026-12-24), y compris le cours intraday du 2026-12-28 (à 13h19) avec étiquettes Intraday/Clôture/Manuel
• Capital investi, rendement équipondéré, P&L, valeur, MFE/MAE
• Badges : Détenu / Stop atteint / +1R atteint / Objectif +3R atteint
• Graphique natif du portefeuille et de chaque action ; touchez pour choisir un jour
• Ajouter, modifier ou supprimer des cours quotidiens manuellement (stockés sur l'appareil)
• Les marchés sans séance après la recommandation affichent « pas de données » au lieu de rendements inventés

■ Onglet Principes
• Liste interactive de 7 contrôles avant achat (barre de progression, réinitialiser, stockage local)
• A. Règle 5·25·75 : alignement, volume, repli, entrée sur bougie haussière, deux pièges, stop / objectif 3:1 / sortie partielle, trois vérifications et taille de position
• B. Sept principes de terrain issus d'entretiens japonais : espérance et reproductibilité, vendre quand la raison disparaît, malaise, fiabilité du volume, limite de risque, réinitialisation mentale, swing vs moyen/long terme
• Mise au point factuelle et sources d'origine

■ Onglet Calculateur
• Entrées : compte total, perte max %, entrée, stop, résistance (facultatif)
• Résultats : perte max autorisée, largeur du stop %, quantité recommandée, montant et % du compte, seuil break-even +1R, objectif +3R, gain attendu
• Alerte pour prendre la moitié si la résistance est sous l'objectif 3:1

■ Confidentialité et publicités
• Marché, liste, capital et cours manuels sont stockés uniquement sur l'appareil ; rien n'est envoyé à un serveur
• Pas d'inscription, de connexion ni de compte
• Bannière Google AdMob dans une zone dédiée en bas (se replie si vide)
• Paramètres (⚙) → achat « Supprimer les publicités » (unique · ₩2,900, devise locale via Google Play) : supprime les publicités à vie. Paiement Google Play ; réinstallation → « Restaurer l'achat »
• Contact : bouton ⓘ en haut → éditeur psdus · psdus0331@gmail.com · page de contact / politique de confidentialité

Disponible en 10 langues : 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 mise à jour — Achat intégré « Supprimer les publicités » (₩2,900, achat unique permanent) : achetez ou restaurez dans Paramètres (⚙) ; les publicités disparaissent aussitôt et le badge « Publicités supprimées ✓ » s'affiche. Le prix est chargé en direct depuis Google Play.",
}

L["id"] = {
    "title": "Testa Trading Note",
    "short_description": "Aturan 5·25·75 Testa, saham per negara, backtest, kalkulator 3:1.",
    "full_description": """Testa Trading Note adalah aplikasi belajar dan jurnal yang merangkum prinsip trading publik Testa, superinvestor Jepang.

⚠️ Peringatan · Hanya sebagai referensi. Keputusan dan risiko investasi sepenuhnya milik Anda.
Aplikasi ini bukan milik Testa maupun aplikasi resmi berafiliasi; ini alat belajar & catat tidak resmi yang merangkum prinsip trading publik.

■ Tab Saham — pilih pasar per negara
• Ganti kapan saja antara 10 pasar: Korea, Jepang, AS, Taiwan, Brasil, Jerman, Prancis, Spanyol, Indonesia, Vietnam
• Saat pertama dibuka, pasar dipilih otomatis sesuai bahasa perangkat (Korea→Korea, Jepang→Jepang, Inggris→AS)
• Kartu saham disaring dari harga harian asli dengan susunan 5·25·75, volume, koreksi, dan pemulihan candle hijau (Semua / Cocok penuh / Mendekati)
• Rasio volume, harga stop (lebar stop), target 3:1, dan catatan perhatian
• Ketuk kartu untuk membuka situs kuotasi negara itu: Naver Finance (Korea), Yahoo! Finance Japan, Yahoo Finance (AS, Spanyol, Brasil, Jerman, Prancis, Indonesia), Yahoo! Taiwan Finance, TradingView (Vietnam)
• "Pakai di kalkulator" mengisi harga masuk dan stop di tab Kalkulator
• Kotak pencarian ticker untuk membuka saham lain di situs negara tersebut
• Semua harga asli, tidak ada yang dikarang (Korea: penutupan 2026-12-24 terverifikasi; lainnya: daftar kandidat representatif dari data harian asli)
    • Tekan "Perbarui" di kartu dasar dan di atas Backtest untuk memuat harga, perubahan, dan volume terbaru dari kuotasi publik (Yahoo Finance) ke layar dan backtest, lengkap dengan waktu pengambilan. Jika jaringan gagal, data yang ada dipertahankan

■ Tab Backtest
• Pelacakan return harian per putaran (Putaran 1: penutupan 2026-12-24), termasuk harga intraday 2026-12-28 (per 13:19) dengan label Intraday/Penutupan/Manual
• Modal investasi, return portofolio bobot sama, laba/rugi, nilai, MFE/MAE
• Badge: Masih dipegang / Stop tercapai / +1R tercapai / Target +3R tercapai
• Grafik native portofolio dan tiap saham; ketuk untuk memilih hari
• Tambah, edit, atau hapus harga harian manual (disimpan di perangkat)
• Pasar tanpa hari setelah rekomendasi menampilkan "belum ada data", bukan return karangan

■ Tab Prinsip
• Daftar periksa interaktif 7 item sebelum membeli (bilah progres, reset, disimpan lokal)
• A. Aturan 5·25·75: susunan, volume, koreksi, entri candle hijau, dua jebakan, stop / target 3:1 / keluar bertahap, tiga cek dan ukuran posisi
• B. Tujuh prinsip praktis dari wawancara Jepang: ekspektasi & keterulangan, jual saat alasan hilang, rasa janggal, kredibilitas volume, batas risiko, reset mental, swing vs jangka menengah/panjang
• Catatan verifikasi fakta dan sumber asli

■ Tab Kalkulator
• Input: total akun, % kerugian maks per transaksi, harga masuk, stop, resistensi (opsional)
• Hasil: kerugian maks diizinkan, lebar stop %, jumlah disarankan, modal dan % akun, garis impas +1R, target +3R, perkiraan untung
• Peringatan ambil untung setengah jika resistensi di bawah target 3:1

■ Privasi & iklan
• Pilihan pasar, daftar periksa, modal, dan harga manual disimpan hanya di perangkat; tidak dikirim ke server
• Tanpa daftar, login, atau akun
• Banner Google AdMob hanya di slot bawah khusus (menutup sendiri jika gagal dimuat)
• Pengaturan (⚙) → pembelian dalam aplikasi «Hapus iklan» (sekali bayar · ₩2,900, ditampilkan dalam mata uang lokal oleh Google Play): menghapus iklan secara permanen. Pembayaran diproses Google Play; setelah instal ulang, gunakan «Pulihkan pembelian»
• Kontak: tombol ⓘ di atas → operator psdus · psdus0331@gmail.com · halaman kontak / kebijakan privasi

Tersedia dalam 10 bahasa: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 pembaruan — Pembelian dalam aplikasi «Hapus iklan» (₩2,900, sekali bayar permanen): beli atau pulihkan di Pengaturan (⚙); iklan langsung hilang dan lencana «Iklan dihapus ✓» tampil. Harga dimuat langsung dari Google Play.",
}

L["vi"] = {
    "title": "Testa Trading Note",
    "short_description": "Quy tắc 5·25·75 của Testa, cổ phiếu theo nước, backtest, máy tính 3:1.",
    "full_description": """Testa Trading Note là ứng dụng học tập và ghi chép tổng hợp các nguyên tắc giao dịch công khai của Testa, siêu nhà đầu tư Nhật Bản.

⚠️ Cảnh báo · Chỉ để tham khảo. Mọi quyết định và rủi ro đầu tư là của bạn.
Ứng dụng này không liên kết với Testa hay bất kỳ ứng dụng chính thức nào; đây là công cụ học tập và ghi chép không chính thức, tổng hợp các nguyên tắc giao dịch công khai.

■ Tab Cổ phiếu — chọn thị trường theo quốc gia
• Chuyển bất cứ lúc nào giữa 10 thị trường: Hàn Quốc, Nhật Bản, Mỹ, Đài Loan, Brazil, Đức, Pháp, Tây Ban Nha, Indonesia, Việt Nam
• Lần đầu mở, thị trường tự chọn theo ngôn ngữ thiết bị (tiếng Hàn→Hàn Quốc, tiếng Nhật→Nhật Bản, tiếng Anh→Mỹ)
• Thẻ cổ phiếu được sàng lọc từ giá hằng ngày thật theo xếp lớp 5·25·75, khối lượng, điều chỉnh và nến tăng hồi phục (Tất cả / Khớp hoàn toàn / Gần đạt)
• Hệ số khối lượng, giá cắt lỗ (độ rộng), mục tiêu 3:1 và lưu ý
• Chạm thẻ để mở trang báo giá của nước đó: Naver Finance (Hàn), Yahoo! Finance Japan, Yahoo Finance (Mỹ, Tây Ban Nha, Brazil, Đức, Pháp, Indonesia), Yahoo! Taiwan Finance, TradingView (Việt Nam)
• "Dùng trong máy tính" điền giá vào và cắt lỗ vào tab Máy tính
• Ô tìm mã để mở mã khác trên trang của nước đó
• Mọi giá đều là dữ liệu thật, không bịa đặt (Hàn Quốc: đã xác minh giá đóng cửa 2026-12-24; nước khác: danh sách ứng viên đại diện từ dữ liệu ngày thật)
    • Nhấn "Cập nhật" trên thẻ cơ sở và ở đầu tab Backtest để tải giá, mức thay đổi và khối lượng mới nhất từ dữ liệu công khai (Yahoo Finance) vào màn hình và backtest, kèm thời gian truy xuất. Khi lỗi mạng, dữ liệu hiện có được giữ nguyên

■ Tab Backtest
• Theo dõi lợi nhuận hằng ngày theo vòng (Vòng 1: đóng cửa 2026-12-24), gồm giá trong phiên 2026-12-28 (lúc 13:19) với nhãn Trong phiên/Đóng cửa/Thủ công
• Vốn đầu tư, lợi nhuận danh mục chia đều, lãi/lỗ, giá trị, MFE/MAE
• Nhãn: Đang nắm giữ / Chạm cắt lỗ / Đạt +1R / Đạt mục tiêu +3R
• Biểu đồ gốc cho danh mục và từng mã; chạm để chọn ngày
• Thêm, sửa, xóa giá hằng ngày thủ công (lưu trên thiết bị)
• Thị trường chưa có ngày sau khuyến nghị hiển thị "chưa có dữ liệu" thay vì bịa lợi nhuận

■ Tab Nguyên tắc
• Danh sách kiểm tra tương tác 7 mục trước khi mua (thanh tiến độ, đặt lại, lưu trên thiết bị)
• A. Quy tắc 5·25·75: xếp lớp, khối lượng, điều chỉnh, vào bằng nến tăng, hai bẫy, cắt lỗ / mục tiêu 3:1 / chốt một phần, ba kiểm tra và định cỡ vị thế
• B. Bảy nguyên tắc thực chiến từ phỏng vấn Nhật: kỳ vọng & tính lặp lại, bán khi lý do mất đi, cảm giác khác thường, độ tin cậy khối lượng, giới hạn rủi ro, đặt lại tâm lý, lướt sóng vs trung/dài hạn
• Ghi chú kiểm chứng và nguồn gốc

■ Tab Máy tính
• Nhập: tổng tài khoản, % lỗ tối đa mỗi lệnh, giá vào, cắt lỗ, kháng cự (tùy chọn)
• Kết quả: lỗ tối đa cho phép, độ rộng cắt lỗ %, số lượng đề xuất, vốn và % tài khoản, mốc hòa vốn +1R, mục tiêu +3R, lợi nhuận dự kiến
• Cảnh báo chốt nửa nếu kháng cự dưới mục tiêu 3:1

■ Quyền riêng tư & quảng cáo
• Thị trường, danh sách, vốn và giá thủ công chỉ lưu trên thiết bị; không gửi lên máy chủ
• Không đăng ký, đăng nhập hay tài khoản
• Banner Google AdMob chỉ ở ô dưới cùng riêng biệt (thu lại khi không tải được)
• Cài đặt (⚙) → mua trong ứng dụng «Xóa quảng cáo» (mua một lần · ₩2,900, Google Play hiển thị theo tiền tệ địa phương): xóa quảng cáo vĩnh viễn. Thanh toán do Google Play xử lý; sau khi cài lại, dùng «Khôi phục giao dịch mua»
• Liên hệ: nút ⓘ trên cùng → nhà phát triển psdus · psdus0331@gmail.com · trang liên hệ / chính sách quyền riêng tư

Hỗ trợ 10 ngôn ngữ: 한국어, English, 日本語, 繁體中文, Español, Português (Brasil), Deutsch, Français, Bahasa Indonesia, Tiếng Việt.""",
    "release_notes": "v1.0.2 cập nhật — Mua trong ứng dụng «Xóa quảng cáo» (₩2,900, một lần vĩnh viễn): mua hoặc khôi phục trong Cài đặt (⚙); quảng cáo biến mất ngay và hiện huy hiệu «Đã xóa quảng cáo ✓». Giá được tải trực tiếp từ Google Play.",
}

REQUIRED = {
    "ko": ["참고용으로만 활용해 주세요", "투자 판단과 책임은 본인에게 있습니다", "테스타 본인 및 공식 제휴 앱이 아닌", "테스타", "광고 제거"],
    "en": ["For reference only", "risks are your own", "not affiliated with Testa", "Testa", "Remove ads"],
    "ja": ["参考用としてご利用ください", "投資判断と責任はご自身", "本アプリはテスタ氏本人・公式提携アプリではありません", "テスタ", "広告を削除"],
    "zh-TW": ["僅供參考", "投資判斷與風險", "非官方", "テスタ", "移除廣告"],
    "es": ["Solo como referencia", "riesgos son suyos", "no está afiliada a Testa", "Testa", "Quitar anuncios"],
    "pt-BR": ["Apenas para referência", "riscos são seus", "não é afiliado a Testa", "Testa", "Remover anúncios"],
    "de": ["Nur zur Information", "Risiken liegen bei Ihnen", "inoffizielles", "Testa", "Werbung entfernen"],
    "fr": ["À titre indicatif", "risques vous appartiennent", "non officiel", "Testa", "Supprimer les publicités"],
    "id": ["Hanya sebagai referensi", "risiko investasi sepenuhnya milik Anda", "tidak resmi", "Testa", "Hapus iklan"],
    "vi": ["Chỉ để tham khảo", "rủi ro đầu tư là của bạn", "không chính thức", "Testa", "Xóa quảng cáo"],
}
BANNED = ["\ud1a0\uc2a4", "Toss", "toss", "TOSS", "\ud53c\ud074", "\u0050ickle", "\u0070ickle"]


def main():
    listings = []
    counts = []
    for lang in LOCALE_TAGS:
        e = L[lang]
        for field in ("title", "short_description", "full_description", "release_notes"):
            assert e[field].strip(), f"{lang} empty {field}"
            for b in BANNED:
                assert b not in e[field], f"{lang}/{field} contains banned {b}"
        for kw in REQUIRED[lang]:
            assert kw in e["full_description"], f"{lang} full_description missing '{kw}'"
        assert len(e["title"]) <= 30, f"{lang} title too long: {len(e['title'])}"
        assert len(e["short_description"]) <= 80, f"{lang} short too long: {len(e['short_description'])}"
        assert len(e["full_description"]) <= 4000, f"{lang} full too long: {len(e['full_description'])}"
        assert len(e["release_notes"]) <= 500, f"{lang} notes too long: {len(e['release_notes'])}"
        listings.append({
            "locale": LOCALE_TAGS[lang],
            "language": lang,
            "title": e["title"],
            "short_description": e["short_description"],
            "full_description": e["full_description"],
            "release_notes": e["release_notes"],
        })
        counts.append({
            "locale": LOCALE_TAGS[lang],
            "title": len(e["title"]),
            "short_description": len(e["short_description"]),
            "full_description": len(e["full_description"]),
            "release_notes": len(e["release_notes"]),
        })

    doc = {
        "app": "테스타 투자노트 (Testa Trading Note)",
        "package": PACKAGE,
        "version_name": VERSION_NAME,
        "version_code": VERSION_CODE,
        "generated_on": "2026-12-29",
        "primary_language": "ko-KR",
        "privacy_policy_url": PRIVACY_URL,
        "contact_url": CONTACT_URL,
        "contact_email": CONTACT_EMAIL,
        "limits": {"title": 30, "short_description": 80, "full_description": 4000, "release_notes": 500},
        "supported_locales": list(LOCALE_TAGS.values()),
        "listings": listings,
        "char_counts": counts,
    }
    os.makedirs(OUT_DIR, exist_ok=True)
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.json"), "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
    md = ["# 테스타 투자노트 — Play Store 등록정보 10개 언어", ""]
    md.append(f"- 패키지: `{PACKAGE}` · 버전 {VERSION_NAME} ({VERSION_CODE}) · 생성일 2026-12-29")
    md.append(f"- 개인정보처리방침: {PRIVACY_URL}")
    md.append(f"- 문의 페이지: {CONTACT_URL} · 문의 이메일: {CONTACT_EMAIL}")
    md.append("")
    for i, it in enumerate(listings):
        c = counts[i]
        md.append(f"## {it['locale']} ({it['language']})")
        md.append(f"### {it['title']}")
        md.append("")
        md.append(f"**짧은 설명** ({c['short_description']}/80): {it['short_description']}")
        md.append("")
        md.append("**전체 설명**")
        md.append("")
        md.append(it["full_description"])
        md.append("")
        md.append(f"**릴리스 노트** ({c['release_notes']}/500): {it['release_notes']}")
        md.append("")
    with open(os.path.join(OUT_DIR, "playstore_listings_10lang.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(md))
    print("ok listings:", len(listings), "banned words: 0")
    for c in counts:
        print(c)


if __name__ == "__main__":
    main()
