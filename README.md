# 용담 (Dragon Diary)

하루의 기분과 짧은 메모를 남기면, 작은 드래곤과 함께 동화 한 편으로 엮어 주는 일기 앱입니다.
Stitch로 만든 디자인 시안을 Jetpack Compose로 옮긴 안드로이드 앱입니다. WebView 없이 모두 네이티브로 그립니다.

> 현재는 화면과 로컬 저장까지 동작하는 UI 단계입니다. AI 동화 생성과 드래곤 그림은 아직 연결되지 않았습니다.

## 화면

| 화면 | 설명 |
|---|---|
| 홈 | 이번 달 달력과 기록 표시, 오늘 밤 기록, 최근 기록 |
| 빠른 작성 | 마음 빛깔(기분) 고르기, 이야기 조각(태그), 150자 메모 |
| 자유 작성 | 제목과 본문을 자유롭게 쓰기, 지난 기록 고쳐 쓰기 |
| 생성 대기 | 기록을 접수한 뒤 동화 생성 대기 상태 표시 |
| 동화 읽기 | 저장된 기록을 동화책 형식으로 보기 |
| 기록 보관소 | 월 선택, 기분 필터, 목록/격자 보기, 검색, 삭제 |
| 설정 | 테마 전환, 글자 크기, 드래곤 체색·뿔 모양 |

## 테마

두 테마는 서로 섞이지 않고 설정에서 바꿀 수 있습니다. 화면 구조와 기능은 같고 색과 글꼴만 바뀝니다.

- **아늑한 별밤** (다크): 밤하늘 남색 바탕, 금빛 강조
- **따스한 양장본** (라이트): 양피지 바탕, 세리프 제목

색·글꼴·모양 값은 컴포넌트에 직접 쓰지 않고 `ui/theme/` 의 테마 리소스에서만 가져옵니다.

## 동작 여부

**동작함**
- 기분·이야기 조각에 맞춰 아기 용 표정(33가지)과 머무는 방(7곳)이 바뀌는 장면
- 일기 작성, 수정, 삭제, 임시 보관 (앱을 다시 켜도 유지)
- 테마 전환, 글자 크기, 드래곤 꾸미기 설정 저장
- 기록 보관소 검색과 필터, 달력 기록 표시

**아직 없음** (화면에 "준비 중" 또는 "연결 대기"로 표시)
- AI 동화 생성과 삽화 생성
- 알림, 데이터 내보내기, 공유, 추가 글꼴

## 기술 스택

- Kotlin 2.3, Jetpack Compose (BOM 2026.03), Material 3
- Android Gradle Plugin 9.0, Gradle 9.1, JDK 17
- minSdk 26, targetSdk 36
- 저장: SharedPreferences + JSON (DB 없음)
- 화면 이동: 직접 만든 간단한 백스택 (내비게이션 라이브러리 없음)

## 빌드

```powershell
./gradlew assembleDebug
```

에뮬레이터나 기기에 바로 설치하려면:

```powershell
./gradlew installDebug
```

## 폴더 구조

```
app/src/main/java/com/dragondiary/app/
├─ MainActivity.kt
├─ data/            일기 모델, 로컬 저장소
└─ ui/
   ├─ AppViewModel.kt     앱 상태
   ├─ DragonDiaryApp.kt   화면 이동
   ├─ theme/              다크·라이트 테마 토큰
   ├─ art/                그림 선택 로직 (DiaryArt)
   ├─ components/         공용 컴포넌트, 플레이스홀더
   └─ screens/            화면별 Composable
stitch_dragon_fantasy_diary_app/   디자인 원본 시안 (HTML, PNG)
tools/convert_assets.py            asset/ 원본 → 앱 그림 변환
```

## 그림

원본 그림은 `asset/` 폴더에 두고(git에는 올리지 않음), 변환한 WebP만 앱에 넣습니다.

```powershell
pip install pillow numpy scipy
python tools/convert_assets.py
```

- `asset/dragon/<감정>.png` → `dragon_<키>.webp`: 흰 종이 바탕을 지워 투명하게 만든 512px
- `asset/background/<방>.png` → `room_<키>.webp`: 1080px

결과는 `app/src/main/res/drawable-nodpi/` 에 들어갑니다. 그림만 바꿀 때는 원본을 덮어쓰고 스크립트를 다시 돌리면 됩니다.
감정이나 방을 새로 추가하면 스크립트의 표와 [`Models.kt`](app/src/main/java/com/dragondiary/app/data/Models.kt) 의 `DragonEmotion` / `Room` 에 같은 키를 넣습니다.

### 장면 고르는 규칙 ([`DiaryArt.kt`](app/src/main/java/com/dragondiary/app/ui/art/DiaryArt.kt))

- **방:** 먼저 고른 이야기 조각으로 정합니다. 맞는 조각이 없으면 기분으로, 기분도 없으면 판타지 도서관.

  | 조각 | 방 |
  |---|---|
  | 차 한 잔, 친구와의 수다 | 감성적인 카페 |
  | 서점/책, 별보기 | 판타지 도서관 |
  | 저녁 식사 | 아늑한 주방 |
  | 낮잠, 비 | 아늑한 침실 |
  | 업무/공부, 칭찬 | 책상과 작업공간 |
  | 혼자만의 여유 | 욕실과 휴식공간 |
  | 내 방, 산책, 밤바람 | 따뜻한 거실 |

- **아기 용:** 기분으로 정합니다. 포근한 힐링 → 평온함, 달콤한 뿌듯함 → 자부심, 조용한 사색 → 호기심, 토닥토닥 지침 → 탈진, 반짝이는 설렘 → 기대감. 기분이 없으면 평온함.
- `dragon_<yyyyMMdd>` 파일이 있으면 그날은 그 그림이 가장 먼저 쓰입니다.
- `story_<기록id>` 파일(나중에 생성될 기록별 삽화)이 있으면 장면 대신 그 그림을 씁니다.
