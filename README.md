# 스레드 분석기 (Threads Analytics) — Android WebView APK

`mini-apps/threads-analytics/index.html`을 그대로 품은 안드로이드 WebView 앱입니다.
로컬에 Android SDK 없이 GitHub Actions(`ubuntu-latest`)에서 APK를 만드는 구성을 기준으로 합니다.

- 패키지명: `com.wonho.threadsanalytics`
- 앱 이름: `스레드 분석기`
- compileSdk / targetSdk: 34, minSdk: 24
- 버전: 1.3.0 (versionCode 4) — 🔥 인용 추천 / 📊 내 계정 분석 / 💡 터지는 공식 / ✍️ 글쓰기 탭
- 권한: INTERNET (feed.json 원격 새로고침용, 실패 시 앱 내장 데이터로 동작)
- AGP 8.5.2 · Kotlin 2.0.21 · Gradle 8.7 · JDK 17

## 구조

```
threads-analytics-apk/
├── .github/workflows/build-apk.yml        # GitHub Actions: gradle assembleDebug → artifact
├── .gitignore
├── README.md
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties   # 로컬 참고용 (jar 없음, CI는 setup-gradle 사용)
├── feed.json                              # 인기글 8건 + 인용 멘트 초안 (앱이 원격으로 읽음)
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/wonho/threadsanalytics/MainActivity.kt
        ├── assets/
        │   └── index.html                     # 미니앱 원본 그대로 (바이트 동일, 이미지 내장)
        └── res/
            ├── drawable/ic_launcher_foreground.xml
            ├── mipmap-anydpi-v26/ic_launcher.xml, ic_launcher_round.xml
            ├── mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png, ic_launcher_round.png
            └── values/{colors,strings,styles}.xml
```

## WebView 동작

- `file:///android_asset/index.html`을 전체 화면 WebView로 엽니다. JavaScript, DOM storage 사용.
- 상태바·내비게이션바 색 `#0D1117`, 앱 테마도 다크(`Theme.Material.NoActionBar`)라
  페이지의 `prefers-color-scheme: dark` 팔레트가 적용됩니다.
- `prompt:` / `pickle:` 링크(새 글 가져오기 요청·후크 다듬기 요청 버튼): 오류 페이지 대신 요청 문구를 클립보드에 복사하고
  토스트로 안내합니다. 피클 앱 안에서만 동작하던 버튼이 WebView에서 깨지지 않게 한 처리입니다.
- `http(s)` 링크(글별 "원문 보기"): 기기 기본 브라우저로 엽니다.
- 뒤로가기: WebView 히스토리가 있으면 `goBack()`, 없으면 앱 종료.
- v1.2.0부터 헤더 아이콘은 인라인 SVG, 히어로 카드 배경은 HTML 안에 base64로 내장했습니다.
  Android `aapt`가 `_`로 시작하는 폴더(`_platform/`)를 APK 자산에서 제외해 아이콘이 깨지던 문제를 없앴습니다.
  덕분에 `assets/index.html`은 미니앱 원본과 바이트 단위로 같습니다.

## 빌드

### GitHub Actions (권장, 로컬 SDK 불필요)

1. 이 폴더를 저장소에 push (기본 브랜치 `main`/`master`) 또는 Actions에서 **Build APK → Run workflow**.
2. 워크플로가 `gradle assembleDebug`를 실행하고 `threads-analytics-apk` 아티팩트로
   `app-debug.apk`를 업로드합니다.
3. Actions 실행 페이지 하단 **Artifacts → threads-analytics-apk** 다운로드 → 압축 풀면 `app-debug.apk`.
   debug keystore로 자동 서명되어 바로 설치됩니다.

### 로컬

Gradle 8.7과 JDK 17이 있으면 `gradle assembleDebug` (wrapper jar는 포함하지 않았습니다).
결과물: `app/build/outputs/apk/debug/app-debug.apk`.

## 데이터 갱신 (v1.2.0~)

- 저장소 루트 `feed.json`: `updated_at`, `account`(30일 지표 + 최근 20개 글), `viral_formula`, `quote_picks`(인기글 8개 + 후크 강화 인용 멘트 초안), `writer_updated_at`, `trend_topics`(뜨는 주제 8개: keyword·category·reason·hook_idea·source), `trend_drafts`(내 말투 초안 3개).
- 앱의 `🔥 인용 추천` 탭 **최신 목록 불러오기** 버튼은 `https://raw.githubusercontent.com/wonho04-cmd/threads-analytics-apk/main/feed.json?t=<시각>`을 불러옵니다. 저장소가 비공개이거나 오프라인이면 조용히 앱에 내장된 `EMBEDDED_FEED`로 폴백합니다.("08시·17시 또는 새 글 요청 뒤 눌러서 화면을 갱신해요")
- **추추에게 새 글 가져오기 요청** 버튼은 `prompt:스레드 인기글 지금 새로 긁어와서 feed.json의 인용 추천 8개를 새 인기글 8개로 갈아끼워 줘` 링크로, WebView가 문구를 클립보드에 복사하고 토스트로 안내합니다. 피클 채팅에 붙여넣으면 됩니다.
- **인용 멘트 후크 다듬기 요청** 버튼은 `prompt:스레드 인기글 인용 추천 8개 보고 오늘 인용할 글 3개 골라서 인용 멘트를 내 말투로 후크 강하게 다듬어줘` 링크입니다.
- `feed.json`을 갱신해 push하면 **최신 목록 불러오기**로 최신 인용 추천을 받을 수 있습니다(저장소가 공개일 때). APK 내장 데이터까지 바꾸려면 `mini-apps/threads-analytics/index.html`을 다시 복사해 재빌드합니다.
- **✍️ 글쓰기 탭 (v1.3.0)**: 오늘의 공개 검색 트렌드(네이버 데이터랩 쇼핑인사이트·Google Trends·언론 보도)로 뽑은 `trend_topics` 카드의 **이 주제로 초안 요청** 버튼은 `prompt:뜨는 주제 '<키워드>' 키워드로 내 말투 참고해서 쓰레드 글 초안 써줘` 링크입니다. `trend_drafts` 3건은 **초안 복사** 버튼으로 바로 복사합니다. 네이버 크리에이터 어드바이저(로그인 필요) 키워드는 직접 입력 칸에 붙여넣으면 **추추에게 글 써달라고 하기** 링크의 `href`가 즉시 `prompt:` 문장으로 바뀌고, **프롬프트 복사** 버튼으로도 같은 문장을 복사할 수 있습니다. 입력값은 `localStorage`의 `writer_keywords`·`writer_category`에 저장됩니다.

## 데이터 갱신

APK 안의 HTML은 빌드 시점 스냅샷입니다. 최신 조회수 반영은
`mini-apps/threads-analytics/index.html`을 `app/src/main/assets/index.html`로 다시 복사한 뒤
다시 빌드(commit & push → Actions)하면 됩니다.
