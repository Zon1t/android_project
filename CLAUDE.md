# 미니게임 패키지 앱

BLE 비콘과 NFC를 쓰는 오프라인 미니게임 모음 안드로이드 앱. 2명이 개발하고 시연한다.
이 파일은 팀원과 Claude Code가 함께 따르는 규칙이다. 1~6장은 작업 규칙, 7~8장은 사람을 위한 세팅과 사용법이다.

## 1. 기술 스택

| 항목 | 값 |
| --- | --- |
| 언어 / UI | Java 17, XML 레이아웃 + ViewBinding (Kotlin, Compose 사용 안 함) |
| SDK | minSdk 24, compileSdk / targetSdk 37 |
| 빌드 | Gradle Kotlin DSL, 버전은 `gradle/libs.versions.toml`에서만 관리 |
| 패키지 | `com.example.minigames` |
| 비콘 | iBeacon 형식, 안드로이드 기본 `BluetoothLeScanner` |
| NFC | `NfcAdapter.enableReaderMode` |

스택 변경이나 라이브러리 추가는 두 사람이 합의한 뒤에 한다.

## 2. 명령어

```powershell
.\gradlew.bat assembleDebug        # 빌드
.\gradlew.bat testDebugUnitTest    # 단위 테스트
.\gradlew.bat lintDebug            # 린트
.\gradlew.bat installDebug         # 연결된 폰에 설치
```

## 3. 폴더 구조와 담당

```
app/src/main/java/com/example/minigames/
├── MainActivity.java     게임 선택 화면
├── GameCatalog.java      게임 목록 (게임 추가 시 한 줄 등록)
├── core/
│   ├── beacon/           스캔, RSSI 필터, 근접 단계 판정
│   ├── nfc/              태그 읽기, 태그 ID와 역할 매핑
│   ├── permission/       권한 요청
│   ├── player/           플레이어 등록
│   └── ranking/          점수, 랭킹
└── game/
    ├── curling/          게임마다 패키지 하나
    ├── shuttlerun/
    └── ...
```

| 담당 | 공통 모듈 | 게임 |
| --- | --- | --- |
| A (Zon1t) | `core/beacon`, `core/permission` | 컬링, 자기장 배틀로얄, 폭탄 찾기 & 해제, 높이뛰기 |
| B (이름: ____) | `core/nfc`, `core/player`, `core/ranking`, 메인 화면 | 왕복 달리기, NFC 꼬리잡기, 정적 게임 |
| 함께 | | 마피아 (A: 진행, TTS, 승패 판정 / B: 태그, 화면) |

제작 아이템, 공통 파일 담당, 단계별 진행 순서는 [docs/roles.md](docs/roles.md)에 있다.

- 마피아는 폰 한 대를 돌려 쓰는 1단계를 먼저 완성한다. 폰 간 통신은 2단계 확장이므로 1단계 코드에 넣지 않는다.
- 컬링은 휴대폰을 스톤으로 던지고 비콘을 과녁에 둔다. 왕복 달리기는 휴대폰을 들고 뛰며 기둥의 NFC 태그를 찍는다.

의존 규칙:

- `game/*`끼리는 서로 참조하지 않는다. 두 게임에 필요한 코드는 `core`로 옮긴다.
- `core`는 `game`을 참조하지 않는다.
- 게임 코드는 BLE/NFC API를 직접 호출하지 않고 `core`를 거친다.
- 상대 담당 폴더를 고쳐야 하면 먼저 알리고, 별도 PR로 올린다.

**충돌이 잦은 파일**: `AndroidManifest.xml`, `libs.versions.toml`, `build.gradle.kts`, `GameCatalog.java`.
필요한 줄만 고치고, 정렬이나 포맷을 바꾸지 않으며, 작은 PR로 빨리 합친다.

## 4. 코드 규칙

- 클래스 `PascalCase`, 메서드와 변수 `camelCase`, 상수 `UPPER_SNAKE_CASE`. 식별자는 영어, 주석은 한국어.
- 리소스 이름은 게임 이름으로 시작한다: `activity_curling.xml`, `curling_btn_start`, `ic_curling_stone`.
- 화면 문자열은 게임별 파일에 둔다: `res/values/strings_curling.xml`. 코드에 하드코딩하지 않는다.
- Activity는 화면 처리만 한다. 점수 계산과 승패 판정은 안드로이드에 의존하지 않는 클래스(`CurlingJudge` 등)로 분리하고 단위 테스트를 쓴다.
- 임계값(RSSI 기준, 제한 시간 등)은 게임별 `XxxConfig.java`에 상수로 모은다. 현장에서 자주 조정한다.

