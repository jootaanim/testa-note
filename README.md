# 테스타 투자노트 (Testa Trading Note)

일본 슈퍼개미 테스타의 매매법(5·25·75일 이평선 · 3:1 손익비)을 정리한 **안드로이드 학습·기록 앱**입니다.
공개 시장 데이터를 실제로 조회해 정리한 참고용 도구이며, 테스타 본인·공식 제휴 앱이 아닙니다.
투자 판단과 책임은 본인에게 있습니다.

- 앱 이름: 테스타 투자노트 (기본 영어: Testa Trading Note, 日本語: テスタ投資ノート)
- 패키지: `com.jootaanim.testanote` · 버전 `1.0.10` (versionCode 11) · minSdk 26 / targetSdk 36
- 웹: https://jootaanim.github.io/testa-note/ · [문의](https://jootaanim.github.io/testa-note/contact.html) · [개인정보처리방침](https://jootaanim.github.io/testa-note/privacy-policy.html)
- 문의: 운영자 `psdus` · psdus0331@gmail.com

## 기능

| 탭 | 내용 |
|---|---|
| 종목 | 10개 시장(한국·일본·미국·대만·브라질·독일·프랑스·스페인·인도네시아·베트남) 선택 칩, 기기 언어에 맞는 시장 자동 선택, 필터(전체/완벽 일치/근접), **표시 개수 선택 칩(3·5·10·전체, 기본 상위 5개)**과 `총 M개 충족 · 상위 N개 표시` 안내, 종목 카드 → 나라별 증권 사이트 바로가기, `계산기에 넣기`, 티커 검색, 기준일 카드의 **`갱신`** 버튼(① 매일 자동 스캔된 `picks.json`으로 시장별 추천 종목·기준일 통째로 교체 ② 공개 시세에서 최신 가격·등락률·거래량 조회, 기준일·추천 갱신 시각·조회 시각·이전 데이터(stale) 배지 표시, 선정 사유 표시) |
| 백테스트 | **한 줄 회차 선택 바**`‹` · `N회차 · MM/dd ▾` · `›`로 회차를 오가고, 가운데를 누르면 **전체 회차 목록(최신순 · 현재 회차 체크 강조 · 회차·날짜·종목 수)** 이 열려 바로 선택(기본 선택은 항상 가장 최근에 생성한 회차, 최신 회차에서 `›` 비활성화, 회차가 누적돼도 선택 바는 한 줄 높이 고정, 선택 바 아래·회차 선택 시트에 `최근 15회차까지 보관되며, 초과 시 가장 오래된 회차부터 자동 삭제돼요.` 안내), 각 회차의 일별 수익률·통계·차트·일별 표(한국 1회차: 2026-12-24 종가 → 추적 종가 → 2026-12-28 장중), 원금 입력, 동일비중 포트폴리오 수익률·평가손익·MFE/MAE, 상태 배지, Canvas 차트, 수동 일별 가격 추가/수정/삭제, 상단 **`갱신`** 버튼(최신 추천 + 모든 과거 회차 종목의 오늘 시세를 조회해 선택한 회차의 오늘 기준 수익률에 반영) |
| 원칙 | 매수 전 7항목 인터랙티브 체크리스트(진행률·초기화), A. 5·25·75일 정형화 룰, B. 일본 원문 인터뷰 실전 원칙 7가지, 사실 보완 안내, 원문 출처 |
| 계산기 | 총 계좌·허용 손실 %·진입가·손절가·저항대(선택) → 최대 허용 손실액, 손절폭, 권장 수량, 투입금(%), +1R 본전선, +3R 목표가, 예상 수익금, 저항대 절반 익절 안내 |
| 앱정보 | v1.0.10 신규 — 제일 상단 카드 `앱 공유하기` · `개발자의 다른 앱 보기`, 운영자 psdus, 이메일 mailto·복사, 문의 페이지, 개인정보처리방침, 투자 주의·비공식 안내, 버전 |

