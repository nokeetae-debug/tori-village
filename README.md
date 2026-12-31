# 🎄 토리 마을

친구들과 함께 노는 아기자기한 크리스마스 마을 게임이에요.
링크만 있으면 누구나 계정 없이 들어와서 캐릭터를 만들고, 같이 돌아다니고, 크리스마스 카드를 보낼 수 있어요.

## 어떻게 돌아가나요?

| 부분 | 하는 일 |
| --- | --- |
| `index.html` | 게임 전체 |
| `platform.js` | 같이 놀기·카드 저장을 Firebase에 연결해요 |
| `firebase-config.js` | 우리 Firebase 프로젝트 설정값 |
| `database.rules.json` | 누가 무엇을 쓰고 읽을 수 있는지 정하는 안전 규칙 |
| GitHub Pages | 웹사이트 주소를 만들어 줘요 (무료) |
| Firebase | 실시간으로 친구 위치와 카드를 주고받아요 |

## 처음 한 번만 하는 설정

### 1. Firebase 프로젝트 만들기
1. https://console.firebase.google.com 에서 구글 계정으로 로그인해요.
2. **프로젝트 추가** → 이름 `tori-village` → 애널리틱스는 꺼도 돼요.

### 2. 익명 로그인 켜기
**빌드 → Authentication → 시작하기 → 로그인 방법 → 익명** → 사용 설정.
(친구들은 아무것도 입력하지 않아도 자동으로 들어와요.)

### 3. Realtime Database 만들기
1. **빌드 → Realtime Database → 데이터베이스 만들기** → 위치는 가까운 곳(예: 싱가포르) → **잠금 모드**로 시작.
2. **규칙** 탭에서 내용을 모두 지우고 `database.rules.json` 내용을 붙여 넣은 뒤 **게시**.

### 4. 웹 앱 설정값 복사
1. 프로젝트 개요 옆 ⚙️ → **프로젝트 설정** → 아래쪽 **내 앱** → `</>` (웹) 아이콘.
2. 앱 이름 `토리 마을` → 등록하면 `firebaseConfig = { ... }` 가 보여요.
3. 그 내용을 Claude에게 붙여 넣어 주면 `firebase-config.js`에 넣어 줘요.

### 5. GitHub Pages 켜기
GitHub 저장소 → **Settings → Pages** → Source: **Deploy from a branch** → Branch: `main` / `(root)` → Save.
몇 분 뒤 `https://<내 아이디>.github.io/tori-village/` 주소가 생겨요.

### 6. 승인된 도메인 추가
Firebase → Authentication → **설정 → 승인된 도메인** → `<내 아이디>.github.io` 추가.

### 7. (선택) 관리자 등록
게임 주소 뒤에 `#myid` 를 붙여 열면 내 번호가 나와요.
Firebase → Realtime Database → 데이터 탭에서 `admins` 아래에 그 번호를 키로, 값은 `true` 로 추가하면
이상한 카드를 누구 것이든 뗄 수 있어요.

### 8. 규칙이 바뀌었을 때 (가족 캐릭터 저장)
`database.rules.json`이 바뀌면 Firebase → Realtime Database → **규칙** 탭에 새 내용을 다시 붙여 넣고 **게시**해요.
`saves` 규칙이 있어야 가족 캐릭터가 Firebase에 저장되고, 어느 기기에서든 골라서 이어서 놀 수 있어요.

## 고치고 싶을 때
Claude Code에게 이 저장소를 열어 달라고 하고 원하는 걸 말하면, 고쳐서 `main`에 올려 줘요.
GitHub Pages가 1~2분 안에 자동으로 새 버전을 보여 줘요.

## 📲 안드로이드 앱

- 내려받기: https://github.com/nokeetae-debug/tori-village/releases/latest/download/tori-village.apk
- 앱은 웹 게임(https://nokeetae-debug.github.io/tori-village/)을 화면 가득 열어요. 그래서 웹 게임을 고치면 앱에도 바로 반영돼요.
- `android/` 폴더를 바꿨을 때만 GitHub가 새 APK를 만들어 올려요.
- 휴대폰 브라우저에서도 메뉴의 "홈 화면에 추가"로 앱처럼 쓸 수 있어요.