### 비콘

- 거리(m)를 계산하거나 표시하지 않는다. RSSI 상대 비교와 단계(매우 가까움 / 가까움 / 멀음)만 쓴다.
- 원본 RSSI로 판정하지 않는다. 최근 5~10개의 이동 평균을 쓴다.
- 단계 경계에는 진입과 이탈 기준을 다르게 둔다. 값이 튀어 화면이 깜빡이는 것을 막는다.
- 탈락 판정은 범위 이탈이 3초 정도 이어질 때만 한다. 몸이 신호를 가려도 값이 크게 떨어진다.
- 일정 시간 신호가 없으면 "멀음"이 아니라 "신호 없음"으로 따로 처리한다.
- 비콘은 MAC 주소가 아니라 UUID + major + minor로 구분한다. 폰을 비콘으로 쓰면 MAC이 바뀐다.
- 스캔은 화면 진입 시 한 번 시작해 유지하고 `onPause`에서 멈춘다. 30초에 5번 넘게 시작하면 안드로이드가 오류 없이 결과를 막는다.

### NFC

- `onResume`에서 reader mode를 켜고 `onPause`에서 끈다.
- 태그 콜백은 백그라운드 스레드에서 온다. UI 변경은 `runOnUiThread`로 한다.
- 같은 태그의 연속 인식은 짧은 시간 동안 무시한다.
- 마피아처럼 조용해야 하는 게임은 `FLAG_READER_NO_PLATFORM_SOUNDS`를 쓴다.
- NFC는 화면이 켜지고 잠금이 풀린 상태에서만 읽힌다. 게임 중에는 `FLAG_KEEP_SCREEN_ON`을 쓴다.

### 권한과 시간

- Android 12 이상: `BLUETOOTH_SCAN`, 위치. 폰을 비콘으로 쓸 때만 `BLUETOOTH_ADVERTISE` 추가.
- Android 11 이하: `BLUETOOTH`, `BLUETOOTH_ADMIN`, 위치.
- `BLUETOOTH_SCAN`에 `neverForLocation`을 붙이지 않는다. 비콘이 스캔 결과에서 빠질 수 있다.
- NFC는 매니페스트 선언만 필요하고 실행 중 요청은 없다.
- 블루투스, 위치, NFC가 꺼져 있거나 권한이 거부되면 앱을 종료하지 말고 안내를 띄운다.
- 시간 측정은 `SystemClock.elapsedRealtime()`을 쓴다.

## 5. Git 규칙