- 하단 맨 오른쪽 **`앱정보`** 탭 — 제일 상단 카드에 **`앱 공유하기`**(시스템 공유 시트로 앱 이름·간단 소개·Play 스토어 링크 공유) · **`개발자의 다른 앱 보기`**(`https://jootaanim.github.io/` 열기), 그 아래 운영자 psdus, 이메일 mailto·복사, 문의 페이지, 개인정보처리방침, 투자 주의·비공식 안내
- 무료 + Google AdMob 광고 전용(v1.0.10) — 인앱 결제·설정 화면 없음 · `MobileAds.initialize` 직전 전역 `RequestConfiguration` `MAX_AD_CONTENT_RATING_G`(규칙 13)로 18세 이상 성인 광고 차단
- 10개 언어: en(기본), ko, ja, zh-TW, es, pt-BR, de, fr, id, vi + `locales_config.xml`
- Google AdMob 배너: 루트 세로 3단 `Column`(본문 weight=1 / 배너 슬롯 / 하단 탭바 60dp) — 배너 로드 전후 모두 본문·탭바를 가리지 않음
- `갱신` 버튼(v1.0.4)은 먼저 `https://jootaanim.github.io/testa-note/picks.json`을 **캐시 우회 쿼리(`?t=현재시각`) + `Cache-Control: no-cache`** 로 즉시 받아 **유효한 스키마(`schemaVersion: 1`)면 시장별 추천 종목·기준일(`asOfDate`)·기준 종류(`asOfBasis`: `today_close` 당일 종가 / `prev_close` 직전 확정 종가)를 통째로 최신본으로 교체**해 SharedPreferences에 캐시합니다. 이어서 그 시장 추천 종목의 **6개월 일봉**(Yahoo Finance chart JSON API, 한국은 `.KS`→`.KQ` 순)을 조회해 **당일 종가(장마감 후) 또는 장중 현재가** 기준으로 가격·등락률·거래량 배수·고가·저가를 즉시 반영하고, 5·25·75일선을 다시 계산해 **진입 요건(정배열·세 선 우상향·5일선 위)을 충족하면 손절가(최근 눌림 저점)·3:1 목표가를 당일 종가 기준으로 갱신**하며 백테스트 최신일 수익률도 즉시 바뀝니다. 화면에는 `당일 종가`/`장중 시세` 배지, `시세 기준일 YYYY-MM-DD · 당일 종가`, 추천의 `당일 종가 기준`/`직전 확정 종가 기준` 배지가 표시됩니다. 네트워크 실패·깨진 JSON·구버전 스키마·일부 종목 실패 시에는 크래시 없이 **기존 캐시/내장 데이터를 유지**하고 안내 문구와 Android Toast 메시지를 보여 줍니다. 스캔이 실패한 시장은 이전 데이터를 유지하며 화면에 `이전 데이터` 배지와 사유를 표시합니다
- **상위 5개 기본 표시 + 표시 개수 선택(v1.0.6)**: 종목 탭의 기준일 카드 아래에 `표시 개수` 선택 칩 **3 · 5 · 10 · 전체**를 두고 기본값은 **상위 5개**입니다. 조건 충족 종목이 5개보다 적으면(0~4개) 억지로 채우지 않고 충족한 개수만 보여 주며, 5개를 넘으면 점수(`_tie`) 순 상위 5개만 표시합니다. `전체`를 고르면 저장된 충족 종목 전체를, `3`·`10`은 각각 상위 3개·10개를 표시합니다. 선택한 값은 `TestaStore`(SharedPreferences `pick_count`)에 저장되어 앱을 다시 열어도 유지되고, 선택 칩 아래에 `총 M개 충족 · 상위 N개 표시`(전체 표시면 `총 M개 충족 · 전체 표시`)가 10개 언어로 표시됩니다. 표시 개수는 종목 탭 카드에만 적용되고, 백테스트 탭은 해당 회차에 저장된 추천 종목 전체를 그대로 사용합니다.
- **하단 `앱정보` 탭 + 헤더 `i` 버튼 제거 + 성인 광고 차단(v1.0.10)**: ① 하단 탭바 맨 오른쪽에 **`앱정보`** 탭(`tab_info`, `tab_label_info`)을 추가하고, 예전 헤더 ⓘ 로 열던 `문의하기 / 앱 정보` 화면(공유·운영자·이메일·문의·개인정보처리방침·투자 주의·비공식 안내·버전)을 그대로 이 탭으로 옮겼습니다. 닫기 버튼·화면 제목 줄은 탭 전환으로 대신해 없앴고, 탭 5개 라벨(`종목·백테스트·원칙·계산기·앱정보`)은 10개 언어에서 360dp 한 줄로 잘리지 않게 10.5sp·`softWrap=false` 로 맞췄습니다. ② **규칙 15** — 헤더 우측 상단 `i` 버튼(`btn_info`)과 `InfoGlyph` 를 완전히 제거해 헤더에는 앱 이름·부제만 남았습니다. ③ **규칙 13** — `AdSafety` 를 추가해 `MobileAds.initialize(...)` 호출 **직전에** `RequestConfiguration.Builder().setMaxAdContentRating(MAX_AD_CONTENT_RATING_G).build()` 를 전역 적용합니다(`AdSafety.configureThenInitialize`). 신규 문구 `tab_info` 1개(ko `앱정보`), 삭제 문구 `contact_title`·`contact_close`.
- **문의하기 / 앱 정보 최상단 '앱 공유하기' · '개발자의 다른 앱 보기'(v1.0.9)**: 가이드 14번 — 상단 헤더 ⓘ 로 여는 `문의하기 / 앱 정보` 화면의 **첫 번째 카드**(`share_card`)에 두 버튼을 두었습니다. `앱 공유하기`(`btn_share_app`)는 `Intent.ACTION_SEND`(`text/plain`) 를 시스템 공유 시트(`Intent.createChooser`)로 열어 앱 이름·간단 소개(`app_subtitle`)·`https://play.google.com/store/apps/details?id=com.jootaanim.testanote` 를 공유하고, `개발자의 다른 앱 보기`(`btn_developer_apps`)는 `Intent.ACTION_VIEW` 로 `https://jootaanim.github.io/` 를 엽니다. 두 동작 모두 처리할 앱이 없을 때(`ActivityNotFoundException`) 크래시 없이 안내 Toast 를 보여 줍니다(`AppShare`). 신규 문구 6개(`share_card_heading`·`btn_share_app`·`btn_developer_apps`·`share_app_message`·`share_app_not_found`·`open_link_failed`)를 10개 언어로 추가했습니다. testTag: `share_card`, `share_card_heading`, `btn_share_app`, `btn_developer_apps`.
- **회차 보관 안내 + 닫기 버튼 한 줄 수정(v1.0.8)**: 백테스트 탭의 한 줄 회차 선택 바 바로 아래와 회차 선택 하단 시트 헤더 아래에 작은 회색 안내 문구 **`최근 15회차까지 보관되며, 초과 시 가장 오래된 회차부터 자동 삭제돼요.`**(`bt_round_retention_note`, 10개 언어, `%1$d` = `ROUND_HISTORY_LIMIT = 15`, `tools/scan.py`의 `HISTORY_MAX_ROUNDS_PER_MARKET = 15`와 동일)를 표시합니다. 또한 `FinButton` 에 최소 너비(compact 60dp / 일반 72dp)·가로 패딩(16/20dp)과 `softWrap = false` 를 넣어, 하단 시트 오른쪽 위 `닫기` 버튼 글자가 버튼 밖으로 삐져나오거나 두 줄로 접히지 않고 한 줄 가운데에 깔끔하게 표시됩니다. testTag: `bt_round_retention_note`, `bt_round_picker_note`.
- **한 줄 회차 선택기(v1.0.7)**: 백테스트 탭의 회차 선택을 여러 줄로 쌓이던 `FlowRow` 칩에서 **항상 한 줄 높이(52dp)인 선택 바**로 바꿨습니다 — 왼쪽 `‹`(더 이전 회차) · 가운데 `N회차 · MM/dd ▾`(현재 회차 · 최신 배지 · 종목 수) · 오른쪽 `›`(더 최근 회차). 회차가 1개뿐이거나 양 끝이면 해당 화살표를 비활성화합니다. 가운데를 누르면 **전체 회차 선택 목록(최신 회차가 맨 위)** 이 열리고 각 행에 `회차 · 날짜`, `종목 N개`, 최신 회차 배지, 현재 선택된 회차의 파란 체크 강조가 표시되며, 행을 누르면 즉시 그 회차로 전환되고 닫힙니다(바깥 어두운 배경·`닫기`로도 닫힘). **기본 선택은 백테스트 탭 진입 시와 시장 전환 시 모두 가장 최근에 생성한 회차(마지막 `round` · 최신 `asOfDate`)** 이고, 최신 회차에 조건 충족 종목이 없으면(0종목) 그 회차를 최신으로 보여 주며 `이 회차는 조건 충족 종목이 없어요.` 안내만 표시합니다(빈 회차는 종목·차트·일별 카드를 숨김). 화살표 방향은 `‹`=과거, `›`=더 최근입니다. testTag: `bt_round_selector`, `bt_round_prev`, `bt_round_next`, `bt_round_current`, `bt_round_picker`, `bt_round_picker_item_<id>`, `bt_round_picker_close`, `bt_round_picker_scrim`, `bt_round_empty`. 신규 문구 9개(`bt_round_picker_title`·`bt_round_picker_sub`·`bt_round_prev`·`bt_round_next`·`bt_round_open_picker`·`bt_round_stocks_fmt`·`bt_round_latest_badge`·`bt_round_picker_close`·`bt_round_empty`)를 10개 언어로 추가했습니다.
- **과거 회차 백테스트(v1.0.5)**: `picks.json`의 `history` 배열(회차별 `id`·`market`·`asOfDate`·`round`·`picks`·`track`)을 `PicksFeedParser`가 읽어, `AppData`가 시장별 `snapshots`(오래된 회차 → 최신 회차, `round` 순·중복 제거)를 만듭니다. 각 회차 스냅샷은 추천일 `BASE` 행 + `track`의 일별 종가·고가·저가 `CLOSE` 행(날짜순·중복 날짜 제거)으로 구성되고, `markets`의 최신 추천은 마지막 회차로 합쳐집니다(같은 회차의 `track` 포함). 백테스트 탭의 회차 칩을 누르면 그 회차의 종목·수익률·차트·일별 표가 즉시 바뀌며, 기존 `history` 회차·`track`이 깨져 있어도 정상 회차만 반영해 앱이 멈추지 않습니다. **`↻ 갱신`** 은 그 시장의 최신 추천과 모든 과거 회차 종목을 코드 기준 중복 없이 모아 시세를 조회하므로, 과거 회차를 선택해도 오늘 기준 수익률·차트에 최신(장중/당일 종가) 시세가 반영됩니다(`track`에 같은 날짜 종가가 이미 있어도 최신 시세가 그 날을 덮어씁니다).
- **매일 자동 종목 스캐너**: `.github/workflows/scan.yml`(매일 07:00 KST + 수동 `workflow_dispatch`) → `tools/scan.py`가 `tools/universe.json`의 10개 시장 후보를 Yahoo Finance 일봉 6개월로 받아 테스타 5·25·75일 룰(정배열·세 선 우상향, 종가 5일선 위, 양봉 5일선 회복·거래량 1배 이상·최근 10일 75일선 이탈 없음 = PERFECT / 정배열·5일선 위이나 일부 미충족 = NEAR, 손절가=최근 눌림 저점, 목표가=진입가+3R)로 걸러 `docs/picks.json`을 커밋·푸시합니다. **장마감 뒤 Yahoo 일봉에 당일 종가가 반영돼 있으면 그 날짜를 기준일로 즉시 당일 종가 선정**하고(거래소 현지 날짜 기준), 아직 장중·개장 전인 시장은 직전 확정 종가를 씁니다 — 시장마다 `asOfDate`·`asOfBasis`(`today_close`/`prev_close`)·`session`(`closed`/`open`/`pre`)을 기록합니다. 장마감 직후 일봉이 종목마다 늦게 반영되면 뒤처진 종목만 잠깐 기다렸다 다시 조회하고, 그래도 오늘 봉이 과반 미만이면 직전 확정 거래일 기준으로 선정합니다. 한 시장이 실패해도 나머지 시장은 갱신하고 실패한 시장은 기존 정상 데이터를 `stale: true`·`lastError`로 유지합니다. 조건 충족 종목은 점수 순으로 최대 **30개**(`MAX_STORED_PICKS = 30`)까지 저장합니다(3개 초과 충족 시 앱 기본 표시는 상위 5개). 3개 미만이면 억지로 채우지 않고 실제 개수와 사유(`note`)만 저장하며, 30개를 넘으면 `조건 충족 N종목 중 상위 30종목`으로 메모합니다
- **누적 히스토리(`history`)**: `docs/picks.json` 최상위 `history` 배열에 회차별 추천을 누적합니다(회차 id `scan-<시장>-<기준일>` / 내장 검증 `r1-<시장>-<기준일>`, `source: scan|builtin`, `round`, `picks`, `track`). 새 스캔의 `(시장, 기준일)`이 이미 있으면 종목·메모만 갱신하고 없을 때만 새 회차를 추가하며, 모든 회차의 추천 종목에 대해 기준일 다음 거래일부터의 일별 종가·고가·저가(`track: [{date, close[], high[], low[]}]`, picks 순서)를 매 스캔마다 갱신합니다. 종목 일부 조회 실패 시 그 회차의 이전 정상 `track`을 유지하고, 시장별 최근 15회차만 보존합니다. 기존 앱 v1.0.3의 `PicksFeedParser`는 모르는 최상위 필드를 무시하므로 `history`가 추가돼도 그대로 호환됩니다(`PicksFeedTest.parse_ignoresUnknownTopLevelHistoryAndTrackFields`).
- 모든 입력·설정은 기기 내부 SharedPreferences에만 저장, 서버 없음

