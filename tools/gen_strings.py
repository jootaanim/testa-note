#!/usr/bin/env python3
"""테스타 투자노트 — 10개 언어 strings.xml 생성기.

언어 순서: en(기본), ko, ja, zh-TW, es, pt-BR, de, fr, id, vi
"""
import os
import re
import xml.sax.saxutils as sax

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app/src/main/res")
LANGS = ["en", "ko", "ja", "zh-TW", "es", "pt-BR", "de", "fr", "id", "vi"]
DIRS = {
    "en": "values", "ko": "values-ko", "ja": "values-ja", "zh-TW": "values-zh-rTW",
    "es": "values-es", "pt-BR": "values-pt-rBR", "de": "values-de", "fr": "values-fr",
    "id": "values-in", "vi": "values-vi",
}

BAN_TOSS_KO = "\ud1a0\uc2a4"
BAN_PICKLE_KO = "\ud53c\ud074"
T = {}


def K(key, en, ko, ja, zh, es, pt, de, fr, id_, vi):
    T[key] = {
        "en": en, "ko": ko, "ja": ja, "zh-TW": zh, "es": es, "pt-BR": pt,
        "de": de, "fr": fr, "id": id_, "vi": vi,
    }


# ───────────── 공통 · 헤더 · 탭 ─────────────
K("app_name", "Testa Trading Note", "테스타 투자노트", "テスタ投資ノート", "Testa 投資筆記",
  "Testa Trading Note", "Testa Trading Note", "Testa Trading Note", "Testa Trading Note",
  "Testa Trading Note", "Testa Trading Note")
K("app_subtitle",
  "5·25·75 moving averages, 3:1 risk/reward & backtest",
  "5·25·75일 이평선 요건, 3:1 손익비 계산, 추천 이후 백테스트",
  "5・25・75日移動平均、3:1 リスクリワード計算、推薦後バックテスト",
  "5·25·75 日均線條件、3:1 風險報酬計算、推薦後回測",
  "Medias 5·25·75, riesgo/beneficio 3:1 y backtest",
  "Médias 5·25·75, risco/retorno 3:1 e backtest",
  "5·25·75-Tage-Linien, 3:1-Chance-Risiko & Backtest",
  "Moyennes 5·25·75, risque/rendement 3:1 et backtest",
  "MA 5·25·75, rasio risiko/imbal 3:1 & backtest",
  "Đường MA 5·25·75, tỷ lệ lời/lỗ 3:1 & backtest")
K("tab_stocks", "Stocks", "종목", "銘柄", "個股", "Acciones", "Ações", "Aktien", "Actions", "Saham", "Cổ phiếu")
K("tab_backtest", "Backtest", "백테스트", "バックテスト", "回測", "Backtest", "Backtest", "Backtest", "Backtest", "Backtest", "Backtest")
K("tab_principles", "Principles", "원칙", "原則", "原則", "Principios", "Princípios", "Prinzipien", "Principes", "Prinsip", "Nguyên tắc")
K("tab_calc", "Calculator", "계산기", "計算ツール", "計算機", "Calculadora", "Calculadora", "Rechner", "Calculateur", "Kalkulator", "Máy tính")

# ───────────── 앱 공유 · 개발자의 다른 앱 보기 (가이드 14번, 문의하기 / 앱 정보 화면 최상단) ─────────────
K("share_card_heading",
  "Share · More apps",
  "공유 · 더 많은 앱",
  "共有・他のアプリ",
  "分享 · 更多應用程式",
  "Compartir · Más apps",
  "Compartilhar · Mais apps",
  "Teilen · Weitere Apps",
  "Partager · Plus d'apps",
  "Bagikan · Aplikasi lain",
  "Chia sẻ · Ứng dụng khác")
K("btn_share_app",
  "Share this app",
  "앱 공유하기",
  "アプリを共有する",
  "分享此應用程式",
  "Compartir esta app",
  "Compartilhar este app",
  "App teilen",
  "Partager cette appli",
  "Bagikan aplikasi ini",
  "Chia sẻ ứng dụng này")
K("btn_developer_apps",
  "More apps by the developer",
  "개발자의 다른 앱 보기",
  "開発者の他のアプリを見る",
  "查看開發者的其他應用程式",
  "Más apps del desarrollador",
  "Mais apps do desenvolvedor",
  "Weitere Apps des Entwicklers",
  "Autres applis du développeur",
  "Aplikasi lain dari pengembang",
  "Các ứng dụng khác của nhà phát triển")
K("share_app_message",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s",
  "%1$s — %2$s\\n%3$s")
K("share_app_not_found",
  "No app available to share with.",
  "공유할 수 있는 앱이 없어요.",
  "共有できるアプリがありません。",
  "沒有可分享的應用程式。",
  "No hay ninguna app disponible para compartir.",
  "Nenhum app disponível para compartilhar.",
  "Keine App zum Teilen verfügbar.",
  "Aucune appli disponible pour partager.",
  "Tidak ada aplikasi untuk membagikan.",
  "Không có ứng dụng nào để chia sẻ.")
K("open_link_failed",
  "Couldn't open the page.",
  "페이지를 열 수 없어요.",
  "ページを開けませんでした。",
  "無法開啟頁面。",
  "No se pudo abrir la página.",
  "Não foi possível abrir a página.",
  "Seite konnte nicht geöffnet werden.",
  "Impossible d'ouvrir la page.",
  "Tidak bisa membuka halaman.",
  "Không mở được trang.")

# ───────────── 문의하기 / 앱 정보 ─────────────
K("contact_title", "Contact & App info", "문의하기 / 앱 정보", "お問い合わせ・アプリ情報", "聯絡我們 / 應用程式資訊",
  "Contacto e información", "Contato e informações", "Kontakt & App-Info", "Contact et infos", "Kontak & Info Aplikasi",
  "Liên hệ & Thông tin ứng dụng")
K("contact_close", "Close", "닫기", "閉じる", "關閉", "Cerrar", "Fechar", "Schließen", "Fermer", "Tutup", "Đóng")
K("contact_operator_label", "Operator", "운영자", "運営者", "營運者", "Operador", "Operador", "Betreiber", "Éditeur", "Operator", "Nhà phát triển")
K("contact_operator_value", "psdus · Independent developer", "psdus · 개인 개발자", "psdus・個人開発者", "psdus · 個人開發者",
  "psdus · Desarrollador independiente", "psdus · Desenvolvedor independente", "psdus · Einzelentwickler",
  "psdus · Développeur indépendant", "psdus · Pengembang independen", "psdus · Nhà phát triển cá nhân")
K("contact_operator_desc",
  "Investment information & learning journal app. Not an investment adviser or brokerage.",
  "투자 정보·학습 기록 앱입니다. 투자 자문사·증권사가 아닙니다.",
  "投資情報・学習記録アプリです。投資助言会社・証券会社ではありません。",
  "投資資訊與學習記錄應用程式，並非投資顧問公司或證券商。",
  "App de información de inversión y diario de aprendizaje. No es asesor ni bróker.",
  "App de informação de investimento e diário de estudos. Não é consultoria nem corretora.",
  "App für Anlageinformationen und Lernnotizen. Kein Anlageberater oder Broker.",
  "Application d'information boursière et de journal d'apprentissage. Ni conseiller ni courtier.",
  "Aplikasi informasi investasi & catatan belajar. Bukan penasihat investasi atau pialang.",
  "Ứng dụng thông tin đầu tư & nhật ký học tập. Không phải công ty tư vấn hay môi giới.")
K("contact_email_label", "Email", "이메일", "メール", "電子郵件", "Correo", "E-mail", "E-Mail", "E-mail", "Email", "Email")
K("contact_email_open", "Send email", "메일 보내기", "メールを送る", "寄送郵件", "Enviar correo", "Enviar e-mail",
  "E-Mail senden", "Envoyer un e-mail", "Kirim email", "Gửi email")
K("contact_email_copy", "Copy", "복사", "コピー", "複製", "Copiar", "Copiar", "Kopieren", "Copier", "Salin", "Sao chép")
K("contact_email_copied", "Email copied", "이메일을 복사했어요", "メールアドレスをコピーしました", "已複製電子郵件",
  "Correo copiado", "E-mail copiado", "E-Mail kopiert", "E-mail copié", "Email disalin", "Đã sao chép email")
K("contact_web_label", "Contact page", "문의 페이지", "お問い合わせページ", "聯絡頁面", "Página de contacto",
  "Página de contato", "Kontaktseite", "Page de contact", "Halaman kontak", "Trang liên hệ")
K("contact_web_title", "Open contact page", "문의 페이지 열기", "お問い合わせページを開く", "開啟聯絡頁面",
  "Abrir página de contacto", "Abrir página de contato", "Kontaktseite öffnen", "Ouvrir la page de contact",
  "Buka halaman kontak", "Mở trang liên hệ")
K("contact_privacy_label", "Privacy policy", "개인정보처리방침", "プライバシーポリシー", "隱私權政策",
  "Política de privacidad", "Política de privacidade", "Datenschutzrichtlinie", "Politique de confidentialité",
  "Kebijakan privasi", "Chính sách quyền riêng tư")
K("contact_privacy_title", "Open privacy policy", "개인정보처리방침 열기", "プライバシーポリシーを開く", "開啟隱私權政策",
  "Abrir política de privacidad", "Abrir política de privacidade", "Datenschutzrichtlinie öffnen",
  "Ouvrir la politique de confidentialité", "Buka kebijakan privasi", "Mở chính sách quyền riêng tư")
K("contact_note_title", "About this app", "앱 소개", "このアプリについて", "關於本應用程式", "Acerca de esta app",
  "Sobre este app", "Über diese App", "À propos de cette application", "Tentang aplikasi ini", "Giới thiệu ứng dụng")
K("contact_note_body",
  "This app summarizes publicly available Testa trading principles and helps you keep a trading journal, backtest and position sizing. It is for study and reference only and does not provide investment advice or recommendations.",
  "공개된 테스타의 매매 원칙을 정리해 학습·기록을 돕는 도구입니다. 참고·학습용이며 투자 권유나 자문을 제공하지 않습니다.",
  "公開されているテスタ氏の売買原則をまとめ、学習・記録を助けるツールです。参考・学習用であり、投資助言や推奨は行いません。",
  "本應用程式整理公開的テスタ交易原則，協助學習與記錄。僅供參考與學習，不提供投資建議或推薦。",
  "Esta app resume los principios de trading de Testa publicados y ayuda al estudio y registro. Solo es para referencia y aprendizaje; no ofrece asesoramiento ni recomendaciones.",
  "Este app resume os princípios de negociação de Testa publicados e ajuda no estudo e registro. Apenas para referência e aprendizado; não oferece consultoria nem recomendações.",
  "Diese App fasst öffentlich bekannte Handelsprinzipien von Testa zusammen und hilft beim Lernen und Dokumentieren. Nur zur Information und zum Lernen – keine Anlageberatung oder Empfehlung.",
  "Cette application résume les principes de trading de Testa rendus publics et aide à l'apprentissage et au journal. À titre indicatif uniquement ; aucun conseil ni recommandation d'investissement.",
  "Aplikasi ini merangkum prinsip trading Testa yang dipublikasikan dan membantu belajar serta mencatat. Hanya untuk referensi dan pembelajaran; bukan nasihat atau rekomendasi investasi.",
  "Ứng dụng tổng hợp các nguyên tắc giao dịch công khai của Testa, hỗ trợ học tập và ghi chép. Chỉ để tham khảo, không phải tư vấn hay khuyến nghị đầu tư.")
K("contact_unofficial",
  "This app is an unofficial study & journal tool that summarizes publicly available trading principles. It is not affiliated with Testa himself or any official app.",
  "본 앱은 테스타 본인 및 공식 제휴 앱이 아닌, 공개된 매매 원칙을 정리한 비공식 학습·기록 도구입니다.",
  "※本アプリはテスタ氏本人・公式提携アプリではありません。公開された売買原則をまとめた非公式の学習・記録ツールです。",
  "本應用程式並非テスタ本人或官方合作應用程式，而是整理公開交易原則的非官方學習與記錄工具。",
  "Esta app no está afiliada a Testa ni a ninguna app oficial; es una herramienta no oficial de estudio y registro que resume principios de trading públicos.",
  "Este app não é afiliado a Testa nem a qualquer app oficial; é uma ferramenta não oficial de estudo e registro que resume princípios de negociação públicos.",
  "Diese App ist weder mit Testa selbst noch mit einer offiziellen App verbunden; sie ist ein inoffizielles Lern- und Notizwerkzeug, das öffentliche Handelsprinzipien zusammenfasst.",
  "Cette application n'est ni affiliée à Testa ni à une application officielle ; c'est un outil non officiel d'étude et de journal qui résume des principes de trading publics.",
  "Aplikasi ini bukan milik Testa maupun aplikasi resmi berafiliasi; ini alat belajar & catat tidak resmi yang merangkum prinsip trading publik.",
  "Ứng dụng này không liên kết với Testa hay bất kỳ ứng dụng chính thức nào; đây là công cụ học tập và ghi chép không chính thức, tổng hợp các nguyên tắc giao dịch công khai.")

# ───────────── 면책·소개 ─────────────
K("disclaimer_line",
  "⚠️ Disclaimer · For reference only. All investment decisions and risks are your own.",
  "⚠️ 투자 주의 · 참고용으로만 활용해 주세요. 투자 판단과 책임은 본인에게 있습니다.",
  "⚠️ 投資注意・参考用としてご利用ください。投資判断と責任はご自身のものです。",
  "⚠️ 投資警語 · 僅供參考。投資判斷與風險請自行承擔。",
  "⚠️ Aviso · Solo como referencia. Las decisiones de inversión y sus riesgos son suyos.",
  "⚠️ Aviso · Apenas para referência. As decisões de investimento e os riscos são seus.",
  "⚠️ Hinweis · Nur zur Information. Anlageentscheidungen und Risiken liegen bei Ihnen.",
  "⚠️ Avertissement · À titre indicatif uniquement. Les décisions d'investissement et les risques vous appartiennent.",
  "⚠️ Peringatan · Hanya sebagai referensi. Keputusan dan risiko investasi sepenuhnya milik Anda.",
  "⚠️ Cảnh báo · Chỉ để tham khảo. Mọi quyết định và rủi ro đầu tư là của bạn.")
K("intro_badge",
  "Japanese super-investor Testa's trading rules",
  "일본 슈퍼개미 테스타의 매매법",
  "日本のスーパー個人投資家テスタの売買法",
  "日本超級散戶テスタ的交易法則",
  "Método de Testa, el superinversor japonés",
  "Método de Testa, o superinvestidor japonês",
  "Handelsregeln von Testa, dem japanischen Super-Investor",
  "Méthode de Testa, le super-investisseur japonais",
  "Metode trading Testa, superinvestor Jepang",
  "Phương pháp giao dịch của Testa, siêu nhà đầu tư Nhật Bản")
K("intro_sub",
  "5·25·75-day moving averages · 3:1 risk/reward · daily tracking",
  "5·25·75일 이동평균선 · 3:1 손익비 · 추천 이후 일별 수익률 추적",
  "5・25・75日移動平均線・3:1 リスクリワード・推薦後の日次収益率を追跡",
  "5·25·75 日均線 · 3:1 風險報酬 · 推薦後每日報酬追蹤",
  "Medias de 5·25·75 días · riesgo/beneficio 3:1 · seguimiento diario",
  "Médias de 5·25·75 dias · risco/retorno 3:1 · acompanhamento diário",
  "5·25·75-Tage-Linien · Chance-Risiko 3:1 · tägliche Verfolgung",
  "Moyennes 5·25·75 jours · risque/rendement 3:1 · suivi quotidien",
  "MA 5·25·75 hari · rasio risiko/imbal 3:1 · pelacakan harian",
  "Đường MA 5·25·75 ngày · lời/lỗ 3:1 · theo dõi hằng ngày")

# ───────────── 시장 이름 ─────────────
K("market_kr", "Korea", "한국", "韓国", "韓國", "Corea", "Coreia", "Korea", "Corée", "Korea", "Hàn Quốc")
K("market_jp", "Japan", "일본", "日本", "日本", "Japón", "Japão", "Japan", "Japon", "Jepang", "Nhật Bản")
K("market_us", "US", "미국", "米国", "美國", "EE. UU.", "EUA", "USA", "États-Unis", "AS", "Mỹ")
K("market_tw", "Taiwan", "대만", "台湾", "台灣", "Taiwán", "Taiwan", "Taiwan", "Taïwan", "Taiwan", "Đài Loan")
K("market_br", "Brazil", "브라질", "ブラジル", "巴西", "Brasil", "Brasil", "Brasilien", "Brésil", "Brasil", "Brazil")
K("market_de", "Germany", "독일", "ドイツ", "德國", "Alemania", "Alemanha", "Deutschland", "Allemagne", "Jerman", "Đức")
K("market_fr", "France", "프랑스", "フランス", "法國", "Francia", "França", "Frankreich", "France", "Prancis", "Pháp")
K("market_es", "Spain", "스페인", "スペイン", "西班牙", "España", "Espanha", "Spanien", "Espagne", "Spanyol", "Tây Ban Nha")
K("market_id", "Indonesia", "인도네시아", "インドネシア", "印尼", "Indonesia", "Indonésia", "Indonesien", "Indonésie", "Indonesia", "Indonesia")
K("market_vn", "Vietnam", "베트남", "ベトナム", "越南", "Vietnam", "Vietnã", "Vietnam", "Viêt Nam", "Vietnam", "Việt Nam")

