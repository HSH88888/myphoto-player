# MyPhoto Player

**기기 안 사진을 골라 보는 안드로이드 앱** — MDIR `v1.0.27~33` 에서 확정한 사진 뷰어를 파일 관리자
없이 **독립 앱**으로 옮긴 것입니다. 광고 없음, 외부 SDK 0개, 인터넷은 `[업데이트]` 를 눌렀을 때만 씁니다.

| | |
|---|---|
| 버전 | **v1.0.0** (versionCode 1) |
| 패키지 | `com.hsh.myphoto` |
| 지원 | arm64-v8a · Android 11(API 30) 이상 · targetSdk 34 |
| 크기 | 약 233 KB |
| 서명 | 인증서 SHA-256 `4ef6179455ae9ce7bd534b024e4cc3f5baa96dae661bc4208517fab02cf9a5c2` |

## 무엇을 하는 앱인가

```
┌────────────────────────────────────────────┐
│ ▣ MyPhoto v1.0.0                 [업데이트]  │  ← 제목줄 (버전 표시)
├────────────────────────────────────────────┤
│ [최근 사진] [폴더별] [찾기]         1,284장  │
├────────────────────────────────────────────┤
│ [썸네일] IMG_20261214_210355.jpg           │  ← 탭하면 뷰어 (그 목록의 3 / 1284)
│          1440 × 1440 · 2.4M · 12-14 21:03  │
├────────────────────────────────────────────┤
│ 사진 1,284장 · 12.4G · myphoto-core (Rust)  │
└────────────────────────────────────────────┘
```

- **단독 실행** — 기기 사진 목록(최근 사진 / 폴더별 / 이름 찾기). 탭하면 그 목록 순번(`3 / 1284`)
  그대로 뷰어로 들어가고, `[◀ 이전]` `[다음 ▶]` 로 같은 목록을 이어 봅니다.
- **다른 앱에서 열기·공유 받기** — 갤러리·MDIR·스크린샷 공유가 `ACTION_VIEW`(`image/*`)나
  `ACTION_SEND`(`image/*`)로 넘기면 목록 없이 바로 열리고, `[종료]` 를 누르면 앱이 닫힙니다.
  같은 폴더의 사진이 있으면 그 폴더 목록으로 ◀ ▶ 가 이어집니다.
- **뷰어는 MDIR 확정안 그대로**
  - 1줄 `[◀ 이전] [3 / 12] [다음 ▶]`
  - 2줄 `[회전하기] [고정] [자동맞춤] [◀] [자동 넘김 3초] [▶] [전체] [종료]`
  - **좌우 탭은 사진 양 끝 20%** 만 이전/다음 — 가운데 60% 는 위·아래 바 토글(두 번 탭 = 2.5배 확대).
  - 좌우로 밀어 넘기기, 두 손가락 확대·이동, EXIF 방향 보정.

### 화면 · 손짓 (MDIR v1.0.27~33 확정안)

| 손짓 | 하는 일 |
|---|---|
| 사진 양 끝 20% 탭 | 이전 / 다음 사진 |
| 사진 가운데 60% 탭 | 위·아래 바 토글 (한 번) |
| 가운데 두 번 탭 | 2.5배 확대 ↔ 맞춤 |
| 좌우로 밀기 (1배일 때) | 이전 / 다음 사진 |
| 두 손가락 | 확대·축소 (맞춤 ~ 8배) · 확대 중 사진 밀기 |
| `[회전하기]` | 0° → 90° → 180° → 270° (자동맞춤은 꺼진다) |
| `[고정]` | 지금 각도를 다음 사진에도 (자동맞춤과 함께 쓸 수 없음) |
| `[자동맞춤]` | 순수 Rust 가 사진·화면 크기를 견주어 0°/90° 를 고른다(여백 없이 꽉 차게) |
| `[자동 넘김]` `[◀]` `[▶]` | 기본 3초로 켜기 / 끄기, 간격 1초씩 조절(1~30초) |
| `[전체]` | 상태줄·내비게이션 바까지 숨김 |
| `[종료]` · `[✕]` · 뒤로 가기 | 닫기 (단독 실행이면 목록으로, 다른 앱에서 열었으면 앱 종료) |

## 구조