## 시장별 데이터 기준

| 시장 | 기준일 | 통화/단위 | 후보 수 | 완벽/근접 | 비고 |
|---|---|---|---|---|---|
| KR | 2026-12-24 종가 | 원 | 67 | 1 / 2 | 2026-12-24 종가 검증 완료, 12-28 13:19 장중 스냅샷 |
| JP | 2026-12-28 종가 | 円 | 71 | 0 / 3 | Yahoo Finance 일봉 |
| US | 2026-12-24 종가 | $ | 91 | 0 / 3 | 〃 |
| TW | 2026-12-28 종가 | NT$ | 155 | 0 / 2 | 〃 |
| BR | 2026-12-23 종가 | R$ | 116 | 0 / 1 | 조건 충족 1개뿐 → 티커 검색 안내 |
| DE | 2026-12-23 종가 | € | 56 | 1 / 2 | 〃 |
| FR | 2026-12-24 종가 | € | 47 | 0 / 3 | 〃 |
| ES | 2026-12-24 종가 | € | 42 | 1 / 2 | 〃 |
| ID | 2026-12-28 종가 | Rp | 129 | 0 / 3 | 〃 |
| VN | 2026-12-28 종가 | ₫ | 137 | 0 / 2 | TradingView 링크 |

가격은 모두 실제 조회값이며 지어낸 수치는 없습니다. 추천일이 최신 거래일인 해외 시장은 추천 이후 추적일이 없어 수익률 0.00%·`보유 중`으로 표시하고, 수동 가격을 추가하면 추적을 시작합니다.