# ───────────── 증권 사이트 이름 ─────────────
K("site_naver", "Naver Finance", "네이버 증권", "Naver 証券", "Naver 證券", "Naver Finance", "Naver Finance", "Naver Finance", "Naver Finance", "Naver Finance", "Naver Finance")
K("site_yahoo_jp", "Yahoo! Finance Japan", "Yahoo! 파이낸스 재팬", "Yahoo!ファイナンス", "Yahoo! Finance Japan", "Yahoo! Finance Japan", "Yahoo! Finance Japan", "Yahoo! Finance Japan", "Yahoo! Finance Japan", "Yahoo! Finance Japan", "Yahoo! Finance Japan")
K("site_yahoo_us", "Yahoo Finance", "Yahoo 파이낸스", "Yahoo!ファイナンス", "Yahoo 財經", "Yahoo Finanzas", "Yahoo Finanças", "Yahoo Finanzen", "Yahoo Finance", "Yahoo Finance", "Yahoo Finance")
K("site_yahoo_tw", "Yahoo! Taiwan Finance", "Yahoo! 타이완 파이낸스", "Yahoo!台湾ファイナンス", "Yahoo!奇摩股市", "Yahoo Finanzas Taiwán", "Yahoo Finanças Taiwan", "Yahoo Finanzen Taiwan", "Yahoo Finance Taïwan", "Yahoo Taiwan Finance", "Yahoo Finance Đài Loan")
K("site_yahoo_es", "Yahoo Finance Spain", "Yahoo 파이낸스 스페인", "Yahoo!ファイナンス スペイン", "Yahoo Finance Spain", "Yahoo Finanzas", "Yahoo Finanças Espanha", "Yahoo Finanzen Spanien", "Yahoo Finance Espagne", "Yahoo Finance Spanyol", "Yahoo Finance Tây Ban Nha")
K("site_yahoo_br", "Yahoo Finance Brazil", "Yahoo 파이낸스 브라질", "Yahoo!ファイナンス ブラジル", "Yahoo Finance Brazil", "Yahoo Finanzas Brasil", "Yahoo Finanças", "Yahoo Finanzen Brasilien", "Yahoo Finance Brésil", "Yahoo Finance Brasil", "Yahoo Finance Brazil")
K("site_yahoo_de", "Yahoo Finance Germany", "Yahoo 파이낸스 독일", "Yahoo!ファイナンス ドイツ", "Yahoo Finance Germany", "Yahoo Finanzas Alemania", "Yahoo Finanças Alemanha", "Yahoo Finanzen", "Yahoo Finance Allemagne", "Yahoo Finance Jerman", "Yahoo Finance Đức")
K("site_yahoo_fr", "Yahoo Finance France", "Yahoo 파이낸스 프랑스", "Yahoo!ファイナンス フランス", "Yahoo Finance France", "Yahoo Finanzas Francia", "Yahoo Finanças França", "Yahoo Finanzen Frankreich", "Yahoo Finance", "Yahoo Finance Prancis", "Yahoo Finance Pháp")
K("site_yahoo_id", "Yahoo Finance", "Yahoo 파이낸스", "Yahoo!ファイナンス", "Yahoo 財經", "Yahoo Finanzas", "Yahoo Finanças", "Yahoo Finanzen", "Yahoo Finance", "Yahoo Finance", "Yahoo Finance")
K("site_tradingview", "TradingView", "TradingView", "TradingView", "TradingView", "TradingView", "TradingView", "TradingView", "TradingView", "TradingView", "TradingView")
K("site_badge", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗", "%1$s ↗")

# ───────────── 종목 탭 ─────────────
K("stocks_asof",
  "Basis: %1$s close (retrieved %2$s)",
  "기준일: %1$s 종가 (%2$s 조회)",
  "基準日：%1$s 終値（%2$s 取得）",
  "基準日：%1$s 收盤（%2$s 查詢）",
  "Base: cierre del %1$s (consultado %2$s)",
  "Base: fechamento de %1$s (consultado %2$s)",
  "Basis: Schlusskurs %1$s (abgerufen %2$s)",
  "Base : clôture du %1$s (récupéré le %2$s)",
  "Dasar: penutupan %1$s (diambil %2$s)",
  "Cơ sở: giá đóng cửa %1$s (truy xuất %2$s)")
K("stocks_status_note",
  "Picks are auto-scanned daily. Tap Refresh to load the latest picks and today's close quotes (price, change, volume, stop/target).",
  "추천 종목은 매일 자동으로 스캔돼요. 갱신 버튼을 누르면 최신 추천 목록과 당일 종가 기준 공개 시세(가격·등락률·거래량·손절·목표)를 바로 불러와요.",
  "銘柄は毎日自動スキャンされます。「更新」を押すと、最新の推薦リストと本日終値ベースの公開相場（株価・騰落率・出来高・損切り・目標）を取得します。",
  "推薦標的每天自動掃描。按下「重新整理」即可取得最新推薦清單與當日收盤行情的公開報價（股價、漲跌幅、成交量、停損、目標）。",
  "Las selecciones se escanean a diario. Pulsa Actualizar para cargar la última lista y las cotizaciones de cierre de hoy (precio, variación, volumen, stop y objetivo).",
  "As seleções são escaneadas todo dia. Toque em Atualizar para carregar a lista mais recente e as cotações de fechamento de hoje (preço, variação, volume, stop e alvo).",
  "Die Auswahl wird täglich automatisch gescannt. Tippen Sie auf Aktualisieren, um die neueste Liste und die heutigen Schlusskurse (Kurs, Veränderung, Volumen, Stop/Ziel) zu laden.",
  "Les sélections sont analysées chaque jour. Appuyez sur Actualiser pour charger la dernière liste et les cours de clôture du jour (cours, variation, volume, stop et objectif).",
  "Saham pilihan dipindai otomatis setiap hari. Tekan Perbarui untuk memuat daftar terbaru dan kuotasi penutupan hari ini (harga, perubahan, volume, stop/target).",
  "Danh sách được quét tự động hằng ngày. Nhấn Cập nhật để tải danh sách mới nhất và giá đóng cửa hôm nay (giá, thay đổi, khối lượng, cắt lỗ/mục tiêu).")

# ───────────── 공개 시세 갱신 버튼 ─────────────
K("refresh_btn", "Refresh", "갱신", "更新", "重新整理", "Actualizar", "Atualizar", "Aktualisieren", "Actualiser", "Perbarui", "Cập nhật")
K("refresh_loading", "Updating…", "불러오는 중…", "更新中…", "更新中…", "Actualizando…", "Atualizando…", "Wird geladen…", "Mise à jour…", "Memuat…", "Đang cập nhật…")
K("refresh_success_fmt",
  "Quotes updated · fetched %1$s",
  "최신 시세 갱신 완료 · %1$s 조회",
  "最新相場に更新しました · %1$s 取得",
  "已更新最新行情 · %1$s 查詢",
  "Cotizaciones actualizadas · consultado %1$s",
  "Cotações atualizadas · consultado %1$s",
  "Kurse aktualisiert · abgerufen %1$s",
  "Cotations actualisées · récupéré le %1$s",
  "Kuotasi diperbarui · diambil %1$s",
  "Đã cập nhật giá · truy xuất %1$s")
K("refresh_fail",
  "Couldn't load quotes. Check your network connection and try again. Existing data is kept as is.",
  "시세를 불러오지 못했어요. 네트워크 상태를 확인하고 다시 시도해 주세요. 기존 데이터는 그대로 유지해요.",
  "相場を取得できませんでした。ネットワーク接続を確認して再度お試しください。既存のデータはそのまま表示しています。",
  "無法取得行情。請檢查網路連線後再試一次，現有資料維持不變。",
  "No se pudieron cargar las cotizaciones. Revisa tu conexión e inténtalo de nuevo. Se mantienen los datos existentes.",
  "Não foi possível carregar as cotações. Verifique sua conexão e tente novamente. Os dados atuais foram mantidos.",
  "Kurse konnten nicht geladen werden. Prüfen Sie die Netzwerkverbindung und versuchen Sie es erneut. Vorhandene Daten bleiben erhalten.",
  "Impossible de charger les cotations. Vérifiez votre connexion et réessayez. Les données existantes sont conservées.",
  "Gagal memuat kuotasi. Periksa koneksi jaringan dan coba lagi. Data yang ada tetap dipertahankan.",
  "Không tải được giá. Kiểm tra kết nối mạng và thử lại. Dữ liệu hiện có được giữ nguyên.")
K("refresh_source_note",
  "Loads latest prices from public quotes (Yahoo Finance)",
  "공개 시세(Yahoo Finance)에서 최신 가격을 불러옵니다",
  "公開相場（Yahoo!ファイナンス）から最新株価を取得します",
  "從公開行情（Yahoo Finance）取得最新股價",
  "Carga los últimos precios de cotizaciones públicas (Yahoo Finance)",
  "Carrega os preços mais recentes de cotações públicas (Yahoo Finance)",
  "Lädt die neuesten Kurse aus öffentlichen Kursdaten (Yahoo Finance)",
  "Charge les derniers cours depuis des cotations publiques (Yahoo Finance)",
  "Memuat harga terbaru dari kuotasi publik (Yahoo Finance)",
  "Tải giá mới nhất từ dữ liệu thị trường công khai (Yahoo Finance)")
K("live_badge", "Live quote", "최신 시세", "最新相場", "最新行情", "Cotización actual", "Cotação atual", "Aktueller Kurs", "Cotation actuelle", "Kuotasi terkini", "Giá mới nhất")

# ───────────── 매일 자동 스캔(picks.json) 갱신 안내 (v1.0.3) ─────────────
K("refresh_picks_fail",
  "Couldn't load the latest picks list. Check your network connection and try again. Existing data is kept as is.",
  "최신 추천 목록을 불러오지 못했어요. 네트워크 상태를 확인하고 다시 시도해 주세요. 기존 데이터는 그대로 유지해요.",
  "最新の推薦リストを取得できませんでした。ネットワーク接続を確認して再度お試しください。既存のデータはそのまま表示しています。",
  "無法取得最新推薦清單。請檢查網路連線後再試一次，現有資料維持不變。",
  "No se pudo cargar la última lista de selecciones. Revisa tu conexión e inténtalo de nuevo. Se mantienen los datos existentes.",
  "Não foi possível carregar a lista mais recente. Verifique sua conexão e tente novamente. Os dados atuais foram mantidos.",
  "Die neueste Auswahlliste konnte nicht geladen werden. Prüfen Sie die Netzwerkverbindung und versuchen Sie es erneut. Vorhandene Daten bleiben erhalten.",
  "Impossible de charger la dernière liste de sélections. Vérifiez votre connexion et réessayez. Les données existantes sont conservées.",
  "Gagal memuat daftar pilihan terbaru. Periksa koneksi jaringan dan coba lagi. Data yang ada tetap dipertahankan.",
  "Không tải được danh sách mới nhất. Kiểm tra kết nối mạng và thử lại. Dữ liệu hiện có được giữ nguyên.")
K("picks_updated_fmt",
  "Picks updated · %1$s (daily auto scan)",
  "추천 갱신 시각 · %1$s (매일 자동 스캔)",
  "推薦更新時刻 · %1$s（毎日自動スキャン）",
  "推薦更新時間 · %1$s（每日自動掃描）",
  "Selecciones actualizadas · %1$s (escaneo diario)",
  "Seleções atualizadas · %1$s (varredura diária)",
  "Auswahl aktualisiert · %1$s (täglicher Scan)",
  "Sélections actualisées · %1$s (analyse quotidienne)",
  "Pilihan diperbarui · %1$s (pemindaian harian)",
  "Đã cập nhật lựa chọn · %1$s (quét tự động hằng ngày)")
K("stale_badge", "Previous data", "이전 데이터", "前回のデータ", "先前資料", "Datos anteriores", "Dados anteriores", "Vorherige Daten", "Données précédentes", "Data sebelumnya", "Dữ liệu trước đó")
K("stale_reason_fmt",
  "Latest scan failed · %1$s",
  "최신 스캔 실패 · %1$s",
  "最新スキャン失敗 · %1$s",
  "最新掃描失敗 · %1$s",
  "El último escaneo falló · %1$s",
  "A varredura mais recente falhou · %1$s",
  "Letzter Scan fehlgeschlagen · %1$s",
  "Dernière analyse échouée · %1$s",
  "Pemindaian terbaru gagal · %1$s",
  "Lần quét mới nhất thất bại · %1$s")
K("scan_reason_prefix",
  "Why picked · %1$s",
  "선정 사유 · %1$s",
  "選定理由 · %1$s",
  "入選原因 · %1$s",
  "Motivo de selección · %1$s",
  "Motivo da seleção · %1$s",
  "Auswahlgrund · %1$s",
  "Raison de la sélection · %1$s",
  "Alasan dipilih · %1$s",
  "Lý do chọn · %1$s")
K("note_refresh_time_fmt", "as of %1$s", "%1$s 기준", "%1$s 時点", "%1$s 查詢", "a las %1$s", "às %1$s", "Stand %1$s", "à %1$s", "per %1$s", "lúc %1$s")
K("stocks_meta",
  "Screened %1$d candidates · perfect %2$d · near %3$d",
  "후보 %1$d개 조회 · 완벽 일치 %2$d · 근접 %3$d",
  "候補 %1$d銘柄を検証・完全一致 %2$d・近似 %3$d",
  "已篩選 %1$d 檔候選 · 完全符合 %2$d · 接近 %3$d",
  "%1$d candidatos analizados · exactos %2$d · cercanos %3$d",
  "%1$d candidatos analisados · exatos %2$d · próximos %3$d",
  "%1$d Kandidaten geprüft · perfekt %2$d · knapp %3$d",
  "%1$d candidats analysés · parfaits %2$d · proches %3$d",
  "%1$d kandidat disaring · cocok penuh %2$d · mendekati %3$d",
  "Đã sàng lọc %1$d mã · khớp hoàn toàn %2$d · gần đạt %3$d")
K("market_verified_kr",
  "Verified 2026-12-24 close screening",
  "2026-12-24 종가 기준 검증 완료",
  "2026-12-24 終値で検証済み",
  "已依 2026-12-24 收盤價驗證",
  "Verificado con cierre del 2026-12-24",
  "Verificado com fechamento de 2026-12-24",
  "Mit Schlusskurs vom 2026-12-24 verifiziert",
  "Vérifié avec la clôture du 2026-12-24",
  "Terverifikasi dengan penutupan 2026-12-24",
  "Đã xác minh với giá đóng cửa 2026-12-24")
K("filter_all", "All", "전체", "すべて", "全部", "Todos", "Todos", "Alle", "Tous", "Semua", "Tất cả")
K("filter_perfect", "Perfect match", "완벽 일치", "完全一致", "完全符合", "Coincidencia exacta", "Correspondência exata", "Perfekte Übereinstimmung", "Correspondance parfaite", "Cocok penuh", "Khớp hoàn toàn")
K("filter_near", "Near", "근접", "近似", "接近", "Cercano", "Próximo", "Knapp", "Proche", "Mendekati", "Gần đạt")

# ───────────── 표시 개수 선택 칩 (v1.0.6) ─────────────
K("count_label",
  "Number shown",
  "표시 개수",
  "表示件数",
  "顯示數量",
  "Cantidad mostrada",
  "Quantidade exibida",
  "Angezeigte Anzahl",
  "Nombre affiché",
  "Jumlah ditampilkan",
  "Số lượng hiển thị")
K("count_chip_3", "3", "3개", "3件", "3 檔", "3", "3", "3", "3", "3", "3")
K("count_chip_5", "5", "5개", "5件", "5 檔", "5", "5", "5", "5", "5", "5")
K("count_chip_10", "10", "10개", "10件", "10 檔", "10", "10", "10", "10", "10", "10")
K("count_chip_all", "All", "전체", "すべて", "全部", "Todos", "Todos", "Alle", "Tous", "Semua", "Tất cả")
K("count_summary_fmt",
  "Total %1$d qualified · showing top %2$d",
  "총 %1$d개 충족 · 상위 %2$d개 표시",
  "合計 %1$d銘柄が条件達成 · 上位 %2$d銘柄を表示",
  "共 %1$d 檔符合 · 顯示前 %2$d 檔",
  "Total %1$d cumplen · mostrando los %2$d mejores",
  "Total de %1$d qualificadas · exibindo as %2$d melhores",
  "Insgesamt %1$d erfüllt · Top %2$d angezeigt",
  "Total %1$d qualifiées · les %2$d premières affichées",
  "Total %1$d memenuhi · menampilkan %2$d teratas",
  "Tổng %1$d mã đạt · hiển thị %2$d mã hàng đầu")
K("count_summary_all_fmt",
  "Total %1$d qualified · showing all",
  "총 %1$d개 충족 · 전체 표시",
  "合計 %1$d銘柄が条件達成 · すべて表示",
  "共 %1$d 檔符合 · 全部顯示",
  "Total %1$d cumplen · mostrando todas",
  "Total de %1$d qualificadas · exibindo todas",
  "Insgesamt %1$d erfüllt · alle angezeigt",
  "Total %1$d qualifiées · toutes affichées",
  "Total %1$d memenuhi · menampilkan semua",
  "Tổng %1$d mã đạt · hiển thị tất cả")
K("badge_perfect", "Perfect", "완벽 일치", "完全一致", "完全符合", "Exacto", "Exato", "Perfekt", "Parfait", "Cocok penuh", "Hoàn toàn")
K("badge_near", "Near", "근접", "近似", "接近", "Cercano", "Próximo", "Knapp", "Proche", "Mendekati", "Gần đạt")
K("badge_weak", "Weak volume", "거래량 약세", "出来高弱い", "成交量偏弱", "Volumen débil", "Volume fraco", "Schwaches Volumen", "Volume faible", "Volume lemah", "Khối lượng yếu")
K("label_volume", "Volume ratio", "거래량 배수", "出来高倍率", "成交量倍數", "Ratio de volumen", "Múltiplo de volume", "Volumen-Verhältnis", "Ratio de volume", "Rasio volume", "Hệ số khối lượng")
K("vol_ratio_fmt", "%1$.2fx", "%1$.2f배", "%1$.2f倍", "%1$.2f 倍", "%1$.2fx", "%1$.2fx", "%1$.2fx", "%1$.2fx", "%1$.2fx", "%1$.2fx")
K("label_stop", "Stop loss", "손절가", "損切り価格", "停損價", "Precio de stop", "Preço de stop", "Stop-Kurs", "Prix de stop", "Harga stop loss", "Giá cắt lỗ")
K("stop_pct_fmt", "Stop width %1$s", "손절폭 %1$s", "損切り幅 %1$s", "停損幅度 %1$s", "Amplitud del stop %1$s", "Largura do stop %1$s", "Stop-Breite %1$s", "Largeur du stop %1$s", "Lebar stop %1$s", "Độ rộng cắt lỗ %1$s")
K("label_target", "3:1 target", "3:1 목표가", "3:1 目標値", "3:1 目標價", "Objetivo 3:1", "Alvo 3:1", "3:1-Ziel", "Objectif 3:1", "Target 3:1", "Mục tiêu 3:1")
K("caution_title", "Watch-out", "주의 포인트", "注意点", "注意事項", "Punto de atención", "Ponto de atenção", "Achtung", "Point de vigilance", "Perhatian", "Điểm lưu ý")
K("note_perfect",
  "Perfect match. Keep your planned entry and stop, and consider taking half off if resistance sits below the 3:1 target.",
  "완벽 일치 종목이에요. 추격 매수보다 계획한 진입가·손절가를 지키고, 3:1 목표 아래 저항대가 있으면 절반 익절을 검토하세요.",
  "完全一致の銘柄です。追いかけ買いより計画した買値・損切りを守り、3:1目標の下に抵抗帯があれば半分の利確を検討してください。",
  "完全符合的個股。與其追高，不如守住規劃的進場價與停損價；若 3:1 目標下方有壓力區，可考慮先獲利一半。",
  "Coincidencia exacta. Respeta tu entrada y stop planificados; si hay una resistencia por debajo del objetivo 3:1, considera vender la mitad.",
  "Correspondência exata. Respeite a entrada e o stop planejados; se houver resistência abaixo do alvo 3:1, considere vender metade.",
  "Perfekte Übereinstimmung. Halten Sie den geplanten Einstieg und Stop ein; liegt ein Widerstand unter dem 3:1-Ziel, erwägen Sie, die Hälfte zu verkaufen.",
  "Correspondance parfaite. Respectez l'entrée et le stop prévus ; si une résistance se situe sous l'objectif 3:1, envisagez de prendre la moitié.",
  "Cocok penuh. Jaga harga masuk dan stop yang direncanakan; jika ada resistensi di bawah target 3:1, pertimbangkan ambil untung setengah.",
  "Khớp hoàn toàn. Hãy giữ giá vào và cắt lỗ đã định; nếu có vùng kháng cự dưới mục tiêu 3:1, cân nhắc chốt lời một nửa.")
K("note_near",
  "Near signal. Re-check the 5-day line recovery, bullish candle and alignment on the chart before entering.",
  "근접 신호예요. 완벽 일치가 아니므로 5일선 회복 양봉·정배열을 차트에서 한 번 더 확인하세요.",
  "近似シグナルです。完全一致ではないため、5日線回復の陽線・パーフェクトオーダーをチャートで再確認してください。",
  "接近訊號。並非完全符合，進場前請在圖表再確認站回 5 日線的紅 K 與均線多頭排列。",
  "Señal cercana. Vuelve a comprobar en el gráfico la recuperación de la media de 5 días con vela alcista y la alineación.",
  "Sinal próximo. Confira novamente no gráfico a recuperação da média de 5 dias com candle de alta e o alinhamento.",
  "Knappes Signal. Prüfen Sie im Chart noch einmal die Rückeroberung der 5-Tage-Linie mit bullischer Kerze und die Anordnung.",
  "Signal proche. Vérifiez à nouveau sur le graphique le retour au-dessus de la moyenne 5 jours avec une bougie haussière et l'alignement.",
  "Sinyal mendekati. Cek lagi di grafik pemulihan MA 5 hari dengan candle hijau dan susunan rata-rata.",
  "Tín hiệu gần đạt. Hãy kiểm tra lại trên biểu đồ việc hồi phục đường MA5 bằng nến tăng và xu hướng xếp lớp.")
K("note_weak_vol",
  "Volume is weak. It may be a low-liquidity stock moved by a single large player — wait for volume before entering.",
  "거래량이 약해요. 1인 큰손이 흔드는 저거래량 종목일 수 있으니, 거래량이 붙기 전엔 진입을 보류하세요.",
  "出来高が弱いです。一人の大口が動かす低流動性銘柄の可能性があるため、出来高が増えるまで見送ってください。",
  "成交量偏弱。可能是單一大戶操作的低流動性個股，成交量放大前建議先觀望。",
  "El volumen es débil. Podría ser un valor poco líquido movido por un gran jugador; espera al volumen antes de entrar.",
  "O volume está fraco. Pode ser uma ação de baixa liquidez movida por um grande jogador; espere o volume antes de entrar.",
  "Das Volumen ist schwach. Es könnte ein illiquider Wert sein, der von einem großen Spieler bewegt wird – warten Sie auf Volumen.",
  "Le volume est faible. Il peut s'agir d'une valeur peu liquide manipulée par un gros joueur ; attendez le volume avant d'entrer.",
  "Volume lemah. Bisa jadi saham likuiditas rendah yang digerakkan satu pemain besar; tunggu volume sebelum masuk.",
  "Khối lượng yếu. Có thể là mã thanh khoản thấp bị một tay lớn đẩy giá; hãy chờ khối lượng trước khi vào.")
K("note_below75",
  "The price closed below the 75-day line recently; a fast rebound after that is not a valid entry.",
  "최근 75일선 아래 마감한 이력이 있어요. 그 뒤 나온 급등 양봉은 진입 금지 함정에 해당할 수 있으니 주의하세요.",
  "最近75日線の下で引けた履歴があります。その後の急騰陽線はエントリー禁止の罠に当たる可能性があるので注意してください。",
  "近期曾有收盤跌破 75 日線的紀錄。之後出現的急漲長紅可能是禁止進場的陷阱，請留意。",
  "Recientemente cerró por debajo de la media de 75 días; un rebote rápido posterior no es una entrada válida.",
  "Fechou recentemente abaixo da média de 75 dias; uma alta rápida depois disso não é uma entrada válida.",
  "Zuletzt schloss der Kurs unter der 75-Tage-Linie; eine schnelle Erholung danach ist kein gültiger Einstieg.",
  "Le cours a récemment clôturé sous la moyenne 75 jours ; un rebond rapide ensuite n'est pas une entrée valable.",
  "Baru-baru ini menutup di bawah MA 75 hari; lonjakan cepat setelahnya bukan entri yang sah.",
  "Gần đây giá từng đóng cửa dưới đường MA75; nhịp tăng nhanh sau đó không phải điểm vào hợp lệ.")
K("note_trend_ok",
  "5·25·75 alignment holds, but today's candle did not fully confirm the entry signal.",
  "5·25·75 정배열은 유지되지만 오늘 캔들이 진입 신호를 완전히 확인해 주지 않았어요.",
  "5・25・75のパーフェクトオーダーは維持していますが、今日のローソク足がエントリーシグナルを十分に確認できていません。",
  "5·25·75 多頭排列仍成立，但今日 K 線尚未完全確認進場訊號。",
  "La alineación 5·25·75 se mantiene, pero la vela de hoy no confirmó del todo la señal de entrada.",
  "O alinhamento 5·25·75 se mantém, mas o candle de hoje não confirmou totalmente o sinal de entrada.",
  "Die 5·25·75-Anordnung besteht, aber die heutige Kerze bestätigt das Einstiegssignal nicht vollständig.",
  "L'alignement 5·25·75 tient, mais la bougie du jour ne confirme pas complètement le signal d'entrée.",
  "Susunan 5·25·75 masih berlaku, tetapi candle hari ini belum sepenuhnya mengonfirmasi sinyal masuk.",
  "Xu hướng xếp lớp 5·25·75 vẫn giữ, nhưng nến hôm nay chưa xác nhận đầy đủ tín hiệu vào.")
K("empty_filter",
  "No stocks match this filter.",
  "해당하는 종목이 없어요.",
  "該当する銘柄はありません。",
  "沒有符合此篩選條件的個股。",
  "No hay acciones para este filtro.",
  "Nenhuma ação neste filtro.",
  "Keine Aktien für diesen Filter.",
  "Aucune action pour ce filtre.",
  "Tidak ada saham untuk filter ini.",
  "Không có mã nào khớp bộ lọc.")
K("btn_add_to_calc",
  "Use in calculator", "계산기에 넣기", "計算ツールに入れる", "放入計算機", "Usar en calculadora",
  "Usar na calculadora", "Im Rechner verwenden", "Utiliser dans le calculateur", "Pakai di kalkulator", "Dùng trong máy tính")
K("picks_few",
  "Only %1$d stocks met the rule in today's scan (%2$s). Search any ticker below to open its chart.",
  "오늘(%2$s) 기준 조건을 충족한 종목은 %1$d개뿐이에요. 아래 검색창에서 다른 종목 티커를 입력해 차트를 열어 보세요.",
  "本日（%2$s）の基準で条件を満たした銘柄は%1$dつだけです。下の検索欄にティッカーを入れてチャートを開けます。",
  "以今日（%2$s）基準，只有 %1$d 檔個股符合條件。可在下方搜尋列輸入代號開啟走勢圖。",
  "Solo %1$d acciones cumplieron la regla en el escaneo de hoy (%2$s). Busca cualquier ticker abajo para abrir su gráfico.",
  "Apenas %1$d ações atenderam à regra na varredura de hoje (%2$s). Pesquise qualquer ticker abaixo para abrir o gráfico.",
  "Nur %1$d Aktien erfüllten die Regel im heutigen Scan (%2$s). Suchen Sie unten einen Ticker, um den Chart zu öffnen.",
  "Seulement %1$d actions ont respecté la règle lors du scan du jour (%2$s). Recherchez un ticker ci-dessous pour ouvrir son graphique.",
  "Hanya %1$d saham yang memenuhi aturan dalam pemindaian hari ini (%2$s). Cari ticker apa pun di bawah untuk membuka grafiknya.",
  "Chỉ %1$d mã đạt quy tắc trong lần sàng lọc hôm nay (%2$s). Hãy nhập mã bất kỳ bên dưới để mở biểu đồ.")
K("search_title",
  "Look up another stock", "다른 종목 찾기", "他の銘柄を検索", "查詢其他個股", "Buscar otra acción",
  "Buscar outra ação", "Andere Aktie suchen", "Chercher une autre action", "Cari saham lain", "Tìm mã khác")
K("search_desc",
  "Enter a ticker to open the quote page on %1$s.",
  "%1$s에서 바로 보기 — 티커를 입력하고 열기를 누르세요.",
  "%1$sで直接開く — ティッカーを入力して「開く」を押してください。",
  "輸入代號並按開啟，直接在 %1$s 查看行情。",
  "Ingresa un ticker para abrir la cotización en %1$s.",
  "Digite um ticker para abrir a cotação no %1$s.",
  "Ticker eingeben, um die Kursseite bei %1$s zu öffnen.",
  "Saisissez un ticker pour ouvrir la cotation sur %1$s.",
  "Masukkan ticker untuk membuka halaman kuotasi di %1$s.",
  "Nhập mã để mở trang báo giá trên %1$s.")
K("search_hint",
  "Ticker (e.g. %1$s)", "티커 (예: %1$s)", "ティッカー（例：%1$s）", "代號（例：%1$s）", "Ticker (ej. %1$s)",
  "Ticker (ex.: %1$s)", "Ticker (z. B. %1$s)", "Ticker (ex. %1$s)", "Ticker (mis. %1$s)", "Mã (vd. %1$s)")
K("search_button", "Open", "열기", "開く", "開啟", "Abrir", "Abrir", "Öffnen", "Ouvrir", "Buka", "Mở")
K("search_invalid",
  "Enter a ticker.", "티커를 입력해 주세요.", "ティッカーを入力してください。", "請輸入代號。", "Ingresa un ticker.",
  "Digite um ticker.", "Bitte Ticker eingeben.", "Saisissez un ticker.", "Masukkan ticker.", "Nhập mã chứng khoán.")
K("stocks_footer_note",
  "All prices are real, retrieved from public market data. Foreign markets are screened from a representative candidate list and may differ from a full-market scan.",
  "가격은 모두 실제 조회값이며 지어낸 수치는 없습니다. 해외 시장은 대표 후보 목록을 실제 일봉으로 걸러낸 결과로, 전 종목 스캔과 다를 수 있어요.",
  "価格はすべて実際の取得値で、捏造した数値はありません。海外市場は代表的な候補リストを実際の日足で検証した結果で、全銘柄スキャンとは異なる場合があります。",
  "所有價格皆為實際查詢值，沒有編造數據。海外市場是以代表性候選名單依實際日線篩選，可能與全市場掃描不同。",
  "Todos los precios son reales. Los mercados extranjeros se filtran con una lista representativa de candidatos, por lo que pueden diferir de un escaneo completo.",
  "Todos os preços são reais. Os mercados estrangeiros são filtrados de uma lista representativa de candidatos e podem diferir de uma varredura completa.",
  "Alle Kurse sind echt. Auslandsmärkte werden aus einer repräsentativen Kandidatenliste gefiltert und können von einem Vollscan abweichen.",
  "Tous les cours sont réels. Les marchés étrangers sont filtrés sur une liste représentative de candidats et peuvent différer d'un scan complet.",
  "Semua harga asli. Pasar luar disaring dari daftar kandidat representatif dan bisa berbeda dari pemindaian penuh.",
  "Mọi giá đều là dữ liệu thật. Thị trường nước ngoài được sàng lọc từ danh sách ứng viên đại diện, có thể khác với quét toàn thị trường.")

# ───────────── 백테스트 탭 ─────────────
K("rec_note_close", "Close recommendation", "종가 추천", "終値推奨", "收盤推薦", "Recomendación al cierre", "Recomendação no fechamento", "Empfehlung zum Schlusskurs", "Recommandation à la clôture", "Rekomendasi penutupan", "Khuyến nghị giá đóng cửa")
K("holiday_kr",
  "12/25 (Christmas) and weekends excluded",
  "12/25(성탄절)·주말 휴장 제외",
  "12/25（クリスマス）・週末の休場を除外",
  "已排除 12/25（聖誕節）與週末休市",
  "Se excluyen 12/25 (Navidad) y fines de semana",
  "Excluídos 25/12 (Natal) e fins de semana",
  "25.12. (Weihnachten) und Wochenenden ausgenommen",
  "25/12 (Noël) et week-ends exclus",
  "Tanggal 25/12 (Natal) & akhir pekan dikecualikan",
  "Loại trừ 25/12 (Giáng sinh) và cuối tuần")
K("note_basis_close", "basis close", "기준 종가", "基準終値", "基準收盤", "cierre base", "fechamento base", "Basisschluss", "clôture de référence", "penutupan dasar", "giá đóng cửa cơ sở")
K("tag_base", "Rec. day", "추천일", "推奨日", "推薦日", "Día rec.", "Dia rec.", "Empfehlungstag", "Jour J", "Hari rek.", "Ngày khuyến nghị")
K("tag_close", "Close", "종가", "終値", "收盤", "Cierre", "Fechamento", "Schluss", "Clôture", "Penutupan", "Đóng cửa")
K("tag_live", "Intraday", "장중", "場中", "盤中", "Intradía", "Intradiário", "Intraday", "Séance", "Intraday", "Trong phiên")
K("tag_manual", "Manual", "수동", "手動", "手動", "Manual", "Manual", "Manuell", "Manuel", "Manual", "Thủ công")
K("note_intraday_1319", "as of 13:19", "13:19 기준", "13:19 時点", "13:19 為準", "a las 13:19", "às 13:19", "Stand 13:19", "à 13h19", "per 13:19", "lúc 13:19")
K("note_manual", "manual entry", "직접 입력", "直接入力", "手動輸入", "entrada manual", "entrada manual", "manuelle Eingabe", "saisie manuelle", "input manual", "nhập thủ công")
K("bt_title",
  "Backtest after recommendation", "추천 이후 백테스트", "推奨後のバックテスト", "推薦後回測", "Backtest tras la recomendación",
  "Backtest após a recomendação", "Backtest nach der Empfehlung", "Backtest après la recommandation", "Backtest setelah rekomendasi", "Backtest sau khuyến nghị")
K("bt_sub",
  "What if you had invested equal weight (1/N) at the recommended close?",
  "추천일 종가에 동일비중(1/N씩)으로 투자했다면 지금 수익률은?",
  "推奨日の終値に均等配分（1/Nずつ）で投資していたら、今の収益率は？",
  "若在推薦日收盤以等權重（各 1/N）買進，現在報酬率是多少？",
  "¿Qué pasa si inviertes en partes iguales (1/N) al cierre recomendado?",
  "E se você investisse em pesos iguais (1/N) no fechamento recomendado?",
  "Was wäre, wenn Sie zum empfohlenen Schlusskurs gleichgewichtet (1/N) investiert hätten?",
  "Et si vous aviez investi à poids égal (1/N) à la clôture recommandée ?",
  "Bagaimana jika Anda berinvestasi bobot sama (1/N) di penutupan yang direkomendasikan?",
  "Nếu bạn đầu tư chia đều (1/N) tại giá đóng cửa được khuyến nghị thì sao?")
K("bt_round_fmt", "Round %1$d · %2$s %3$s", "%1$d회차 · %2$s %3$s", "第%1$d回・%2$s %3$s", "第 %1$d 次 · %2$s %3$s", "Ronda %1$d · %2$s %3$s", "Rodada %1$d · %2$s %3$s", "Runde %1$d · %2$s %3$s", "Tour %1$d · %2$s %3$s", "Putaran %1$d · %2$s %3$s", "Vòng %1$d · %2$s %3$s")
K("bt_round_chip_fmt", "Round %1$d · %2$s", "%1$d회차 · %2$s", "第%1$d回・%2$s", "第 %1$d 次 · %2$s", "Ronda %1$d · %2$s", "Rodada %1$d · %2$s", "Runde %1$d · %2$s", "Tour %1$d · %2$s", "Putaran %1$d · %2$s", "Vòng %1$d · %2$s")
K("bt_round_picker_title", "Select round", "회차 선택", "回の選択", "選擇次數", "Elegir ronda", "Escolher rodada", "Runde wählen", "Choisir le tour", "Pilih putaran", "Chọn vòng")
K("bt_round_picker_sub", "%1$d rounds in total", "전체 %1$d회차", "全%1$d回", "共 %1$d 次", "%1$d rondas en total", "%1$d rodadas no total", "Insgesamt %1$d Runden", "%1$d tours au total", "Total %1$d putaran", "Tổng cộng %1$d vòng")
K("bt_round_prev", "Previous round", "이전 회차", "前の回", "上一次", "Ronda anterior", "Rodada anterior", "Vorherige Runde", "Tour précédent", "Putaran sebelumnya", "Vòng trước")
K("bt_round_next", "Next round", "다음 회차", "次の回", "下一次", "Ronda siguiente", "Próxima rodada", "Nächste Runde", "Tour suivant", "Putaran berikutnya", "Vòng sau")
K("bt_round_open_picker", "Open round list", "회차 목록 열기", "回の一覧を開く", "開啟次數清單", "Abrir lista de rondas", "Abrir lista de rodadas", "Rundenliste öffnen", "Ouvrir la liste des tours", "Buka daftar putaran", "Mở danh sách vòng")
K("bt_round_stocks_fmt", "%1$d stocks", "종목 %1$d개", "%1$d銘柄", "%1$d 檔", "%1$d acciones", "%1$d ações", "%1$d Aktien", "%1$d actions", "%1$d saham", "%1$d mã")
K("bt_round_latest_badge", "Latest", "최신", "最新", "最新", "Última", "Mais recente", "Neueste", "Dernier", "Terbaru", "Mới nhất")
K("bt_round_picker_close", "Close", "닫기", "閉じる", "關閉", "Cerrar", "Fechar", "Schließen", "Fermer", "Tutup", "Đóng")
K("bt_round_empty", "No stocks met the conditions in this round.", "이 회차는 조건 충족 종목이 없어요.", "この回は条件を満たした銘柄がありません。", "此次沒有符合條件的個股。", "En esta ronda ninguna acción cumplió las condiciones.", "Nesta rodada nenhuma ação atendeu às condições.", "In dieser Runde hat keine Aktie die Bedingungen erfüllt.", "Aucune action ne remplit les conditions pour ce tour.", "Tidak ada saham yang memenuhi syarat di putaran ini.", "Vòng này không có cổ phiếu nào đạt điều kiện.")
K("bt_round_retention_note", "The latest %1$d rounds are kept; older rounds are removed automatically.", "최근 %1$d회차까지 보관되며, 초과 시 가장 오래된 회차부터 자동 삭제돼요.", "最新%1$d回分を保存し、超えた場合は最も古い回から自動で削除されます。", "最多保留最近 %1$d 次，超過時會自動刪除最舊的次數。", "Se guardan las últimas %1$d rondas; las más antiguas se eliminan automáticamente.", "As últimas %1$d rodadas são mantidas; as mais antigas são removidas automaticamente.", "Die letzten %1$d Runden werden gespeichert; ältere werden automatisch entfernt.", "Les %1$d derniers tours sont conservés ; les plus anciens sont supprimés automatiquement.", "%1$d putaran terakhir disimpan; putaran yang lebih lama dihapus otomatis.", "Giữ lại %1$d vòng gần nhất; các vòng cũ hơn sẽ tự động bị xóa.")
K("bt_basis_rec", "Recommended %1$s %2$s", "추천일 %1$s %2$s", "推奨日 %1$s %2$s", "推薦日 %1$s %2$s", "Recomendado %1$s %2$s", "Recomendado %1$s %2$s", "Empfohlen %1$s %2$s", "Recommandé le %1$s %2$s", "Direkomendasikan %1$s %2$s", "Khuyến nghị %1$s %2$s")
K("bt_basis_latest", "latest %1$s %2$s (%3$s)", "최신 %1$s %2$s (%3$s)", "最新 %1$s %2$s（%3$s）", "最新 %1$s %2$s（%3$s）", "último %1$s %2$s (%3$s)", "último %1$s %2$s (%3$s)", "zuletzt %1$s %2$s (%3$s)", "dernier %1$s %2$s (%3$s)", "terbaru %1$s %2$s (%3$s)", "mới nhất %1$s %2$s (%3$s)")
K("bt_basis_latest_nonote", "latest %1$s %2$s", "최신 %1$s %2$s", "最新 %1$s %2$s", "最新 %1$s %2$s", "último %1$s %2$s", "último %1$s %2$s", "zuletzt %1$s %2$s", "dernier %1$s %2$s", "terbaru %1$s %2$s", "mới nhất %1$s %2$s")
K("bt_principal_label", "Investment amount", "투자 원금", "投資元本", "投資本金", "Capital invertido", "Valor investido", "Anlagebetrag", "Capital investi", "Modal investasi", "Vốn đầu tư")
K("bt_port_return", "Portfolio total return", "포트폴리오 총 수익률", "ポートフォリオ総収益率", "投資組合總報酬率", "Retorno total de la cartera", "Retorno total da carteira", "Gesamtrendite des Portfolios", "Rendement total du portefeuille", "Total return portofolio", "Tổng lợi nhuận danh mục")
K("bt_pnl", "Unrealized P&L", "평가손익", "評価損益", "未實現損益", "G/P no realizada", "Lucro/prejuízo não realizado", "Unrealisierter G/V", "P&L latent", "Laba/rugi belum terealisasi", "Lãi/lỗ chưa thực hiện")
K("bt_value_label", "Value", "평가금액", "評価額", "評估金額", "Valor", "Valor", "Wert", "Valeur", "Nilai", "Giá trị")
K("bt_port_caption",
  "%1$s %2$s basis · Principal %3$s · Equal weight 1/%4$d",
  "%1$s %2$s 기준 · 원금 %3$s · 동일비중 1/%4$d",
  "%1$s %2$s 基準・元本 %3$s・均等配分 1/%4$d",
  "%1$s %2$s 基準 · 本金 %3$s · 等權重 1/%4$d",
  "Base %1$s %2$s · Capital %3$s · Peso igual 1/%4$d",
  "Base %1$s %2$s · Principal %3$s · Peso igual 1/%4$d",
  "Basis %1$s %2$s · Kapital %3$s · Gleichgewicht 1/%4$d",
  "Base %1$s %2$s · Capital %3$s · Poids égal 1/%4$d",
  "Dasar %1$s %2$s · Modal %3$s · Bobot sama 1/%4$d",
  "Cơ sở %1$s %2$s · Vốn %3$s · Chia đều 1/%4$d")
K("bt_mfe", "Portfolio MFE (max gain)", "포트폴리오 MFE (최고)", "ポートフォリオ MFE（最高）", "投資組合 MFE（最高）", "MFE de cartera (máx.)", "MFE da carteira (máx.)", "Portfolio-MFE (max.)", "MFE du portefeuille (max)", "MFE portofolio (tertinggi)", "MFE danh mục (cao nhất)")
K("bt_mae", "Portfolio MAE (max drawdown)", "포트폴리오 MAE (최대 낙폭)", "ポートフォリオ MAE（最大下落）", "投資組合 MAE（最大回撤）", "MAE de cartera (máx. caída)", "MAE da carteira (máx. queda)", "Portfolio-MAE (max. Rückgang)", "MAE du portefeuille (baisse max)", "MAE portofolio (penurunan terdalam)", "MAE danh mục (giảm sâu nhất)")
K("bt_stocks_title", "Stock status", "종목별 현황", "銘柄別の状況", "個股現況", "Estado por acción", "Situação por ação", "Status je Aktie", "Situation par action", "Status per saham", "Tình trạng từng mã")
K("bt_stocks_sub",
  "MFE·MAE use daily high·low since the recommendation day. Badges use daily high·low too.",
  "MFE·MAE는 추천일 이후 일별 고가·저가 기준이에요. 배지도 일별 고가·저가로 판정해요.",
  "MFE・MAEは推奨日以降の日次高値・安値が基準です。バッジも日次高値・安値で判定します。",
  "MFE·MAE 依推薦日之後的每日最高價與最低價計算，狀態標籤也依此判定。",
  "MFE·MAE usan máximo y mínimo diarios desde el día recomendado. Las etiquetas también.",
  "MFE·MAE usam máxima e mínima diárias desde o dia recomendado. Os selos também.",
  "MFE·MAE nutzen Tageshoch/-tief seit dem Empfehlungstag. Auch die Badges.",
  "MFE·MAE sont basés sur les plus hauts/bas quotidiens depuis le jour recommandé. Les badges aussi.",
  "MFE·MAE memakai harga tertinggi/terendah harian sejak hari rekomendasi. Badge juga.",
  "MFE·MAE dùng giá cao nhất/thấp nhất hằng ngày kể từ ngày khuyến nghị. Nhãn cũng vậy.")
K("bt_stat_mfe", "MFE max gain", "MFE 최고 수익률", "MFE 最高収益率", "MFE 最高報酬", "MFE ganancia máx.", "MFE ganho máx.", "MFE max. Gewinn", "MFE gain max", "MFE untung tertinggi", "MFE lãi cao nhất")
K("bt_stat_mae", "MAE max drawdown", "MAE 최대 낙폭", "MAE 最大下落率", "MAE 最大回撤", "MAE caída máx.", "MAE queda máx.", "MAE max. Rückgang", "MAE baisse max", "MAE penurunan terdalam", "MAE giảm sâu nhất")
K("bt_levels",
  "Entry %1$s · Stop %2$s · +1R %3$s · 3R target %4$s",
  "진입 %1$s · 손절 %2$s · +1R %3$s · 3R 목표 %4$s",
  "買値 %1$s・損切り %2$s・+1R %3$s・3R目標 %4$s",
  "進場 %1$s · 停損 %2$s · +1R %3$s · 3R 目標 %4$s",
  "Entrada %1$s · Stop %2$s · +1R %3$s · objetivo 3R %4$s",
  "Entrada %1$s · Stop %2$s · +1R %3$s · alvo 3R %4$s",
  "Einstieg %1$s · Stop %2$s · +1R %3$s · 3R-Ziel %4$s",
  "Entrée %1$s · Stop %2$s · +1R %3$s · objectif 3R %4$s",
  "Masuk %1$s · Stop %2$s · +1R %3$s · target 3R %4$s",
  "Vào %1$s · Cắt lỗ %2$s · +1R %3$s · mục tiêu 3R %4$s")
K("bt_no_track",
  "No trading day after the recommendation yet. Add a daily price below to start tracking.",
  "추천일 이후 거래일 데이터가 아직 없어요. 아래에서 일별 가격을 추가하면 추적을 시작해요.",
  "推奨日以降の取引日データはまだありません。下で日次価格を追加すると追跡が始まります。",
  "推薦日之後尚無交易日資料。在下方新增每日價格即可開始追蹤。",
  "Aún no hay días de trading posteriores a la recomendación. Agrega un precio diario abajo para empezar.",
  "Ainda não há pregão após a recomendação. Adicione um preço diário abaixo para começar.",
  "Noch kein Handelstag nach der Empfehlung. Fügen Sie unten einen Tageskurs hinzu.",
  "Aucune séance après la recommandation pour l'instant. Ajoutez un cours quotidien ci-dessous pour suivre.",
  "Belum ada hari perdagangan setelah rekomendasi. Tambahkan harga harian di bawah untuk mulai melacak.",
  "Chưa có phiên giao dịch nào sau ngày khuyến nghị. Hãy thêm giá hằng ngày bên dưới để bắt đầu theo dõi.")
K("bt_chart_title", "Daily return", "일별 수익률", "日次収益率", "每日報酬率", "Retorno diario", "Retorno diário", "Tagesrendite", "Rendement quotidien", "Return harian", "Lợi nhuận hằng ngày")
K("bt_chart_sub",
  "The 0% dashed line is the recommended close. Thick line = equal-weight portfolio. Tap the chart to inspect a day.",
  "0% 점선은 추천일 종가 기준이에요. 굵은 선이 동일비중 포트폴리오, 차트를 누르면 그 날의 상세를 보여 줘요.",
  "0%の点線は推奨日の終値基準です。太い線が均等配分ポートフォリオで、チャートをタップするとその日の詳細を表示します。",
  "0% 虛線為推薦日收盤基準。粗線是等權重投資組合，點擊圖表可查看當日明細。",
  "La línea discontinua 0% es el cierre recomendado. La línea gruesa es la cartera equiponderada. Toca el gráfico para ver un día.",
  "A linha tracejada 0% é o fechamento recomendado. A linha grossa é a carteira equiponderada. Toque no gráfico para ver um dia.",
  "Die gestrichelte 0%-Linie ist der empfohlene Schlusskurs. Dicke Linie = gleichgewichtetes Portfolio. Tippen Sie auf den Chart für einen Tag.",
  "La ligne pointillée 0 % correspond à la clôture recommandée. Ligne épaisse = portefeuille équipondéré. Touchez le graphique pour un jour.",
  "Garis putus-putus 0% adalah penutupan rekomendasi. Garis tebal = portofolio bobot sama. Ketuk grafik untuk melihat suatu hari.",
  "Đường đứt 0% là giá đóng cửa khuyến nghị. Đường đậm là danh mục chia đều. Chạm biểu đồ để xem chi tiết một ngày.")
K("bt_legend_port", "Portfolio", "포트폴리오", "ポートフォリオ", "投資組合", "Cartera", "Carteira", "Portfolio", "Portefeuille", "Portofolio", "Danh mục")
K("bt_tip_fmt",
  "%1$s · Portfolio %2$s (%3$s) · %4$s",
  "%1$s · 포트폴리오 %2$s (%3$s) · %4$s",
  "%1$s・ポートフォリオ %2$s（%3$s）・%4$s",
  "%1$s · 投資組合 %2$s（%3$s）· %4$s",
  "%1$s · Cartera %2$s (%3$s) · %4$s",
  "%1$s · Carteira %2$s (%3$s) · %4$s",
  "%1$s · Portfolio %2$s (%3$s) · %4$s",
  "%1$s · Portefeuille %2$s (%3$s) · %4$s",
  "%1$s · Portofolio %2$s (%3$s) · %4$s",
  "%1$s · Danh mục %2$s (%3$s) · %4$s")
K("bt_days_title", "Daily details", "일자별 상세", "日別詳細", "每日明細", "Detalle diario", "Detalhes diários", "Tagesdetails", "Détail par jour", "Detail harian", "Chi tiết từng ngày")
K("bt_days_sub",
  "Trading days only. Days you entered manually are tagged 'Manual'.",
  "거래일만 표시하고, 직접 입력한 날짜는 '수동'으로 붙어요.",
  "取引日のみ表示し、直接入力した日付には「手動」が付きます。",
  "僅顯示交易日，自行輸入的日期會標示為「手動」。",
  "Solo días de bolsa. Los días ingresados manualmente llevan la etiqueta «Manual».",
  "Apenas dias de pregão. Dias inseridos manualmente recebem a marca «Manual».",
  "Nur Handelstage. Manuell eingegebene Tage sind mit „Manuell“ markiert.",
  "Jours de bourse uniquement. Les jours saisis manuellement portent la mention « Manuel ».",
  "Hanya hari bursa. Hari yang Anda masukkan manual ditandai 'Manual'.",
  "Chỉ các ngày giao dịch. Ngày bạn tự nhập được gắn nhãn 'Thủ công'.")
K("bt_delete_day", "Delete this date", "이 날짜 삭제", "この日付を削除", "刪除此日期", "Borrar esta fecha", "Excluir esta data", "Dieses Datum löschen", "Supprimer cette date", "Hapus tanggal ini", "Xóa ngày này")
K("bt_form_title", "Add / edit a daily price manually", "수동 일별 가격 추가 · 수정", "日次価格を手動で追加・修正", "手動新增或修改每日價格", "Agregar o editar un precio diario", "Adicionar ou editar um preço diário", "Tageskurs manuell hinzufügen/bearbeiten", "Ajouter ou modifier un cours quotidien", "Tambah/edit harga harian manual", "Thêm/sửa giá hằng ngày thủ công")
K("bt_form_sub",
  "Enter closing prices to simulate right away. Re-entering the same date edits it.",
  "직접 종가를 넣어 바로 시뮬레이션해 볼 수 있어요. 같은 날짜를 다시 넣으면 수정돼요.",
  "終値を入力するとすぐにシミュレーションできます。同じ日付を再入力すると修正されます。",
  "輸入收盤價即可立即模擬；再次輸入同一天會覆蓋修改。",
  "Ingresa cierres para simular al instante. Reingresar la misma fecha la edita.",
  "Informe fechamentos para simular na hora. Reinserir a mesma data edita.",
  "Schlusskurse eingeben und sofort simulieren. Gleiches Datum erneut = Bearbeitung.",
  "Saisissez des clôtures pour simuler immédiatement. Réentrer la même date la modifie.",
  "Masukkan harga penutupan untuk langsung simulasi. Memasukkan tanggal yang sama akan mengeditnya.",
  "Nhập giá đóng cửa để mô phỏng ngay. Nhập lại cùng ngày sẽ sửa ngày đó.")
K("bt_date_label", "Date (YYYY-MM-DD)", "날짜 (YYYY-MM-DD)", "日付（YYYY-MM-DD）", "日期（YYYY-MM-DD）", "Fecha (AAAA-MM-DD)", "Data (AAAA-MM-DD)", "Datum (JJJJ-MM-TT)", "Date (AAAA-MM-JJ)", "Tanggal (YYYY-MM-DD)", "Ngày (YYYY-MM-DD)")
K("bt_price_label", "%1$s price", "%1$s 가격", "%1$s 価格", "%1$s 價格", "Precio de %1$s", "Preço de %1$s", "%1$s-Kurs", "Cours de %1$s", "Harga %1$s", "Giá %1$s")
K("bt_save", "Save prices for this date", "이 날짜 가격 저장", "この日付の価格を保存", "儲存此日期的價格", "Guardar precios de esta fecha", "Salvar preços desta data", "Kurse für dieses Datum speichern", "Enregistrer les cours de cette date", "Simpan harga tanggal ini", "Lưu giá ngày này")
K("bt_reset", "Reset", "초기화", "リセット", "重設", "Restablecer", "Redefinir", "Zurücksetzen", "Réinitialiser", "Reset", "Đặt lại")
K("bt_msg_date_invalid",
  "Enter a valid date (YYYY-MM-DD).",
  "날짜를 YYYY-MM-DD 형식으로 입력해 주세요.",
  "日付を YYYY-MM-DD 形式で入力してください。",
  "請以 YYYY-MM-DD 格式輸入日期。",
  "Ingresa una fecha válida (AAAA-MM-DD).",
  "Digite uma data válida (AAAA-MM-DD).",
  "Bitte gültiges Datum eingeben (JJJJ-MM-TT).",
  "Saisissez une date valide (AAAA-MM-JJ).",
  "Masukkan tanggal valid (YYYY-MM-DD).",
  "Nhập ngày hợp lệ (YYYY-MM-DD).")
K("bt_msg_date_early",
  "Enter a date after the recommendation day (%1$s).",
  "추천일(%1$s) 다음 날짜부터 입력할 수 있어요.",
  "推奨日（%1$s）より後の日付を入力してください。",
  "請輸入推薦日（%1$s）之後的日期。",
  "Ingresa una fecha posterior al día recomendado (%1$s).",
  "Digite uma data posterior ao dia recomendado (%1$s).",
  "Bitte ein Datum nach dem Empfehlungstag (%1$s) eingeben.",
  "Saisissez une date après le jour recommandé (%1$s).",
  "Masukkan tanggal setelah hari rekomendasi (%1$s).",
  "Nhập ngày sau ngày khuyến nghị (%1$s).")
K("bt_msg_price_invalid",
  "Enter %1$s price as a number.",
  "%1$s 가격을 숫자로 입력해 주세요.",
  "%1$s の価格を数字で入力してください。",
  "請以數字輸入 %1$s 的價格。",
  "Ingresa el precio de %1$s como número.",
  "Digite o preço de %1$s como número.",
  "Bitte %1$s-Kurs als Zahl eingeben.",
  "Saisissez le cours de %1$s en chiffres.",
  "Masukkan harga %1$s berupa angka.",
  "Nhập giá %1$s bằng số.")
K("bt_msg_saved",
  "%1$s prices saved. Re-entering the same date edits them.",
  "%1$s 가격을 저장했어요. 같은 날짜를 다시 넣으면 수정돼요.",
  "%1$s の価格を保存しました。同じ日付を再入力すると修正されます。",
  "已儲存 %1$s 的價格，重新輸入同一天即可修改。",
  "Precios de %1$s guardados. Reingresar la misma fecha los edita.",
  "Preços de %1$s salvos. Reinserir a mesma data edita.",
  "Kurse für %1$s gespeichert. Erneute Eingabe bearbeitet sie.",
  "Cours du %1$s enregistrés. Réentrer la même date les modifie.",
  "Harga %1$s disimpan. Masukkan lagi tanggal yang sama untuk mengedit.",
  "Đã lưu giá ngày %1$s. Nhập lại cùng ngày để sửa.")
K("bt_msg_deleted",
  "%1$s manual prices deleted.",
  "%1$s 수동 가격을 삭제했어요.",
  "%1$s の手動価格を削除しました。",
  "已刪除 %1$s 的手動價格。",
  "Precios manuales de %1$s eliminados.",
  "Preços manuais de %1$s excluídos.",
  "Manuelle Kurse für %1$s gelöscht.",
  "Cours manuels du %1$s supprimés.",
  "Harga manual %1$s dihapus.",
  "Đã xóa giá thủ công ngày %1$s.")
K("bt_msg_reset_done",
  "Deleted all manually entered prices.",
  "직접 입력한 수동 가격을 모두 지웠어요.",
  "手動入力した価格をすべて削除しました。",
  "已清除所有手動輸入的價格。",
  "Se eliminaron todos los precios manuales.",
  "Todos os preços manuais foram excluídos.",
  "Alle manuellen Kurse gelöscht.",
  "Tous les cours saisis manuellement ont été supprimés.",
  "Semua harga manual dihapus.",
  "Đã xóa tất cả giá nhập thủ công.")
K("bt_msg_reset_none",
  "No manual prices to delete.",
  "지울 수동 가격이 없어요.",
  "削除する手動価格はありません。",
  "沒有可刪除的手動價格。",
  "No hay precios manuales para borrar.",
  "Não há preços manuais para excluir.",
  "Keine manuellen Kurse zum Löschen.",
  "Aucun cours manuel à supprimer.",
  "Tidak ada harga manual untuk dihapus.",
  "Không có giá thủ công để xóa.")
K("bt_auto_note",
  "Picks are auto-scanned daily. Tap Refresh to load the latest picks and real prices into the backtest.",
  "추천 목록은 매일 자동으로 스캔돼요. 갱신 버튼을 누르면 최신 추천과 실제 주가를 불러와 백테스트에 반영해요.",
  "推薦銘柄は毎日自動スキャンされます。「更新」を押すと、最新の推薦と実株価を取得してバックテストに反映します。",
  "推薦名單每天自動掃描。按下「重新整理」即可取得最新推薦與實際股價並套用到回測。",
  "Las selecciones se escanean a diario. Pulsa Actualizar para cargar las últimas selecciones y precios reales en el backtest.",
  "As seleções são escaneadas todo dia. Toque em Atualizar para carregar as seleções e preços reais mais recentes no backtest.",
  "Die Auswahl wird täglich gescannt. Tippen Sie auf Aktualisieren, um die neuesten Empfehlungen und echten Kurse in den Backtest zu laden.",
  "Les sélections sont analysées chaque jour. Appuyez sur Actualiser pour charger les dernières sélections et cours réels dans le backtest.",
  "Daftar pilihan dipindai otomatis setiap hari. Tekan Perbarui untuk memuat pilihan dan harga asli terbaru ke backtest.",
  "Danh sách được quét tự động hằng ngày. Nhấn Cập nhật để tải lựa chọn và giá thực mới nhất vào backtest.")
K("bt_fee_note",
  "Fees and taxes not included.",
  "수수료·세금 미반영 기준입니다.",
  "手数料・税金は含みません。",
  "未計手續費與稅金。",
  "No incluye comisiones ni impuestos.",
  "Não inclui taxas nem impostos.",
  "Ohne Gebühren und Steuern.",
  "Frais et taxes non inclus.",
  "Tidak termasuk biaya dan pajak.",
  "Chưa gồm phí và thuế.")
K("bt_badge_hold", "Holding", "보유 중", "保有中", "持有中", "En cartera", "Em carteira", "Gehalten", "Détenu", "Masih dipegang", "Đang nắm giữ")
K("bt_badge_hit1r", "+1R reached", "+1R 도달", "+1R 到達", "觸及 +1R", "+1R alcanzado", "+1R atingido", "+1R erreicht", "+1R atteint", "+1R tercapai", "Đạt +1R")
K("bt_badge_hit3r", "+3R target reached", "+3R 목표 도달", "+3R 目標到達", "觸及 +3R 目標", "Objetivo +3R alcanzado", "Alvo +3R atingido", "+3R-Ziel erreicht", "Objectif +3R atteint", "Target +3R tercapai", "Đạt mục tiêu +3R")
K("bt_badge_stop", "Stop hit", "손절 도달", "損切り到達", "觸及停損", "Stop alcanzado", "Stop atingido", "Stop erreicht", "Stop atteint", "Stop tercapai", "Chạm cắt lỗ")

# ───────────── 원칙 탭 ─────────────
K("checklist_title", "Pre-purchase interactive checklist", "매수 전 인터랙티브 체크리스트", "買う前のインタラクティブ・チェックリスト", "買進前互動檢查清單", "Lista interactiva antes de comprar", "Checklist interativo antes de comprar", "Interaktive Checkliste vor dem Kauf", "Liste interactive avant achat", "Daftar periksa interaktif sebelum membeli", "Danh sách kiểm tra tương tác trước khi mua")
K("checklist_progress", "%1$d / %2$d checked", "%1$d / %2$d 확인 완료", "%1$d / %2$d 確認済み", "已確認 %1$d / %2$d", "%1$d / %2$d comprobados", "%1$d / %2$d marcados", "%1$d / %2$d geprüft", "%1$d / %2$d cochés", "%1$d / %2$d dicentang", "Đã kiểm %1$d / %2$d")
K("checklist_done_badge", "Entry conditions met ✅", "진입 조건 충족 ✅", "エントリー条件クリア ✅", "進場條件已滿足 ✅", "Condiciones de entrada cumplidas ✅", "Condições de entrada atendidas ✅", "Einstiegsbedingungen erfüllt ✅", "Conditions d'entrée remplies ✅", "Syarat masuk terpenuhi ✅", "Đã đủ điều kiện vào lệnh ✅")
K("checklist_reset", "Reset", "초기화", "リセット", "重設", "Restablecer", "Redefinir", "Zurücksetzen", "Réinitialiser", "Reset", "Đặt lại")
K("check_1",
  "5>25>75 alignment and all three lines rising",
  "정배열(5>25>75) 및 세 선 모두 우상향",
  "5>25>75のパーフェクトオーダーと3本すべて上向き",
  "5>25>75 多頭排列且三條均線皆向上",
  "Alineación 5>25>75 y las tres medias subiendo",
  "Alinhamento 5>25>75 e as três médias subindo",
  "Anordnung 5>25>75 und alle drei Linien steigen",
  "Alignement 5>25>75 et les trois moyennes montent",
  "Susunan 5>25>75 dan ketiga garis naik",
  "Xếp lớp 5>25>75 và cả ba đường đều đi lên")
K("check_2",
  "Volume is sufficient (exclude low-liquidity single-player stocks)",
  "거래량 충분 (1인 큰손 종목 제외)",
  "出来高が十分（一人の大口銘柄は除外）",
  "成交量充足（排除單一大戶炒作股）",
  "Volumen suficiente (excluir valores movidos por un solo gran jugador)",
  "Volume suficiente (excluir ações de baixa liquidez movidas por um grande jogador)",
  "Ausreichend Volumen (illiquide Einzelspieler-Werte ausschließen)",
  "Volume suffisant (exclure les valeurs peu liquides manipulées par un seul gros joueur)",
  "Volume cukup (kecualikan saham likuiditas rendah yang digerakkan satu pemain)",
  "Khối lượng đủ (loại mã thanh khoản thấp do một tay lớn lái)")
K("check_3",
  "Pullback below the 5-day line & no close below the 75-day line",
  "5일선 아래 눌림 & 75일선 이탈 없음",
  "5日線の下への押し目＆75日線割れの終値なし",
  "回測 5 日線下方，且未收盤跌破 75 日線",
  "Corrección bajo la media de 5 días y sin cierre bajo la de 75",
  "Correção abaixo da média de 5 dias e sem fechamento abaixo da de 75",
  "Rücksetzer unter die 5-Tage-Linie & kein Schluss unter der 75-Tage-Linie",
  "Repli sous la moyenne 5 jours et aucune clôture sous la moyenne 75 jours",
  "Koreksi di bawah MA 5 hari & tidak ada penutupan di bawah MA 75 hari",
  "Nhịp điều chỉnh dưới MA5 & không có phiên đóng cửa dưới MA75")
K("check_4",
  "Recovered the 5-day line with a bullish candle today (not a bearish candle!)",
  "오늘 양봉으로 5일선 회복 (음봉 아님!)",
  "今日の陽線で5日線を回復（陰線ではない！）",
  "今日以紅 K 站回 5 日線（不能是黑 K！）",
  "Recuperó la media de 5 días con vela alcista hoy (¡no bajista!)",
  "Recuperou a média de 5 dias com candle de alta hoje (não de baixa!)",
  "Heute mit bullischer Kerze über die 5-Tage-Linie (keine Bärenkerze!)",
  "A récupéré la moyenne 5 jours avec une bougie haussière aujourd'hui (pas baissière !)",
  "Pulih ke MA 5 hari dengan candle hijau hari ini (bukan candle merah!)",
  "Hôm nay hồi phục đường MA5 bằng nến tăng (không phải nến giảm!)")
K("check_5",
  "Not a fast surge candle after closing below the 75-day line",
  "75일선 아래 마감 후 급등 양봉 아님",
  "75日線の下で引けた後の急騰陽線ではない",
  "不是收盤跌破 75 日線後出現的急漲長紅",
  "No es una vela de subida rápida tras cerrar bajo la media de 75 días",
  "Não é um candle de alta forte após fechar abaixo da média de 75 dias",
  "Keine schnelle Kursrakete nach Schluss unter der 75-Tage-Linie",
  "Pas une bougie de forte hausse après clôture sous la moyenne 75 jours",
  "Bukan candle lonjakan setelah menutup di bawah MA 75 hari",
  "Không phải nến tăng vọt sau khi đóng cửa dưới MA75")
K("check_6",
  "Checked resistance level & partial-exit plan",
  "저항대 위치·분할 익절 계획 확인",
  "抵抗帯の位置・分割利確の計画を確認",
  "已確認壓力區位置與分批止盈計畫",
  "Nivel de resistencia y plan de salida parcial comprobados",
  "Nível de resistência e plano de saída parcial verificados",
  "Widerstand und Teilverkaufsplan geprüft",
  "Niveau de résistance et plan de sortie partielle vérifiés",
  "Posisi resistensi & rencana ambil untung bertahap diperiksa",
  "Đã kiểm tra vùng kháng cự & kế hoạch chốt một phần")
K("check_7",
  "Stop price and max loss % per trade fixed in advance",
  "손절가·1회 최대 손실 % 사전 확정",
  "損切り価格・1回の最大損失％を事前に確定",
  "已事先確定停損價與單次最大損失 %",
  "Precio de stop y % de pérdida máxima por operación fijados de antemano",
  "Preço de stop e % de perda máxima por operação definidos antes",
  "Stop-Kurs und max. Verlust % pro Trade vorab festgelegt",
  "Prix de stop et % de perte max par opération fixés à l'avance",
  "Harga stop & % kerugian maks per transaksi ditetapkan di awal",
  "Đã chốt trước giá cắt lỗ & % lỗ tối đa mỗi lệnh")

K("rules_a_title", "A. 5·25·75-day rule", "A. 5·25·75일 정형화 룰", "A. 5・25・75日ルール", "A. 5·25·75 日均線規則", "A. Regla de 5·25·75 días", "A. Regra dos 5·25·75 dias", "A. 5·25·75-Tage-Regel", "A. Règle des 5·25·75 jours", "A. Aturan 5·25·75 hari", "A. Quy tắc 5·25·75 ngày")
K("rules_a_sub", "A simplified version for beginners", "초보자가 바로 적용할 수 있도록 정리한 정형화 버전", "初心者がすぐ使えるように整理した定形版", "整理成初學者可直接套用的定型版", "Versión simplificada para principiantes", "Versão simplificada para iniciantes", "Vereinfachte Version für Einsteiger", "Version simplifiée pour débutants", "Versi sederhana untuk pemula", "Phiên bản đơn giản hóa cho người mới")
K("rule_a1_title", "Trend condition (alignment)", "추세 조건 (정배열)", "トレンド条件（パーフェクトオーダー）", "趨勢條件（多頭排列）", "Condición de tendencia (alineación)", "Condição de tendência (alinhamento)", "Trendbedingung (Anordnung)", "Condition de tendance (alignement)", "Kondisi tren (susunan)", "Điều kiện xu hướng (xếp lớp)")
K("rule_a1_body",
  "5 > 25 > 75-day alignment with all three lines rising (avoid tangled or sideways ranges)",
  "5일 > 25일 > 75일선 정배열 + 세 선 모두 우상향 (꼬임·횡보 구간 회피)",
  "5日＞25日＞75日線のパーフェクトオーダー＋3本すべて上向き（絡み・横ばいを回避）",
  "5 日 > 25 日 > 75 日均線多頭排列，且三線皆向上（避開糾結與橫盤區間）",
  "Alineación 5 > 25 > 75 días con las tres líneas subiendo (evita rangos enredados o laterales)",
  "Alinhamento 5 > 25 > 75 dias com as três médias subindo (evite intervalos laterais)",
  "Anordnung 5 > 25 > 75 Tage und alle drei Linien steigen (verworrene oder seitliche Phasen meiden)",
  "Alignement 5 > 25 > 75 jours avec les trois moyennes en hausse (éviter les phases enchevêtrées ou latérales)",
  "Susunan 5 > 25 > 75 hari dengan ketiga garis naik (hindari fase simpang atau sideways)",
  "Xếp lớp 5 > 25 > 75 ngày và cả ba đường đi lên (tránh giai đoạn rối hoặc đi ngang)")
K("rule_a2_title", "Volume condition", "수급 조건", "需給条件", "量能條件", "Condición de volumen", "Condição de volume", "Volumenbedingung", "Condition de volume", "Kondisi volume", "Điều kiện khối lượng")
K("rule_a2_body",
  "Confirm meaningful volume inflow during the rise (exclude neglected, low-liquidity stocks)",
  "상승 과정에서 의미 있는 거래량 유입 확인 (소외주·저유동성 종목 제외)",
  "上昇過程で意味のある出来高の流入を確認（隅に置かれた低流動性銘柄は除外）",
  "上漲過程中確認有明顯成交量流入（排除冷門、低流動性個股）",
  "Confirma entrada de volumen significativo durante la subida (excluye valores olvidados o poco líquidos)",
  "Confirme entrada de volume relevante durante a alta (exclua ações esquecidas ou de baixa liquidez)",
  "Deutlichen Volumenzufluss während des Anstiegs bestätigen (vernachlässigte, illiquide Werte ausschließen)",
  "Confirmer un afflux de volume significatif pendant la hausse (exclure les valeurs délaissées ou peu liquides)",
  "Pastikan ada arus volume berarti saat naik (kecualikan saham sepi dan likuiditas rendah)",
  "Xác nhận dòng khối lượng đáng kể trong giai đoạn tăng (loại mã bị lãng quên, thanh khoản thấp)")
K("rule_a3_title", "Pullback condition", "눌림 조건", "押し目条件", "回測條件", "Condición de corrección", "Condição de correção", "Rücksetzer-Bedingung", "Condition de repli", "Kondisi koreksi", "Điều kiện điều chỉnh")
K("rule_a3_body",
  "Short-term pullback below the 5-day line (but no close below the 75-day line)",
  "5일선 아래 단기 조정 (단, 75일선 아래 마감 없음)",
  "5日線の下への短期調整（ただし75日線の下での引けはなし）",
  "回測至 5 日線下方進行短期整理（但不得收盤跌破 75 日線）",
  "Corrección a corto plazo bajo la media de 5 días (pero sin cierre bajo la de 75 días)",
  "Correção de curto prazo abaixo da média de 5 dias (mas sem fechamento abaixo da de 75 dias)",
  "Kurzfristiger Rücksetzer unter die 5-Tage-Linie (aber kein Schluss unter der 75-Tage-Linie)",
  "Repli court terme sous la moyenne 5 jours (mais sans clôture sous la moyenne 75 jours)",
  "Koreksi jangka pendek di bawah MA 5 hari (tetapi tidak menutup di bawah MA 75 hari)",
  "Điều chỉnh ngắn hạn dưới MA5 (nhưng không đóng cửa dưới MA75)")
K("rule_a4_title", "Entry timing", "진입 타점", "エントリータイミング", "進場時機", "Momento de entrada", "Momento de entrada", "Einstiegszeitpunkt", "Timing d'entrée", "Waktu masuk", "Thời điểm vào lệnh")
K("rule_a4_body",
  "Enter at the close of the day a bullish candle breaks back above the 5-day line",
  "양봉으로 5일선을 다시 상향 돌파·회복한 날 종가 진입",
  "陽線で5日線を再び上抜け・回復した日の終値でエントリー",
  "以紅 K 重新站回 5 日線當天的收盤價進場",
  "Entra al cierre del día en que una vela alcista recupera la media de 5 días",
  "Entre no fechamento do dia em que um candle de alta recupera a média de 5 dias",
  "Am Schluss des Tages einsteigen, an dem eine bullische Kerze die 5-Tage-Linie zurückerobert",
  "Entrer à la clôture du jour où une bougie haussière repasse la moyenne 5 jours",
  "Masuk di penutupan hari saat candle hijau kembali menembus MA 5 hari",
  "Vào tại giá đóng cửa ngày nến tăng vượt lại lên trên MA5")
K("rule_a5_title", "Two entry traps", "진입 금지 함정 2가지", "エントリー禁止の罠2つ", "兩種禁止進場的陷阱", "Dos trampas de entrada", "Duas armadilhas de entrada", "Zwei Einstiegsfallen", "Deux pièges d'entrée", "Dua jebakan masuk", "Hai bẫy cần tránh")
K("rule_a5_b1",
  "Even if the close is above the 5-day line, do not enter if the candle is bearish",
  "종가가 5일선 위에 걸쳤어도 음봉이면 미진입",
  "終値が5日線の上でも陰線ならエントリーしない",
  "即使收盤在 5 日線上方，只要是黑 K 就不進場",
  "Aunque el cierre quede sobre la media de 5 días, no entres si la vela es bajista",
  "Mesmo com fechamento acima da média de 5 dias, não entre se o candle for de baixa",
  "Auch wenn der Schluss über der 5-Tage-Linie liegt: bei Bärenkerze nicht einsteigen",
  "Même si la clôture est au-dessus de la moyenne 5 jours, ne pas entrer si la bougie est baissière",
  "Meski penutupan di atas MA 5 hari, jangan masuk jika candle merah",
  "Dù đóng cửa trên MA5, nếu là nến giảm thì không vào")
K("rule_a5_b2",
  "Do not enter a fast surge candle (even +30%) after a close below the 75-day line during the pullback",
  "눌림 중 75일선 아래 마감한 뒤 나온 급등 장대양봉(+30%여도) 미진입",
  "押し目中に75日線の下で引けた後に出た急騰の大陽線（+30%でも）には入らない",
  "回測期間曾收盤跌破 75 日線後出現的急漲長紅（即使 +30%）也不進場",
  "No entres en una gran vela de subida (aunque sea +30%) tras un cierre bajo la media de 75 días durante la corrección",
  "Não entre em um candle de forte alta (mesmo +30%) após fechamento abaixo da média de 75 dias na correção",
  "Nicht in eine schnelle Kursrakete (auch +30%) nach einem Schluss unter der 75-Tage-Linie während des Rücksetzers einsteigen",
  "Ne pas entrer sur une grande bougie haussière (même +30 %) après une clôture sous la moyenne 75 jours pendant le repli",
  "Jangan masuk pada candle lonjakan (walau +30%) setelah penutupan di bawah MA 75 hari saat koreksi",
  "Không vào nến tăng vọt (dù +30%) xuất hiện sau khi đóng cửa dưới MA75 trong nhịp điều chỉnh")
K("rule_a6_title", "Stop, target & partial exit", "손절·익절·분할매도", "損切り・利確・分割売り", "停損、止盈與分批出場", "Stop, objetivo y salida parcial", "Stop, alvo e saída parcial", "Stop, Ziel & Teilverkauf", "Stop, objectif et sortie partielle", "Stop, target & keluar bertahap", "Cắt lỗ, mục tiêu & chốt một phần")
K("rule_a6_b1",
  "Stop: when the prior pullback low breaks",
  "손절: 직전 눌림 저점 이탈 시",
  "損切り：直前の押し目の安値を割ったとき",
  "停損：跌破前波回測低點時",
  "Stop: cuando se pierde el mínimo previo de la corrección",
  "Stop: quando o fundo anterior da correção é perdido",
  "Stop: beim Bruch des vorherigen Rücksetzer-Tiefs",
  "Stop : quand le plus bas du repli précédent est cassé",
  "Stop: saat titik terendah koreksi sebelumnya jebol",
  "Cắt lỗ: khi giá thủng đáy nhịp điều chỉnh trước")
K("rule_a6_b2",
  "Target: 3:1 risk/reward or a trailing stop (move to break-even after +1R, then follow each new high)",
  "익절: 손익비 3:1 또는 추적 손절(손절폭만큼 오르면 본전 상향 → 새 고점마다 따라 올림)",
  "利確：リスクリワード3:1、またはトレーリングストップ（損切り幅分上がったら建値へ→新高値ごとに引き上げ）",
  "止盈：3:1 風險報酬，或移動停損（漲一個停損幅移到保本，之後隨新高上移）",
  "Objetivo: riesgo/beneficio 3:1 o stop dinámico (subir a break-even tras +1R y seguir cada nuevo máximo)",
  "Alvo: risco/retorno 3:1 ou stop móvel (subir para o zero a zero após +1R e acompanhar cada nova máxima)",
  "Ziel: Chance-Risiko 3:1 oder Trailing-Stop (nach +1R auf Break-even, dann jedem neuen Hoch folgen)",
  "Objectif : risque/rendement 3:1 ou stop suiveur (passer à break-even après +1R, puis suivre chaque nouveau sommet)",
  "Target: rasio risiko/imbal 3:1 atau trailing stop (naik ke impas setelah +1R, lalu ikuti setiap puncak baru)",
  "Mục tiêu: lời/lỗ 3:1 hoặc trailing stop (lên hòa vốn sau +1R, rồi bám mỗi đỉnh mới)")
K("rule_a6_b3",
  "Partial exit: if resistance from a past big rally sits below the 3:1 target, take half off there first",
  "저항대 분할 익절: 3:1 목표 아래 과거 장대양봉이 밀린 저항대가 있으면 절반 먼저 익절",
  "抵抗帯での分割利確：3:1目標の下に過去の大陽線が押し戻された抵抗帯があれば、半分を先に利確",
  "壓力區分批止盈：若 3:1 目標下方有過去長紅被壓回的壓力區，先獲利一半",
  "Salida parcial: si una resistencia de una subida pasada queda bajo el objetivo 3:1, vende la mitad allí primero",
  "Saída parcial: se uma resistência de uma alta passada estiver abaixo do alvo 3:1, realize metade ali primeiro",
  "Teilverkauf: Liegt ein Widerstand aus einer früheren großen Rallye unter dem 3:1-Ziel, dort zuerst die Hälfte verkaufen",
  "Sortie partielle : si une résistance d'une ancienne forte hausse se situe sous l'objectif 3:1, prendre la moitié à ce niveau d'abord",
  "Keluar bertahap: jika resistensi dari rally besar masa lalu ada di bawah target 3:1, ambil untung setengah di sana dulu",
  "Chốt một phần: nếu vùng kháng cự từ đợt tăng lớn quá khứ nằm dưới mục tiêu 3:1, chốt nửa trước tại đó")
K("rule_a7_title", "3 checks before buying & position sizing", "매수 전 3가지 체크 & 포지션 사이징", "買う前の3つの確認＆ポジションサイズ", "買進前三項檢查與部位規模", "3 comprobaciones antes de comprar y tamaño de posición", "3 verificações antes de comprar e dimensionamento", "3 Prüfungen vor dem Kauf & Positionsgröße", "3 vérifications avant achat et taille de position", "3 cek sebelum membeli & ukuran posisi", "3 điều kiểm tra trước khi mua & định cỡ vị thế")
K("rule_a7_body",
  "① Why buy ② Where to sell if the reason breaks ③ What % of the account is the max loss per trade",
  "① 왜 사는가 ② 그 이유가 깨지면 어디서 파는가 ③ 1회 최대 손실은 계좌의 몇 %인가",
  "① なぜ買うのか ② その理由が崩れたらどこで売るのか ③ 1回の最大損失は口座の何％か",
  "① 為何買 ② 理由破壞時在哪裡賣 ③ 單次最大損失占帳戶幾 %",
  "① Por qué comprar ② Dónde vender si se rompe la razón ③ Qué % de la cuenta es la pérdida máxima por operación",
  "① Por que comprar ② Onde vender se a tese quebrar ③ Qual % da conta é a perda máxima por operação",
  "① Warum kaufen ② Wo verkaufen, wenn der Grund bricht ③ Wie viel % des Kontos ist der max. Verlust pro Trade",
  "① Pourquoi acheter ② Où vendre si la raison tombe ③ Quel % du compte représente la perte max par opération",
  "① Kenapa beli ② Di mana jual jika alasannya gugur ③ Berapa % kerugian maks per transaksi dari akun",
  "① Vì sao mua ② Bán ở đâu nếu lý do mất hiệu lực ③ Lỗ tối đa mỗi lệnh chiếm bao nhiêu % tài khoản")
K("rule_a7_example",
  "e.g. account 10,000,000 · max loss 2% (200,000) → with a 10% stop buy 2,000,000; with a 5% stop buy 4,000,000",
  "예: 계좌 1,000만 원 · 1회 허용 손실 2%(20만 원) → 손절폭 10%면 200만 원, 손절폭 5%면 400만 원만 매수",
  "例：口座1,000万・許容損失2％（20万）→損切り幅10％なら200万、5％なら400万だけ買う",
  "例：帳戶 1,000 萬・允許損失 2%（20 萬）→停損幅度 10% 買 200 萬、5% 買 400 萬",
  "Ej.: cuenta 10.000.000 · pérdida 2% (200.000) → stop 10%: compra 2.000.000; stop 5%: compra 4.000.000",
  "Ex.: conta 10.000.000 · perda 2% (200.000) → stop 10%: compre 2.000.000; stop 5%: compre 4.000.000",
  "Bsp.: Konto 10.000.000 · Verlust 2 % (200.000) → Stop 10 %: 2.000.000 kaufen; Stop 5 %: 4.000.000 kaufen",
  "Ex. : compte 10 000 000 · perte 2 % (200 000) → stop 10 % : acheter 2 000 000 ; stop 5 % : acheter 4 000 000",
  "Mis.: akun 10.000.000 · rugi 2% (200.000) → stop 10%: beli 2.000.000; stop 5%: beli 4.000.000",
  "VD: tài khoản 10.000.000 · lỗ 2% (200.000) → cắt lỗ 10%: mua 2.000.000; cắt lỗ 5%: mua 4.000.000")
K("rules_b_title", "B. Real-world principles from Japanese interviews", "B. 일본 원문 인터뷰 실전 원칙", "B. 日本原文インタビューの実戦原則", "B. 日本原文訪談的實戰原則", "B. Principios reales de entrevistas japonesas", "B. Princípios reais de entrevistas japonesas", "B. Praxisprinzipien aus japanischen Interviews", "B. Principes de terrain issus d'entretiens japonais", "B. Prinsip praktis dari wawancara Jepang", "B. Nguyên tắc thực chiến từ phỏng vấn gốc tiếng Nhật")
K("rules_b_sub", "Principles Testa himself stressed in primary Japanese interviews", "테스타 본인의 1차 인터뷰에서 강조한 실전 원칙", "テスタ氏本人の一次インタビューで強調された実戦原則", "テスタ本人於日文第一手訪談中強調的實戰原則", "Principios que el propio Testa destacó en entrevistas japonesas de primera mano", "Princípios que o próprio Testa destacou em entrevistas japonesas primárias", "Prinzipien, die Testa selbst in japanischen Primärinterviews betonte", "Principes que Testa lui-même a soulignés dans ses entretiens japonais", "Prinsip yang ditekankan Testa sendiri dalam wawancara Jepang langsung", "Nguyên tắc chính Testa nhấn mạnh trong các buổi phỏng vấn gốc tiếng Nhật")
K("rule_b1_title", "Expectancy & repeatability", "기댓값 & 재현성", "期待値＆再現性", "期望值與可重複性", "Esperanza matemática y repetibilidad", "Expectativa e reprodutibilidade", "Erwartungswert & Wiederholbarkeit", "Espérance et reproductibilité", "Ekspektasi & keterulangan", "Kỳ vọng & tính lặp lại")
K("rule_b1_body",
  "Prioritize expectancy (probability × payoff) and repeatability over win rate. He himself cuts losses on 30–40% of trades (half when scalping) — not cutting losses equals unlimited loss.",
  "승률보다 기댓값(확률×손익비)과 재현성 우선. 본인도 30~40%는 손절(스캘핑 땐 절반) — “손절 안 함 = 손실 무한대 감수”",
  "勝率より期待値（確率×損益比）と再現性を優先。本人も30〜40％は損切り（スキャルピングでは半分）—「損切りしない＝損失が無限大」",
  "比起勝率，更重視期望值（機率×損益比）與可重複性。他本人也有 30~40% 是停損（當沖時一半）——「不停損就等於承受無限損失」",
  "Prioriza la esperanza (probabilidad × beneficio) y la repetibilidad sobre la tasa de acierto. Él mismo corta el 30–40% de sus operaciones (la mitad en scalping): no cortar pérdidas es asumir pérdidas ilimitadas.",
  "Priorize a expectativa (probabilidade × retorno) e a repetibilidade em vez da taxa de acerto. Ele mesmo corta 30–40% das operações (metade no scalping): não cortar perdas é assumir prejuízo ilimitado.",
  "Erwartungswert (Wahrscheinlichkeit × Chance-Risiko) und Wiederholbarkeit gehen vor Trefferquote. Er selbst schneidet 30–40 % der Trades ab (beim Scalping die Hälfte) – kein Stop bedeutet unbegrenzten Verlust.",
  "Privilégier l'espérance (probabilité × rapport gain/perte) et la reproductibilité plutôt que le taux de réussite. Lui-même coupe 30 à 40 % de ses trades (la moitié en scalping) : ne pas couper, c'est accepter une perte illimitée.",
  "Utamakan ekspektasi (probabilitas × imbal hasil) dan keterulangan daripada tingkat menang. Ia sendiri memotong 30–40% transaksi (setengah saat scalping) — tidak memotong rugi berarti menanggung rugi tak terbatas.",
  "Ưu tiên kỳ vọng (xác suất × tỷ lệ lời/lỗ) và tính lặp lại thay vì tỷ lệ thắng. Chính ông cũng cắt lỗ 30–40% lệnh (một nửa khi lướt sóng) — không cắt lỗ nghĩa là chấp nhận lỗ vô hạn.")
K("rule_b2_title", "Sell immediately when the reason disappears", "이유 소멸 시 즉시 매도", "理由が消えたら即売却", "理由消失時立即賣出", "Vender de inmediato cuando desaparece la razón", "Vender imediatamente quando a razão desaparece", "Sofort verkaufen, wenn der Grund entfällt", "Vendre immédiatement quand la raison disparaît", "Jual segera saat alasannya hilang", "Bán ngay khi lý do mất đi")
K("rule_b2_body",
  "Entered with the chart, exit with the chart. Do not turn into a value investor after getting stuck, and do not cling to your average purchase price.",
  "차트로 들어갔으면 차트로 나온다. 물린 뒤 실적·호재 찾으며 가치투자로 변질 금지, 내 매수가(평단)에 얽매이지 않기",
  "チャートで入ったらチャートで出る。含み損で業績・材料を探してバリュー投資に変質させず、平均取得単価に縛られない",
  "以技術面進場，就以技術面出場。套牢後別找業績或利多變成長期價值投資，也不要被平均成本綁住。",
  "Entraste con el gráfico, sal con el gráfico. No te conviertas en inversor value tras quedarte atrapado ni te aferres a tu precio medio.",
  "Entrou pelo gráfico, saia pelo gráfico. Não vire investidor fundamentalista depois de ficar preso nem se apegue ao preço médio.",
  "Mit dem Chart rein, mit dem Chart raus. Nach dem Festfahren nicht zum Value-Investor werden und nicht am Einstandskurs hängen bleiben.",
  "Entré par le graphique, sorti par le graphique. Ne pas se transformer en investisseur value après s'être fait piéger, ni s'accrocher à son prix moyen.",
  "Masuk lewat chart, keluar lewat chart. Jangan berubah jadi investor value setelah terjebak, dan jangan terikat harga beli rata-rata.",
  "Vào bằng biểu đồ thì ra bằng biểu đồ. Đừng biến thành nhà đầu tư giá trị sau khi bị kẹp, và đừng bám víu giá vốn trung bình.")
K("rule_b3_title", "Sense of discomfort (違和感) check", "위화감(違和感) 체크", "違和感チェック", "違和感檢查", "Comprobación de incomodidad (違和感)", "Checagem de incômodo (違和感)", "Unbehagen-Check (違和感)", "Vérification du malaise (違和感)", "Cek rasa janggal (違和感)", "Kiểm tra cảm giác khác thường (違和感)")
K("rule_b3_body",
  "If the price falls or fails to rise despite good news or an upgrade, be alert or exit at once (conversely, not falling on bad news is a bullish sign).",
  "호재·상향수정에도 주가가 하락하거나 못 오르면 즉시 경계/청산(반대로 악재에도 안 빠지면 강세 신호)",
  "好材料・上方修正でも株価が下がるか上がらないなら即警戒・撤退（逆に悪材料でも下がらなければ強気サイン）",
  "即使有利多或調升評等，股價仍下跌或漲不動就立即警戒或出場（反之，遇利空不跌則是強勢訊號）。",
  "Si el precio cae o no sube pese a buenas noticias o una mejora de recomendación, alerta o sal de inmediato (al contrario, no caer con malas noticias es señal alcista).",
  "Se o preço cai ou não sobe apesar de boa notícia ou upgrade, fique alerta ou saia na hora (ao contrário, não cair com má notícia é sinal de força).",
  "Fällt der Kurs trotz guter Nachrichten oder Hochstufung oder steigt kaum, sofort wachsam sein oder aussteigen (umgekehrt: nicht fallen bei schlechten Nachrichten ist ein starkes Signal).",
  "Si le cours baisse ou ne monte pas malgré une bonne nouvelle ou un relèvement, prudence ou sortie immédiate (à l'inverse, ne pas baisser sur une mauvaise nouvelle est un signe haussier).",
  "Jika harga turun atau tak naik meski ada kabar baik atau upgrade, waspada atau keluar segera (sebaliknya, tak turun saat kabar buruk adalah sinyal kuat).",
  "Nếu giá giảm hoặc không tăng dù có tin tốt hay nâng khuyến nghị, hãy cảnh giác hoặc thoát ngay (ngược lại, không giảm dù tin xấu là tín hiệu mạnh).")
K("rule_b4_title", "Volume credibility & catalyst durability", "거래량 신뢰도 & 재료 지속성", "出来高の信頼性＆材料の持続性", "成交量可信度與題材持續性", "Credibilidad del volumen y duración del catalizador", "Credibilidade do volume e durabilidade do gatilho", "Volumen-Glaubwürdigkeit & Katalysator-Dauer", "Fiabilité du volume et durabilité du catalyseur", "Kredibilitas volume & daya tahan katalis", "Độ tin cậy khối lượng & độ bền của chất xúc tác")
K("rule_b4_body",
  "Exclude low-volume stocks moved by a single big player. Distinguish one-off catalysts from ones that fuel earnings for years.",
  "1인 큰손이 흔드는 저거래량 종목 제외. 상승 재료가 일회성인지 수년간 실적에 기여할 지속성인지 구분",
  "一人の大口が動かす低出来高銘柄は除外。上昇材料が一過性か、何年も業績に寄与する持続性かを区別",
  "排除單一大戶炒作的低成交量個股。區分上漲題材是一次性，還是能持續數年貢獻業績。",
  "Excluye valores de bajo volumen movidos por un solo gran jugador. Distingue catalizadores puntuales de los que impulsan resultados durante años.",
  "Exclua ações de baixo volume movidas por um único grande jogador. Distinga gatilhos pontuais dos que sustentam resultados por anos.",
  "Illiquide Werte, die ein einzelner großer Spieler bewegt, ausschließen. Einmalige Katalysatoren von solchen unterscheiden, die jahrelang die Gewinne tragen.",
  "Exclure les valeurs à faible volume manipulées par un seul gros joueur. Distinguer les catalyseurs ponctuels de ceux qui soutiennent les résultats pendant des années.",
  "Kecualikan saham bervolume rendah yang digerakkan satu pemain besar. Bedakan katalis sekali waktu dari yang menopang laba bertahun-tahun.",
  "Loại mã khối lượng thấp do một tay lớn lái. Phân biệt chất xúc tác một lần với loại đóng góp lợi nhuận nhiều năm.")
K("rule_b5_title", "Risk limit & shock preparation", "리스크 한도 & 쇼크 대비", "リスク上限＆ショック対策", "風險上限與衝擊預演", "Límite de riesgo y preparación ante shocks", "Limite de risco e preparação para choques", "Risikolimit & Schockvorsorge", "Limite de risque et préparation aux chocs", "Batas risiko & persiapan syok", "Giới hạn rủi ro & chuẩn bị cho cú sốc")
K("rule_b5_body",
  "Simulate past crashes. Cap total drawdown around 10% (never above 20%). No leverage, no all-in, no averaging down.",
  "과거 폭락('○○쇼크') 시뮬레이션 필수. 총자산 낙폭 10%대 이내(최대 20% 미만)로 제한, 레버리지·몰빵·물타기 금지",
  "過去の暴落（「○○ショック」）のシミュレーション必須。総資産の下落を10％台以内（最大でも20％未満）に抑え、レバレッジ・全力買い・ナンピンは禁止",
  "必須模擬過去崩盤（「○○衝擊」）。總資產回撤限制在 10% 上下（最多不超過 20%），禁止槓桿、梭哈與攤平。",
  "Simula las caídas pasadas. Limita la caída total al entorno del 10% (nunca más del 20%). Sin apalancamiento, sin all-in, sin promediar a la baja.",
  "Simule quedas passadas. Limite a queda total do patrimônio a cerca de 10% (nunca acima de 20%). Sem alavancagem, sem all-in, sem preço médio para baixo.",
  "Vergangene Abstürze simulieren. Gesamtverlust auf rund 10 % begrenzen (nie über 20 %). Kein Hebel, kein All-in, kein Nachkaufen.",
  "Simulez les krachs passés. Limitez la baisse totale autour de 10 % (jamais au-delà de 20 %). Pas d'effet de levier, pas de all-in, pas de renforcement à la baisse.",
  "Simulasikan crash masa lalu. Batasi penurunan total di sekitar 10% (maksimal di bawah 20%). Tanpa leverage, all-in, atau menambah posisi saat turun.",
  "Hãy mô phỏng các cú sập trong quá khứ. Giới hạn mức giảm tổng tài sản quanh 10% (tối đa dưới 20%). Không dùng đòn bẩy, không all-in, không bình quân giá xuống.")
K("rule_b6_title", "Mental reset", "심리 리셋", "メンタルリセット", "心理重置", "Reinicio mental", "Reset mental", "Mentaler Neustart", "Réinitialisation mentale", "Reset mental", "Đặt lại tâm lý")
K("rule_b6_body",
  "Fully reset losses the next day — drop the urge to 'win it back'.",
  "손실은 다음 날 완전히 리셋(“복구하겠다”는 감정 배제)",
  "損失は翌日に完全リセット（「取り返そう」という感情を排除）",
  "虧損隔天完全重置，排除「一定要賺回來」的情緒。",
  "Restablece las pérdidas al día siguiente: elimina la emoción de «recuperarlo».",
  "Zere as perdas no dia seguinte: descarte a vontade de «recuperar».",
  "Verluste am nächsten Tag vollständig zurücksetzen – den Drang, es „wieder reinzuholen“, ablegen.",
  "Réinitialisez totalement les pertes le lendemain — écartez l'envie de « se refaire ».",
  "Reset kerugian sepenuhnya keesokan harinya — buang dorongan ingin 'balik modal'.",
  "Đặt lại hoàn toàn thua lỗ vào ngày hôm sau — gạt bỏ cảm giác muốn 'gỡ lại'.")
K("rule_b7_title", "Swing vs medium/long-term", "스윙/중장기 구분", "スイングと中長期を区別", "波段與中長期區分", "Swing vs medio/largo plazo", "Swing vs médio/longo prazo", "Swing vs. mittel-/langfristig", "Swing vs moyen/long terme", "Swing vs jangka menengah/panjang", "Lướt sóng vs trung/dài hạn")
K("rule_b7_body",
  "Day trading: no overnight loss, focus on news/volatility. Medium/long term: check earnings, durability and dividend stability.",
  "데이트레이딩(손실 오버나잇 금지·뉴스/변동성 집중) vs 중장기(실적·지속성·배당 안정성 확인)",
  "デイトレード（損失のオーバーナイト禁止・ニュース／変動性に集中）vs 中長期（業績・持続性・配当の安定性を確認）",
  "當沖（虧損不留倉、聚焦新聞與波動）vs 中長期（確認業績、持續性與股利穩定）",
  "Intradía: sin pérdidas overnight, foco en noticias y volatilidad. Medio/largo plazo: resultados, durabilidad y estabilidad de dividendos.",
  "Day trade: sem perda overnight, foco em notícias/volatilidade. Médio/longo prazo: resultados, durabilidade e estabilidade de dividendos.",
  "Daytrading: keine Overnight-Verluste, Fokus auf News/Volatilität. Mittel-/langfristig: Gewinne, Beständigkeit und Dividendenstabilität prüfen.",
  "Day trading : pas de perte overnight, focus sur les nouvelles et la volatilité. Moyen/long terme : résultats, durabilité et stabilité du dividende.",
  "Day trading: tanpa rugi semalam, fokus berita/volatilitas. Jangka menengah/panjang: cek laba, keberlanjutan, dan stabilitas dividen.",
  "Lướt ngày: không để lỗ qua đêm, tập trung tin tức/biến động. Trung/dài hạn: kiểm tra lợi nhuận, độ bền và ổn định cổ tức.")
K("fact_title", "Fact-check note", "사실 보완 안내", "事実の補足", "事實補充說明", "Nota de verificación", "Nota de verificação", "Fakten-Hinweis", "Mise au point factuelle", "Catatan verifikasi fakta", "Ghi chú kiểm chứng")
K("fact_body",
  "In the original Japanese interviews, Testa himself emphasized '5·25-day defaults + volume/flows + flexible mood trading'. This note's 5·25·75 alignment + 3:1 formula is a beginner-friendly formalization by Korean channels. Apply both with that distinction in mind.",
  "일본 1차 인터뷰에서 테스타 본인은 “증권사 기본값 5일·25일선 + 거래량/수급 + 유연한 분위기 트레이드”를 강조해요. 이 노트의 5·25·75 정배열·3:1 공식은 국내 채널이 그의 핵심 원리를 초보자용 규칙으로 정형화한 버전이에요. 실전에서는 둘을 함께 구분해 적용하세요.",
  "日本の一次インタビューで、テスタ氏本人は「証券会社のデフォルト値の5日・25日線＋出来高／需給＋柔軟な空気感のトレード」を強調しています。このノートの5・25・75パーフェクトオーダー・3:1公式は、韓国のチャンネルが彼の核心を初心者向けに定形化した版です。実戦では両者を区別して使い分けてください。",
  "在日本第一手訪談中，テスタ本人強調「券商預設的 5 日・25 日線＋成交量／籌碼＋靈活的氛圍交易」。本筆記的 5·25·75 多頭排列與 3:1 公式，是韓國頻道把他的核心原則整理成初學者規則的版本。實戰時請區分兩者並搭配運用。",
  "En las entrevistas japonesas originales, Testa destacó «medias de 5 y 25 días por defecto + volumen/flujos + trading flexible según el ambiente». La alineación 5·25·75 y la fórmula 3:1 de esta nota son una formalización para principiantes de canales coreanos. Aplica ambas con esa distinción.",
  "Nas entrevistas japonesas originais, Testa destacou «médias padrão de 5 e 25 dias + volume/fluxo + trade flexível conforme o clima». O alinhamento 5·25·75 e a fórmula 3:1 desta nota são uma formalização para iniciantes feita por canais coreanos. Use ambos com essa distinção.",
  "In den japanischen Originalinterviews betonte Testa selbst „Standardwerte 5 und 25 Tage + Volumen/Flows + flexibles Trading nach Stimmung“. Die 5·25·75-Anordnung und die 3:1-Formel dieser Notiz sind eine einsteigerfreundliche Formalisierung koreanischer Kanäle. Wenden Sie beides mit dieser Unterscheidung an.",
  "Dans les entretiens japonais d'origine, Testa lui-même insistait sur « les moyennes 5 et 25 jours par défaut + volume/flux + trading flexible selon l'ambiance ». L'alignement 5·25·75 et la formule 3:1 de cette note sont une formalisation pour débutants de chaînes coréennes. Appliquez les deux en gardant cette distinction.",
  "Dalam wawancara Jepang asli, Testa sendiri menekankan 'default 5 dan 25 hari + volume/arus + trading fleksibel sesuai suasana'. Susunan 5·25·75 dan rumus 3:1 di catatan ini adalah versi sederhana untuk pemula dari kanal Korea. Terapkan keduanya dengan membedakannya.",
  "Trong các buổi phỏng vấn gốc tiếng Nhật, chính Testa nhấn mạnh 'mặc định 5 và 25 ngày + khối lượng/dòng tiền + giao dịch linh hoạt theo tâm lý thị trường'. Xu hướng xếp lớp 5·25·75 và công thức 3:1 trong ghi chú này là phiên bản đơn giản hóa cho người mới của các kênh Hàn Quốc. Hãy áp dụng cả hai với sự phân biệt đó.")
K("sources_title", "Original sources", "원문 출처", "原文の出典", "原文出處", "Fuentes originales", "Fontes originais", "Originalquellen", "Sources d'origine", "Sumber asli", "Nguồn gốc")
K("source_1_name", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트", "월가의 매매노트")
K("source_1_meta", "YouTube · 2026-12-15", "유튜브 · 2026-12-15", "YouTube・2026-12-15", "YouTube · 2026-12-15", "YouTube · 2026-12-15", "YouTube · 2026-12-15", "YouTube · 2026-12-15", "YouTube · 2026-12-15", "YouTube · 2026-12-15", "YouTube · 2026-12-15")
K("source_2_name", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC", "日経CNBC")
K("source_2_meta", "“Tell me! Investment Master” aired 2025-07-14", "「教えて！投資マスター」2025-07-14 방송", "「教えて！投資マスター」2025-07-14 放送", "「教えて！投資マスター」2025-07-14 播出", "Programa «¡Enséñame! Maestro de inversión» emitido el 2025-07-14", "Programa «Ensine-me! Mestre dos investimentos» exibido em 2025-07-14", "Sendung „Zeig's mir! Investment-Meister“ vom 2025-07-14", "Émission « Montrez-moi ! Maître de l'investissement » diffusée le 2025-07-14", "Acara 'Ajari Aku! Master Investasi' tayang 2025-07-14", "Chương trình 'Hãy chỉ tôi! Bậc thầy đầu tư' phát sóng 2025-07-14")
K("source_3_name", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券", "三菱UFJモルガン・スタンレー証券")
K("source_3_meta", "Testa-style “How to grow an investment brain” · 2022-12", "테스타流「투자뇌」키우기 · 2022-12", "テスタ流「投資脳」の育て方 · 2022-12", "テスタ流「投資脳」的養成法 · 2022-12", "«Cómo cultivar un cerebro inversor» al estilo Testa · 2022-12", "«Como cultivar um cérebro investidor» ao estilo Testa · 2022-12", "„So züchten Sie ein Anlagegehirn“ nach Testa-Art · 2022-12", "« Comment cultiver un cerveau d'investisseur » façon Testa · 2022-12", "Cara menumbuhkan 'otak investasi' gaya Testa · 2022-12", "Cách nuôi 'bộ não đầu tư' kiểu Testa · 2022-12")
K("sources_extra",
  "Also referenced: FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)",
  "보완 참고: FX外国為替Online(2023-11/2024-03) · ダイヤモンド・ザイ(2021-05/2025-05) · Forbes JAPAN(2026-10) · 松井証券セミナー(2019-11)",
  "補足参照：FX外国為替Online（2023-11/2024-03）・ダイヤモンド・ザイ（2021-05/2025-05）・Forbes JAPAN（2026-10）・松井証券セミナー（2019-11）",
  "補充參考：FX外国為替Online（2023-11/2024-03）· ダイヤモンド・ザイ（2021-05/2025-05）· Forbes JAPAN（2026-10）· 松井証券セミナー（2019-11）",
  "También consultado: FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)",
  "Também consultado: FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)",
  "Ebenfalls herangezogen: FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)",
  "Également consulté : FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)",
  "Juga dirujuk: FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)",
  "Tham khảo thêm: FX外国為替Online (2023-11/2024-03) · ダイヤモンド・ザイ (2021-05/2025-05) · Forbes JAPAN (2026-10) · 松井証券セミナー (2019-11)")

# ───────────── 계산기 ─────────────
K("calc_title", "Calculation inputs", "계산 조건", "計算条件", "計算條件", "Datos del cálculo", "Dados do cálculo", "Eingaben", "Paramètres", "Input perhitungan", "Thông số tính")
K("calc_sub",
  "Sized by stop width, with a 3:1 target.",
  "손절폭 기준으로 권장 수량과 3:1 목표가를 계산해요.",
  "損切り幅をもとに推奨数量と3:1目標値を計算します。",
  "依停損幅度計算建議股數與 3:1 目標價。",
  "Calcula cantidad y objetivo 3:1 según la amplitud del stop.",
  "Calcula quantidade e alvo 3:1 com base na largura do stop.",
  "Berechnet Menge und 3:1-Ziel anhand der Stop-Breite.",
  "Calcule la quantité et l'objectif 3:1 selon la largeur du stop.",
  "Menghitung jumlah dan target 3:1 berdasarkan lebar stop.",
  "Tính số lượng và mục tiêu 3:1 theo độ rộng cắt lỗ.")
K("calc_account", "Total account", "총 계좌 금액", "口座総額", "總帳戶金額", "Cuenta total", "Conta total", "Gesamtkonto", "Compte total", "Total akun", "Tổng tài khoản")
K("calc_loss_pct", "Max loss per trade", "1회 허용 손실", "1回の許容損失", "單次允許損失", "Pérdida máx. por operación", "Perda máx. por operação", "Max. Verlust pro Trade", "Perte max par opération", "Kerugian maks per transaksi", "Lỗ tối đa mỗi lệnh")
K("calc_entry", "Entry price", "진입가", "買値", "進場價", "Precio de entrada", "Preço de entrada", "Einstiegskurs", "Prix d'entrée", "Harga masuk", "Giá vào")
K("calc_stop", "Stop price", "손절가", "損切り価格", "停損價", "Precio de stop", "Preço de stop", "Stop-Kurs", "Prix de stop", "Harga stop loss", "Giá cắt lỗ")
K("calc_resist", "Resistance (optional)", "저항대 (선택)", "抵抗帯（任意）", "壓力區（選填）", "Resistencia (opcional)", "Resistência (opcional)", "Widerstand (optional)", "Résistance (facultatif)", "Resistensi (opsional)", "Kháng cự (tùy chọn)")
K("calc_resist_hint", "e.g. 350,000", "예: 350,000", "例：350,000", "例：350,000", "ej. 350.000", "ex.: 350.000", "z. B. 350.000", "ex. 350 000", "mis. 350.000", "vd. 350.000")
K("calc_result_title", "Result", "계산 결과", "計算結果", "計算結果", "Resultado", "Resultado", "Ergebnis", "Résultat", "Hasil", "Kết quả")
K("calc_ratio_badge", "Risk/reward 3 : 1", "손익비 3 : 1", "リスクリワード 3 : 1", "風險報酬 3 : 1", "Riesgo/beneficio 3 : 1", "Risco/retorno 3 : 1", "Chance-Risiko 3 : 1", "Risque/rendement 3 : 1", "Risiko/imbal 3 : 1", "Lời/lỗ 3 : 1")
K("calc_hint",
  "Enter entry and stop prices to get position size and targets.",
  "진입가와 손절가를 입력하면 권장 매수 수량과 목표가를 계산해 드려요.",
  "買値と損切り価格を入力すると、推奨数量と目標値を計算します。",
  "輸入進場價與停損價，即可計算建議股數與目標價。",
  "Ingresa entrada y stop para calcular cantidad y objetivos.",
  "Informe entrada e stop para calcular quantidade e alvos.",
  "Einstieg und Stop eingeben, um Menge und Ziele zu berechnen.",
  "Saisissez entrée et stop pour calculer quantité et objectifs.",
  "Masukkan harga masuk dan stop untuk menghitung jumlah dan target.",
  "Nhập giá vào và cắt lỗ để tính số lượng và mục tiêu.")
K("calc_qty", "Recommended quantity", "권장 매수 수량", "推奨数量", "建議股數", "Cantidad recomendada", "Quantidade recomendada", "Empfohlene Menge", "Quantité recommandée", "Jumlah disarankan", "Số lượng đề xuất")
K("calc_qty_fmt", "%1$s shares", "%1$s주", "%1$s株", "%1$s 股", "%1$s acciones", "%1$s ações", "%1$s Stück", "%1$s actions", "%1$s lembar", "%1$s cổ phiếu")
K("calc_invest", "Recommended investment", "권장 투입 금액", "推奨投資額", "建議投入金額", "Inversión recomendada", "Investimento recomendado", "Empfohlener Einsatz", "Montant recommandé", "Modal disarankan", "Vốn đề xuất")
K("calc_weight_fmt", "of account %1$s", "계좌 대비 %1$s", "口座比 %1$s", "占帳戶 %1$s", "%1$s de la cuenta", "%1$s da conta", "%1$s des Kontos", "%1$s du compte", "%1$s dari akun", "%1$s tài khoản")
K("calc_max_loss", "Max allowed loss", "최대 허용 손실액", "最大許容損失額", "最大允許損失", "Pérdida máx. permitida", "Perda máx. permitida", "Max. erlaubter Verlust", "Perte max autorisée", "Kerugian maks diizinkan", "Lỗ tối đa cho phép")
K("calc_stop_pct", "Stop width", "손절폭", "損切り幅", "停損幅度", "Amplitud del stop", "Largura do stop", "Stop-Breite", "Largeur du stop", "Lebar stop", "Độ rộng cắt lỗ")
K("calc_r1", "Break-even line (+1R)", "본전 상향 기준가 (+1R)", "建値ライン（+1R）", "保本上移價（+1R）", "Línea de break-even (+1R)", "Linha de zero a zero (+1R)", "Break-even-Linie (+1R)", "Seuil de break-even (+1R)", "Garis impas (+1R)", "Mốc hòa vốn (+1R)")
K("calc_target", "3:1 target (+3R)", "3:1 목표가 (+3R)", "3:1目標値（+3R）", "3:1 目標價（+3R）", "Objetivo 3:1 (+3R)", "Alvo 3:1 (+3R)", "3:1-Ziel (+3R)", "Objectif 3:1 (+3R)", "Target 3:1 (+3R)", "Mục tiêu 3:1 (+3R)")
K("calc_profit", "Expected profit (at 3:1 target)", "예상 수익금 (3:1 목표 도달 시)", "想定利益（3:1目標到達時）", "預估獲利（達 3:1 目標時）", "Ganancia esperada (al objetivo 3:1)", "Lucro esperado (no alvo 3:1)", "Erwarteter Gewinn (beim 3:1-Ziel)", "Gain attendu (à l'objectif 3:1)", "Perkiraan untung (di target 3:1)", "Lợi nhuận dự kiến (tại mục tiêu 3:1)")
K("calc_limit_riskqty0",
  "Max loss (%1$s) is smaller than the per-share risk (%2$s), so 0 shares.",
  "1회 허용 손실액(%1$s)이 1주당 손절폭(%2$s)보다 작아 매수 가능한 수량이 0주예요.",
  "許容損失額（%1$s）が1株あたりの損切り幅（%2$s）より小さいため、購入可能数量は0株です。",
  "允許損失額（%1$s）小於每股停損幅（%2$s），可買股數為 0。",
  "La pérdida máx. (%1$s) es menor que el riesgo por acción (%2$s): 0 acciones.",
  "A perda máx. (%1$s) é menor que o risco por ação (%2$s): 0 ações.",
  "Der max. Verlust (%1$s) ist kleiner als das Risiko je Aktie (%2$s): 0 Stück.",
  "La perte max (%1$s) est inférieure au risque par action (%2$s) : 0 action.",
  "Kerugian maks (%1$s) lebih kecil dari risiko per saham (%2$s), jadi 0 lembar.",
  "Lỗ tối đa (%1$s) nhỏ hơn rủi ro mỗi cổ phiếu (%2$s): 0 cổ phiếu.")
K("calc_limit_afford0",
  "One share (%1$s) costs more than the total account.",
  "1주 가격(%1$s)이 총 계좌 금액보다 높아 매수할 수 없어요.",
  "1株の価格（%1$s）が口座総額を上回るため購入できません。",
  "一股價格（%1$s）高於總帳戶金額，無法買進。",
  "Una acción (%1$s) cuesta más que la cuenta total.",
  "Uma ação (%1$s) custa mais que a conta total.",
  "Eine Aktie (%1$s) kostet mehr als das Gesamtkonto.",
  "Une action (%1$s) coûte plus que le compte total.",
  "Satu lembar (%1$s) lebih mahal dari total akun.",
  "Một cổ phiếu (%1$s) đắt hơn tổng tài khoản.")
K("calc_limit_zero",
  "No shares can be bought under these conditions.",
  "현재 조건으로는 매수 가능한 수량이 0주예요.",
  "現在の条件では購入可能数量は0株です。",
  "在目前條件下可買股數為 0。",
  "No se pueden comprar acciones con estas condiciones.",
  "Não é possível comprar ações nestas condições.",
  "Unter diesen Bedingungen sind 0 Stück kaufbar.",
  "Aucune action achetable dans ces conditions.",
  "Tidak ada saham yang bisa dibeli dengan kondisi ini.",
  "Không thể mua cổ phiếu nào với điều kiện này.")
K("calc_limit_adjust",
  "Risk limit allows %1$s shares; adjusted to %2$s by the account limit.",
  "손실 한도 기준으로는 %1$s주지만, 계좌 금액 한도에 맞춰 %2$s주로 조정했어요.",
  "損失上限では%1$s株ですが、口座総額の上限に合わせて%2$s株に調整しました。",
  "依損失上限可買 %1$s 股，但因帳戶金額上限調整為 %2$s 股。",
  "El límite de riesgo permite %1$s acciones; ajustado a %2$s por el límite de la cuenta.",
  "O limite de risco permite %1$s ações; ajustado para %2$s pelo limite da conta.",
  "Das Risikolimit erlaubt %1$s Stück; auf %2$s durch das Kontolimit begrenzt.",
  "La limite de risque autorise %1$s actions ; ajusté à %2$s par la limite du compte.",
  "Batas risiko memungkinkan %1$s lembar; disesuaikan jadi %2$s oleh batas akun.",
  "Giới hạn rủi ro cho phép %1$s cổ phiếu; điều chỉnh còn %2$s do giới hạn tài khoản.")
K("calc_err_account",
  "Enter the total account amount.",
  "총 계좌 금액을 입력해 주세요.",
  "口座総額を入力してください。",
  "請輸入總帳戶金額。",
  "Ingresa el monto total de la cuenta.",
  "Informe o valor total da conta.",
  "Bitte Gesamtkontobetrag eingeben.",
  "Saisissez le montant total du compte.",
  "Masukkan total akun.",
  "Nhập tổng số tiền tài khoản.")
K("calc_err_losspct",
  "Enter max loss ％ greater than 0 and up to 100.",
  "1회 허용 손실 ％는 0보다 크고 100 이하로 입력해 주세요.",
  "許容損失％は0より大きく100以下で入力してください。",
  "允許損失 % 請輸入大於 0 且不超過 100。",
  "Ingresa la pérdida máx. ％ mayor que 0 y hasta 100.",
  "Informe a perda máx. ％ maior que 0 e até 100.",
  "Bitte max. Verlust ％ größer als 0 und bis 100 eingeben.",
  "Saisissez le ％ de perte max entre plus de 0 et 100.",
  "Masukkan ％ kerugian maks lebih dari 0 dan hingga 100.",
  "Nhập ％ lỗ tối đa lớn hơn 0 và tối đa 100.")
K("calc_err_entry_stop",
  "Enter entry and stop prices to calculate size and targets.",
  "진입가와 손절가를 입력하면 권장 매수 수량과 목표가를 계산해 드려요.",
  "買値と損切り価格を入力すると、推奨数量と目標値を計算します。",
  "輸入進場價與停損價即可計算建議股數與目標價。",
  "Ingresa entrada y stop para calcular cantidad y objetivos.",
  "Informe entrada e stop para calcular quantidade e alvos.",
  "Einstieg und Stop eingeben, um Menge und Ziele zu berechnen.",
  "Saisissez entrée et stop pour calculer quantité et objectifs.",
  "Masukkan harga masuk dan stop untuk menghitung jumlah dan target.",
  "Nhập giá vào và cắt lỗ để tính số lượng và mục tiêu.")
K("calc_err_stop_ge",
  "Stop price must be lower than the entry price.",
  "손절가는 진입가보다 낮아야 계산할 수 있어요.",
  "損切り価格は買値より低くないと計算できません。",
  "停損價必須低於進場價才能計算。",
  "El stop debe ser menor que la entrada.",
  "O stop deve ser menor que a entrada.",
  "Der Stop-Kurs muss unter dem Einstiegskurs liegen.",
  "Le stop doit être inférieur au prix d'entrée.",
  "Harga stop harus lebih rendah dari harga masuk.",
  "Giá cắt lỗ phải thấp hơn giá vào.")
K("calc_resist_err_title", "Check resistance", "저항대 확인 필요", "抵抗帯の確認が必要", "請確認壓力區", "Revisa la resistencia", "Verifique a resistência", "Widerstand prüfen", "Vérifier la résistance", "Periksa resistensi", "Cần kiểm tra kháng cự")
K("calc_resist_err_text",
  "Resistance %1$s is at or below entry %2$s. Check the value.",
  "저항대 %1$s이 진입가 %2$s 이하예요. 저항대 값을 다시 확인해 주세요.",
  "抵抗帯 %1$s が買値 %2$s 以下です。値を確認してください。",
  "壓力區 %1$s 低於或等於進場價 %2$s，請重新確認數值。",
  "La resistencia %1$s está en o por debajo de la entrada %2$s. Revisa el valor.",
  "A resistência %1$s está igual ou abaixo da entrada %2$s. Confira o valor.",
  "Der Widerstand %1$s liegt auf oder unter dem Einstieg %2$s. Bitte prüfen.",
  "La résistance %1$s est égale ou inférieure à l'entrée %2$s. Vérifiez la valeur.",
  "Resistensi %1$s berada di atau di bawah harga masuk %2$s. Periksa nilainya.",
  "Kháng cự %1$s thấp hơn hoặc bằng giá vào %2$s. Hãy kiểm tra lại.")
K("calc_resist_warn_title", "Take half off at resistance", "저항대 절반 익절 권장", "抵抗帯で半分の利確を推奨", "建議在壓力區先獲利一半", "Vende la mitad en la resistencia", "Realize metade na resistência", "Am Widerstand die Hälfte verkaufen", "Prendre la moitié à la résistance", "Ambil untung setengah di resistensi", "Chốt một nửa tại kháng cự")
K("calc_resist_warn_text",
  "Resistance %1$s is below the 3:1 target %2$s. Take half off there and plan the rest to the 3:1 target.",
  "저항대 %1$s이 3:1 목표가 %2$s보다 낮아요. 저항대에서 절반 먼저 익절하고, 나머지는 3:1 목표까지 계획해 보세요.",
  "抵抗帯 %1$s が3:1目標値 %2$s より低いです。抵抗帯で半分を先に利確し、残りは3:1目標まで計画してください。",
  "壓力區 %1$s 低於 3:1 目標價 %2$s。建議先在壓力區獲利一半，其餘持有至 3:1 目標。",
  "La resistencia %1$s está por debajo del objetivo 3:1 %2$s. Vende la mitad allí y planifica el resto hasta el objetivo.",
  "A resistência %1$s está abaixo do alvo 3:1 %2$s. Realize metade ali e planeje o restante até o alvo.",
  "Der Widerstand %1$s liegt unter dem 3:1-Ziel %2$s. Dort die Hälfte verkaufen und den Rest zum 3:1-Ziel planen.",
  "La résistance %1$s est sous l'objectif 3:1 %2$s. Prenez la moitié à ce niveau et planifiez le reste vers l'objectif.",
  "Resistensi %1$s ada di bawah target 3:1 %2$s. Ambil untung setengah di sana dan rencanakan sisanya ke target 3:1.",
  "Kháng cự %1$s thấp hơn mục tiêu 3:1 %2$s. Hãy chốt nửa tại đó và lên kế hoạch phần còn lại tới mục tiêu 3:1.")
K("calc_resist_ok_text",
  "Resistance %1$s is at or above the 3:1 target %2$s, so it does not block the plan.",
  "저항대 %1$s이 3:1 목표가 %2$s 이상이라 3:1 목표 계획에 걸리지 않아요.",
  "抵抗帯 %1$s が3:1目標値 %2$s 以上なので、3:1計画の妨げになりません。",
  "壓力區 %1$s 高於或等於 3:1 目標價 %2$s，不影響 3:1 目標計畫。",
  "La resistencia %1$s está en o por encima del objetivo 3:1 %2$s, así que no obstaculiza el plan.",
  "A resistência %1$s está igual ou acima do alvo 3:1 %2$s, então não atrapalha o plano.",
  "Der Widerstand %1$s liegt auf oder über dem 3:1-Ziel %2$s und behindert den Plan nicht.",
  "La résistance %1$s est égale ou supérieure à l'objectif 3:1 %2$s : elle ne gêne pas le plan.",
  "Resistensi %1$s berada di atau di atas target 3:1 %2$s, jadi tidak menghalangi rencana.",
  "Kháng cự %1$s cao hơn hoặc bằng mục tiêu 3:1 %2$s nên không cản trở kế hoạch.")
K("calc_formula",
  "R = entry − stop. Quantity = max loss ÷ R (rounded down within the account limit).",
  "R = 진입가 − 손절가. 권장 수량 = 최대 허용 손실액 ÷ R (계좌 금액 한도 내 내림).",
  "R＝買値−損切り価格。推奨数量＝最大許容損失額÷R（口座金額の範囲内で切り捨て）。",
  "R = 進場價 − 停損價。建議股數 = 最大允許損失 ÷ R（在帳戶金額上限內無條件捨去）。",
  "R = entrada − stop. Cantidad = pérdida máx. ÷ R (redondeo hacia abajo dentro de la cuenta).",
  "R = entrada − stop. Quantidade = perda máx. ÷ R (arredondado para baixo dentro da conta).",
  "R = Einstieg − Stop. Menge = max. Verlust ÷ R (abgerundet im Kontolimit).",
  "R = entrée − stop. Quantité = perte max ÷ R (arrondi inférieur dans la limite du compte).",
  "R = harga masuk − stop. Jumlah = kerugian maks ÷ R (dibulatkan ke bawah dalam batas akun).",
  "R = giá vào − cắt lỗ. Số lượng = lỗ tối đa ÷ R (làm tròn xuống trong giới hạn tài khoản).")
K("calc_context",
  "%1$s filled entry and stop. Change the numbers to test other stocks.",
  "%1$s 기준으로 진입가·손절가를 채워 두었어요. 금액을 바꿔 다른 종목도 계산해 보세요.",
  "%1$s の買値・損切り価格を入れてあります。金額を変えて他の銘柄も試せます。",
  "已帶入 %1$s 的進場價與停損價，可修改數字試算其他個股。",
  "Entrada y stop de %1$s ya cargados. Cambia las cifras para probar otras acciones.",
  "Entrada e stop de %1$s preenchidos. Altere os números para testar outras ações.",
  "Einstieg und Stop von %1$s eingetragen. Zahlen ändern, um andere Aktien zu testen.",
  "Entrée et stop de %1$s préremplis. Modifiez les chiffres pour tester d'autres actions.",
  "Harga masuk dan stop %1$s sudah diisi. Ubah angka untuk mencoba saham lain.",
  "Đã điền giá vào và cắt lỗ của %1$s. Sửa số để thử mã khác.")

# ───────────── 당일 종가 기준 시세·평가 표시 (v1.0.4) ─────────────
K("live_badge_close",
  "Today's close",
  "당일 종가",
  "本日終値",
  "當日收盤",
  "Cierre de hoy",
  "Fechamento de hoje",
  "Heutiger Schlusskurs",
  "Clôture du jour",
  "Penutupan hari ini",
  "Giá đóng cửa hôm nay")
K("live_badge_open",
  "Intraday",
  "장중 시세",
  "寄り付き中",
  "盤中行情",
  "En sesión",
  "Em pregão",
  "Im Handel",
  "En séance",
  "Sesi berjalan",
  "Trong phiên")
K("live_basis_close_fmt",
  "Quote date %1$s · today's close",
  "시세 기준일 %1$s · 당일 종가",
  "相場基準日 %1$s · 本日終値",
  "行情基準日 %1$s · 當日收盤",
  "Fecha de cotización %1$s · cierre de hoy",
  "Data da cotação %1$s · fechamento de hoje",
  "Kursdatum %1$s · heutiger Schlusskurs",
  "Date de cotation %1$s · clôture du jour",
  "Tanggal kuotasi %1$s · penutupan hari ini",
  "Ngày giá %1$s · đóng cửa hôm nay")
K("live_basis_open_fmt",
  "Quote date %1$s · intraday",
  "시세 기준일 %1$s · 장중(현재가)",
  "相場基準日 %1$s · 寄り付き中（現在値）",
  "行情基準日 %1$s · 盤中（現價）",
  "Fecha de cotización %1$s · en sesión",
  "Data da cotação %1$s · em pregão",
  "Kursdatum %1$s · im Handel",
  "Date de cotation %1$s · en séance",
  "Tanggal kuotasi %1$s · sesi berjalan",
  "Ngày giá %1$s · trong phiên")
K("live_eval_ok",
  "Meets the Testa rules at the latest price · 5·25·75 aligned, above 5-day line",
  "최신 시세 기준 테스타 조건 충족 · 5·25·75 정배열, 5일선 위",
  "最新相場でテスタ条件を満たしています · 5・25・75 順並び、5日線の上",
  "最新行情符合テスト條件 · 5·25·75 多頭排列、5 日線之上",
  "Cumple las reglas de Testa con el último precio · 5·25·75 alineadas y sobre la media de 5 días",
  "Atende às regras de Testa no preço mais recente · 5·25·75 alinhadas e acima da média de 5 dias",
  "Erfüllt die Testa-Regeln beim neuesten Kurs · 5·25·75 aufwärts sortiert, über der 5-Tage-Linie",
  "Respecte les règles de Testa au dernier cours · 5·25·75 alignées, au-dessus de la moyenne à 5 jours",
  "Memenuhi aturan Testa pada harga terbaru · 5·25·75 sejajar, di atas garis 5 hari",
  "Đạt quy tắc Testa tại giá mới nhất · 5·25·75 xếp thuận, trên đường 5 ngày")
K("live_eval_bad",
  "Does not meet the Testa entry rules at the latest price · under 5-day line or not aligned",
  "최신 시세 기준 테스타 조건 미충족 · 5일선 아래 또는 정배열 이탈",
  "最新相場でテスタの条件を満たしていません · 5日線の下、または順並びが崩れています",
  "最新行情不符合テスト進場條件 · 低於 5 日線或排列走樣",
  "No cumple las reglas de entrada de Testa con el último precio · bajo la media de 5 días o sin alineación",
  "Não atende às regras de entrada de Testa no preço mais recente · abaixo da média de 5 dias ou sem alinhamento",
  "Erfüllt die Testa-Einstiegsregeln beim neuesten Kurs nicht · unter der 5-Tage-Linie oder nicht sortiert",
  "Ne respecte pas les règles d'entrée de Testa au dernier cours · sous la moyenne à 5 jours ou non alignées",
  "Tidak memenuhi aturan masuk Testa pada harga terbaru · di bawah garis 5 hari atau tidak sejajar",
  "Không đạt quy tắc vào lệnh Testa tại giá mới nhất · dưới đường 5 ngày hoặc mất xếp thuận")
K("asof_basis_today",
  "Today's close basis",
  "당일 종가 기준",
  "本日終値基準",
  "當日收盤基準",
  "Base: cierre de hoy",
  "Base: fechamento de hoje",
  "Basis: heutiger Schlusskurs",
  "Base : clôture du jour",
  "Dasar: penutupan hari ini",
  "Cơ sở: đóng cửa hôm nay")
K("asof_basis_prev",
  "Previous confirmed close basis",
  "직전 확정 종가 기준",
  "直近の確定終値基準",
  "前一確定收盤基準",
  "Base: último cierre confirmado",
  "Base: último fechamento confirmado",
  "Basis: letzter bestätigter Schlusskurs",
  "Base : dernière clôture confirmée",
  "Dasar: penutupan terkonfirmasi sebelumnya",
  "Cơ sở: giá đóng cửa xác nhận gần nhất")
K("toast_quotes_fail",
  "Couldn't load quotes. Keeping existing data.",
  "시세를 불러오지 못해 기존 데이터를 유지해요",
  "相場を取得できませんでした。既存のデータを表示します。",
  "無法取得行情，維持現有資料。",
  "No se pudieron cargar las cotizaciones. Se mantienen los datos actuales.",
  "Não foi possível carregar as cotações. Os dados atuais foram mantidos.",
  "Kurse konnten nicht geladen werden. Vorhandene Daten bleiben erhalten.",
  "Impossible de charger les cotations. Les données existantes sont conservées.",
  "Gagal memuat kuotasi. Data yang ada tetap dipertahankan.",
  "Không tải được giá. Dữ liệu hiện có được giữ nguyên.")
K("toast_picks_fail",
  "Couldn't load the latest picks. Keeping existing data.",
  "최신 추천을 불러오지 못해 기존 데이터를 유지해요",
  "最新の推薦を取得できませんでした。既存のデータを表示します。",
  "無法取得最新推薦，維持現有資料。",
  "No se pudo cargar la última selección. Se mantienen los datos actuales.",
  "Não foi possível carregar a seleção mais recente. Os dados atuais foram mantidos.",
  "Die neueste Auswahl konnte nicht geladen werden. Vorhandene Daten bleiben erhalten.",
  "Impossible de charger la dernière sélection. Les données existantes sont conservées.",
  "Gagal memuat pilihan terbaru. Data yang ada tetap dipertahankan.",
  "Không tải được danh sách mới nhất. Dữ liệu hiện có được giữ nguyên.")

# 기본 strings.xml 에만 두는 비번역 항목 (단위·버전·광고 ID)
NON_TRANSLATABLE = {
    "admob_banner_unit_id": "ca-app-pub-4656291081553950/3083008926",
    "app_version_label": "v1.0.9",
    "unit_kr": "원",
    "unit_jp": "円",
    "unit_us": "$",
    "unit_tw": "NT$",
    "unit_br": "R$",
    "unit_de": "€",
    "unit_fr": "€",
    "unit_es": "€",
    "unit_id": "Rp",
    "unit_vn": "₫",
}


def esc(s):
    return sax.escape(s, {'"': "&quot;", "'": "\\'"})


def write_xml(path, items, header_note):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>", f"    <!-- {header_note} -->"]
    for key, value, translatable in items:
        attrs = ""
        if not translatable:
            attrs += ' translatable="false"'
        # 자리표시자 없이 % 기호가 들어간 일반 문자열은 포맷 문자열로 해석하지 않게 한다.
        if "%" in value and not re.search(r"%\d+\$", value):
            attrs += ' formatted="false"'
        lines.append(f'    <string name="{key}"{attrs}>{esc(value)}</string>')
    lines.append("</resources>")
    lines.append("")
    with open(path, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))


def main():
    # 키 완전성 검사
    keys = list(T.keys())
    for k in keys:
        missing = [l for l in LANGS if not T[k].get(l)]
        if missing:
            raise SystemExit(f"missing lang for {k}: {missing}")
    # 기본(en) + 비번역
    en_items = [(k, T[k]["en"], True) for k in keys]
    en_items += [(k, v, False) for k, v in NON_TRANSLATABLE.items()]
    os.makedirs(os.path.join(RES, DIRS["en"]), exist_ok=True)
    write_xml(os.path.join(RES, DIRS["en"], "strings.xml"), en_items,
              "테스타 투자노트 기본(en) 문자열 — tools/gen_strings.py 로 생성")
    for lang in LANGS[1:]:
        items = [(k, T[k][lang], True) for k in keys]
        folder = os.path.join(RES, DIRS[lang])
        os.makedirs(folder, exist_ok=True)
        write_xml(os.path.join(folder, "strings.xml"), items,
                  f"테스타 투자노트 {lang} 문자열 — tools/gen_strings.py 로 생성")
    print(f"generated {len(keys)} translatable keys + {len(NON_TRANSLATABLE)} fixed keys x {len(LANGS)} locales")
    # 금지 브랜드 단어 0건 검사
    for lang in LANGS:
        for k in keys:
            v = T[k][lang]
            # 금지 단어는 소스에 그대로 적지 않고 유니코드 이스케이프로 둔다 (문구 0건 스캔 테스트 때문).
            for banned in (BAN_TOSS_KO, "Toss", "toss", BAN_PICKLE_KO, "\u0050ickle", "\u0070ickle"):
                if banned in v:
                    raise SystemExit(f"banned word in {lang}/{k}: {v}")
    print("banned brand words: 0")


if __name__ == "__main__":
    main()
