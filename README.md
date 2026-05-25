# Travel Companion (03)

다카마쓰 여행 일정을 위한 **안드로이드 네이티브 앱** (Kotlin + Jetpack Compose, MVVM).
`01. travel_app`의 설계를 참고했지만 코드는 독립적으로 새로 작성했습니다.

## 특징

- **오프라인 우선** — 여행 일정이 `app/src/main/assets/itinerary.json`으로 앱에 내장되어 있어
  네트워크 없이 즉시 동작합니다. (기존 앱처럼 매번 엑셀을 업로드할 필요 없음)
- **필요시 수동 조회** — 상단 ⬆ 버튼으로 새 엑셀(.xlsx)을 골라 on-device 파싱(Apache POI)으로
  일정을 갱신할 수 있고, ↩ 버튼으로 기본 내장 일정으로 되돌립니다.
- **일정별 편집** — 일정을 탭하면 바텀시트에서 날씨/개인 메모를 입력해 로컬에 저장합니다.
- **세로 타임라인** — 날짜별 그룹 + 일자별 지출 합계, Material 3 다크 테마.

## 구조

```
app/src/main/
  assets/itinerary.json                  # 내장 데이터 (엑셀 → JSON)
  java/com/example/travelcompanion/
    MainActivity.kt                       # 진입점, ViewModel·파일 선택 연결
    data/
      Models.kt                           # ItineraryItem / ItineraryDoc / Override
      ItineraryRepository.kt              # 데이터 로드·병합·엑셀 파싱·로컬 저장
    ui/
      TravelViewModel.kt                  # MVVM 상태 (StateFlow)
      TimelineScreen.kt                   # 타임라인 화면
      DetailSheet.kt                      # 상세/편집 바텀시트
      theme/Theme.kt                      # 색상·테마
scripts/excel_to_json.py                  # 엑셀 → assets/itinerary.json 재생성
```

## 빌드

SDK 경로는 `local.properties`에 설정되어 있습니다 (`android-sdk`).

```powershell
# 프로젝트 폴더에서
& "C:\Users\Minju\toyProject\gradle-8.5\bin\gradle.bat" assembleDebug
```

산출물: `app/build/outputs/apk/debug/app-debug.apk` → 휴대폰에 설치.

## 데이터 갱신

엑셀이 바뀌면 다시 변환:

```powershell
python scripts\excel_to_json.py
```