## 빌드 · 테스트

```bash
export JAVA_HOME=... ANDROID_HOME=... ANDROID_SDK_ROOT=...
./gradlew testDebugUnitTest testReleaseUnitTest --no-daemon
./gradlew assembleDebug --no-daemon
RELEASE_SIGNING_PROPERTIES=/path/to/keystore.properties ./gradlew assembleRelease bundleRelease --no-daemon
```

- Robolectric API 35 · 오프라인 캐시 설정은 `app/build.gradle.kts`의 `testOptions` 참고
- 테스트: `TestaLogicTest`(계산기·백테스트·링크·포맷), `QuoteFetcherTest`(Yahoo chart 일봉 파싱·5·25·75선/손절·3:1 목표 재계산·오류/비주식 거부), `PicksFeedTest`(picks.json 스키마 검증·`asOfBasis` 파싱·캐시 우회 URL·깨진/구버전 거부·시장별 교체·캐시 복원·내장 데이터 복귀·`history`/`track` 파싱·다중 회차 스냅샷·과거 회차 오늘 시세 반영·다중 회차 시세 수집), `MainActivityTest`(레이아웃 비겹침·광고 ID·종목/시장·계산기·체크리스트·백테스트·문의 화면·갱신 버튼 성공/실패/로딩·캐시 우회 갱신·당일 종가 기준일/손절·목표/백테스트 반영·picks.json 교체/깨진 피드 폴백/stale 배지·표시 개수 기본 5/3·5·10·전체 전환/재시작 유지/4개 이하 미채움/다종목 회차 백테스트·한 줄 회차 선택 바/‹› 이동/열린 회차 목록 최신순·선택 반영/20회차 누적에도 높이 고정/최신 회차 기본·빈 최신 회차 안내), `BrandingLocaleTest`(브랜드명 0건·앱/문서/스토어 문구 내 특정 명칭 0건 스캔·인앱 결제 0건·10개 언어 완전성·일본어 テスタ·면책/비공식 문구), `Rule14ShareTest`(문의하기 / 앱 정보 최상단 공유·개발자 앱 버튼 위치·ACTION_SEND/ACTION_VIEW 인텐트와 정확한 URL·ActivityNotFoundException 안전 처리·10개 언어), `ScreenshotRenderTest`(1080×1920 스크린샷 렌더)
- 서명 키와 비밀번호는 저장소에 커밋하지 않습니다(`.gitignore`의 `*.jks`, `keystore.properties`).