```
app/                      안드로이드 껍데기 (Java, AndroidX 없음)
  src/com/hsh/myphoto/
    MainActivity.java     목록 화면 + 뷰어 얹기 + 업데이트 확인
    PhotoListView.java    도스풍 목록 (직접 그리기, 정사각 썸네일·해상도·크기·날짜)
    PhotoQuery.java       MediaStore.Images 조회 (SIZE > 0 · content:// 여는 주소 · 같은 폴더 이웃)
    PhotoThumbs.java      썸네일 캐시 (LruCache + 실 2개)
    PhotoViewer.java      사진 뷰어 (MDIR v1.0.27~33 그대로)
    PhotoBars.java        아래 두 줄 단추 바 자리 계산 (순수 자바)
    PhotoFit.java         회전·맞춤·확대·이동 한계·양 끝 20% 탭 구역 (순수 자바)
    GalleryNav.java       장 넘기기·스와이프 임계값 (순수 자바)
    Slideshow.java        자동 넘김 규칙 (순수 자바)
    ExifFix.java          EXIF 방향 보정 (content:// 도 읽는다)
    PhotoCatalog.java     최신순 정렬·찾기·폴더 묶기 (순수 자바)
    PhotoList.java        목록 줄 자리·정사각 썸네일 자르기 (순수 자바)
    PhotoFmt.java         크기·순번·백분율·배율 글자 (순수 자바)
    MyPhotoCore.java      Rust(JNI) ↔ Java 다리 + 자바 폴백
    AppUpdate.java        GitHub 릴리스 JSON·버전 견주기 (순수 자바)
    UpdateProvider.java   내려받은 업데이트 .apk 하나만 설치기에 내주는 provider
rust/
  myphoto-core/           순수 Rust (외부 crate 없음) — 글자·정렬·찾기·목록 이동·자동맞춤 각도
  myphoto-jni/            libmyphoto.so (jni crate 하나)
tools/
  unittest/               JVM 단위 시험 (안드로이드 없이, 311개)
  jnitest/                호스트 JVM ↔ libmyphoto.so 통합 시험
  pack_apk.py             aapt2 산출물 + dex + .so 묶기
  make_icon.py            앱 아이콘 생성
  new-keystore.sh         키스토어 만들기 (비밀번호는 app/.kspass, git 제외)
```

## 빌드

Gradle 을 쓰지 않습니다 — `aapt2 → javac → d8 → pack_apk → zipalign → apksigner`.

```sh
./build.sh              # → dist/myphoto-player-1.0.0.apk
./build.sh --no-rust    # Rust 는 그대로 두고 앱만
```

필요한 것: Android SDK 34(build-tools 34.0.0, NDK), JDK 17, Rust(arm64-linux-android 타깃).

### 서명 키

`app/myphoto.keystore` 는 **저장소에 함께 둡니다** — 업데이트가 같은 키로 덮어 설치되도록.
비밀번호는 저장소에 적지 않습니다:

```sh
MYPHOTO_KS_PASS=... ./build.sh
# 또는 app/.kspass 파일 (git 제외, 600)
```

키스토어를 잃으면 이후 버전을 같은 앱으로 덮어 설치할 수 없습니다.

## 시험

```sh
cargo test -p myphoto-core     # Rust — 글자·확장자·정렬·찾기·목록 이동·자동맞춤 각도 (11개)
sh tools/unittest/run.sh       # JVM — 목록·뷰어 계산(회전·맞춤·양 끝 20% 탭)·바 자리·자동 넘김·업데이트 (311개)
sh tools/jnitest/run.sh        # 호스트 JVM 에서 libmyphoto.so 를 실제로 불러 Rust == Java 확인 (37개)
```

## 권한

| 권한 | 쓰는 곳 |
|---|---|
| `READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED` / `READ_EXTERNAL_STORAGE`(≤32) | 기기 사진 목록 |
| `INTERNET` | `[업데이트]` 로 GitHub 최신 릴리스에 물어볼 때만 |
| `REQUEST_INSTALL_PACKAGES` | 내려받은 업데이트 `.apk` 설치 |

광고·분석·추적은 없습니다. 사진은 기기 밖으로 나가지 않습니다 — 앱이 사진을 읽는 곳은 화면뿐입니다.

## 라이선스

MIT — 원본 MDIR 과 같습니다.