- `main`은 항상 빌드되는 상태로 둔다. 직접 푸시하지 않고 PR로만 합친다. (최초 세팅 커밋만 예외)
- 브랜치: `feat/curling`, `fix/nfc-duplicate`, `docs/readme`, `chore/gradle`
- 커밋: `타입(범위): 한국어 요약`. 예: `feat(curling): 라운드별 순위 계산 추가`
  - 타입: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`
- PR은 하루 안에 리뷰할 수 있는 크기로 만든다. 상대방 1명이 승인하면 Squash and merge 후 브랜치를 지운다.
- 작업 시작 전과 PR 올리기 전에 최신 `main`을 내 브랜치에 합친다.
- 충돌이 상대 코드와 관련되면 혼자 정하지 말고 물어본다.
- `local.properties`, `build/`, 키스토어, API 키는 커밋하지 않는다.

PR 본문에 적을 것:

1. 무엇을 왜 바꿨는지
2. 확인 방법과 결과: 빌드, 테스트, 실기기(기종과 안드로이드 버전)
3. 화면이 바뀌었으면 스크린샷

### 완료 기준

- [ ] 빌드, 단위 테스트, 린트 통과
- [ ] 실기기에서 한 판을 끝까지 진행
- [ ] 권한 거부, 블루투스/NFC 꺼짐 상태에서 앱이 죽지 않음
- [ ] 상대방 폰에서도 동작

## 6. Claude 작업 규칙

- 시작 전에 현재 브랜치를 확인한다. `main`이면 새 브랜치를 만든 뒤 작업한다.
- 사용자의 담당은 `CLAUDE.local.md`에서 확인한다. 담당이 아닌 폴더나 `core`의 공개 메서드를 바꿔야 하면 먼저 묻는다.
- 요청받은 범위만 고친다. 관련 없는 리팩터링이나 파일 전체 재포맷은 하지 않는다.
- 코드를 고쳤으면 빌드와 단위 테스트를 돌리고 결과를 그대로 알린다.
- 에뮬레이터로는 실제 비콘과 NFC를 검증할 수 없다. 해당 기능은 "실기기 확인 필요"라고 쓰고 확인 절차를 알려준다.
- 커밋, 푸시, PR 생성은 사용자가 요청할 때만 한다. 강제 푸시는 하지 않는다.
- 게임 규칙이 모호하면 추측하지 말고 묻는다. 기획은 `docs/planning.md`와 `docs/games.csv`를 기준으로 한다.
- 수강생이 이해하고 발표할 코드다. 단순한 구현을 고르고, 새로운 개념을 쓰면 짧게 설명한다.

## 7. 초기 세팅

### A가 처음 한 번

1. Android Studio에서 New Project → **Empty Views Activity**
   - Language: Java, Minimum SDK: API 24, Build configuration: Kotlin DSL
   - Package name: `com.example.minigames`
   - 저장 위치: 이 레포 폴더. 비어 있지 않은 폴더라 막히면 다른 곳에 만든 뒤 내용물을 옮긴다.
2. `app/build.gradle.kts`에서 SDK 버전과 Java 17을 1장에 맞추고 `viewBinding = true`를 켠다.
3. 레포의 `.gitignore`가 Android Studio 기본 파일로 덮어써졌다면 `git restore .gitignore`로 되돌린다.
4. 3장과 `docs/roles.md`에 B의 이름을 채운다.
5. 빌드를 확인하고 `main`에 올린다.

   ```powershell
   git add .
   git status    # local.properties, build/ 가 없는지 확인
   git commit -m "chore: 안드로이드 프로젝트 생성"
   git push
   ```

6. GitHub Settings에서 팀원을 Collaborators로 초대하고, `main`에 "PR 필수, 승인 1명" 브랜치 규칙을 건다.
7. `core/beacon`과 `core/nfc`의 공개 메서드를 둘이 함께 정해 먼저 합친다. 그다음부터 각자 게임을 만든다.

### 두 명 모두

B는 A가 프로젝트를 `main`에 올린 뒤 시작한다.

1. Android Studio 버전을 맞춘다 (기준: 2026.2.2).
2. `git clone https://github.com/Zon1t/android_project.git` 후 Gradle Sync.
3. 폰에서 개발자 옵션 → USB 디버깅을 켜고 실행해 본다.
4. 레포 최상위에 `CLAUDE.local.md`를 만든다. 개인 파일이라 커밋하지 않는다.

   ```markdown
   - 나는 담당 B다. 역할은 `docs/roles.md`의 B 열을 따른다.
   - 테스트 폰: (기종, 안드로이드 버전)
   ```

## 8. 사용법

### 하루 작업 흐름

```powershell
git switch main
git pull
git switch -c feat/curling
# 작업, 커밋
git fetch origin
git merge origin/main
git push -u origin feat/curling
# GitHub에서 PR 생성 → 상대방 리뷰 → Squash and merge
```

시작할 때 "오늘 할 것 / 막힌 것 / 건드릴 공통 파일"을 서로 한 줄씩 공유한다.

### Claude Code

레포 폴더에서 Claude Code를 열면 이 파일을 자동으로 읽는다. 따로 첨부할 필요가 없다.

| 상황 | 요청 예시 |
| --- | --- |
| 새 게임 | "폭탄 찾기 & 해제를 만들 거야. 기획을 읽고 구현 계획부터 보여줘" |
| 기능 추가 | "컬링에 라운드별 점수 합산을 추가하고 판정 로직 테스트도 써줘" |
| 버그 | "태그를 한 번 찍었는데 두 번 인식돼. 로그는 이거야: ..." |
| 리뷰 | "이 브랜치를 main과 비교해서 버그 위주로 리뷰해줘" |
| 이해 | "BeaconScanner가 어떻게 동작하는지 발표할 수 있게 설명해줘" |

- 한 번에 한 기능씩 요청하고, 큰 작업은 계획을 먼저 받는다.
- Claude가 쓴 코드도 본인이 설명할 수 있을 때 PR을 올린다.
- 같은 지적을 두 번 하게 되면 이 파일에 규칙으로 추가한다. 이 파일도 PR로 수정한다.