## 구조

```
app/src/main/java/com/jootaanim/testanote/
  TestaApp.kt        루트 3단 레이아웃·헤더·탭바·상태
  StocksScreen.kt    종목 탭(+시장 칩·검색)
  BacktestScreen.kt  백테스트 탭(+Canvas 차트)
  PrinciplesScreen.kt 원칙 탭(체크리스트·룰·출처)
  CalculatorScreen.kt 계산기 탭
  ContactScreen.kt   문의하기 / 앱 정보
  AppShare.kt        앱 공유하기(ACTION_SEND) · 개발자의 다른 앱 보기(ACTION_VIEW)
  AppData.kt         10개 시장 실제 데이터·원칙·출처
  TestaCalc.kt       포맷·링크·계산기·백테스트 계산
  TestaStore.kt      SharedPreferences 저장(시장·체크리스트·원금·수동 가격·갱신 시세·picks.json 캐시)
  QuoteFetcher.kt    공개 시세(Yahoo Finance chart JSON) 조회·파싱 + 5·25·75선/손절·목표 재계산(실패 시 null)
  PicksFeed.kt       picks.json 스키마 검증·파싱(PicksFeedParser) + GitHub Pages 조회(PicksFetcher)
  AdBanner.kt        AdMob 배너 슬롯
  Theme.kt / Ui.kt   팔레트·공용 UI
.github/workflows/scan.yml   매일 07:00 KST 자동 종목 스캔 → docs/picks.json 커밋·푸시(tools/scan.py · tools/universe.json)
app/src/main/res/values*/strings.xml   10개 언어 (tools/gen_strings.py)
docs/                GitHub Pages (index · contact · privacy-policy · picks.json)
tools/               gen_strings.py · gen_assets.py · gen_feature.py · playstore_listings_10lang.py
```

## 산출물

- 스토어 자료: `downloads/testa-note-store-v1.0.2/` (`icon-512.png`, `feature-graphic-1024x500.png`, `screenshots/`, `playstore_listings_10lang.json/.md`, `NOTES.md`)
- 키스토어(로컬 전용): `downloads/testa-note-keystore/` (`testa-note-upload.jks`, `keystore.properties`, `upload_certificate.pem`, `README.txt`)

## 고지

⚠️ 투자 주의 · 참고용으로만 활용해 주세요. 투자 판단과 책임은 본인에게 있습니다.
※ 본 앱은 테스타 본인 및 공식 제휴 앱이 아닌, 공개된 매매 원칙을 정리한 비공식 학습·기록 도구입니다.
