# 테스트 전략 (로컬 Docker + 크롬 + 실기기)

> 원칙: 백엔드 테스트코드(자동화)만으로 끝내지 않는다. **각 기능을 실제로 눌러보고 확인할 수 있는 경로를 항상 하나 이상 확보**한다.
> 로컬 실행 기준은 Docker이고, 크롬으로 가능한 것은 크롬에서, 불가능한 것은 아래 대체 수단을 쓴다.

---

## 1. 전체 구조: 4개 레이어

| 레이어 | 도구 | 담당 범위 |
|---|---|---|
| L1. 백엔드 자동화 | JUnit + **Testcontainers**(Docker), ArchUnit, MyBatis 쿼리 테스트 | 도메인 규칙, privacy invariant, 동시성, 상태 전이 |
| L2. 백엔드 실호출 (크롬) | Docker Compose 풀스택 + **Swagger UI** + seed 스크립트 | API를 브라우저에서 직접 호출·시나리오 재현 |
| L3. 앱 UI (크롬) | **Expo Web (react-native-web)** | 화면·폼·네비게이션·API 연동 플로우의 80% |
| L4. 네이티브 전용 | iOS 시뮬레이터 + `simctl` / Android 에뮬레이터 + `adb` / **Maestro** E2E / 실기기 | 딥링크, Push, 카메라, 지도, IAP, 백그라운드 업로드 |

**개발 루틴**: 기능 구현 → L1 테스트 → L2로 API 직접 확인 → L3로 화면 확인 → 네이티브 기능이 걸리면 L4.

---

## 2. L1 — 백엔드 자동화 (Docker 기반)

- 통합 테스트는 H2가 아니라 **Testcontainers로 실제 PostgreSQL/Redis**를 띄운다. MyBatis SQL, 락, unique 제약이 실 DB에서만 검증되기 때문.
- 필수 테스트 (스펙 17.1):
  - 초대 수락 race condition, 활성 관계 unique
  - privacy invariant 5종 (A가 B의 survey/vote/feedback 조회 불가 등)
  - 연결 종료 직후 쓰기 차단, Archive 격리
  - 업로드 재시도 중복 방지, quota 원장 정합
  - Date Session 상태 전이 + idempotency
- ArchUnit: 계층 의존 방향, 타 모듈 repository 직접 참조 금지.
- object storage는 로컬에서 **MinIO 컨테이너**로 대체 (presigned URL 흐름 동일).

## 3. L2 — 백엔드 실호출: 크롬에서 직접 테스트

앱 없이 백엔드 기능을 브라우저로 검증하는 층. **크롬 자동화로도 조작 가능**하다.

- **springdoc-openapi(Swagger UI)** 를 dev 프로파일에만 노출 (`/swagger-ui`). JWT Bearer 입력 지원 설정.
- **dev 전용 보조 엔드포인트** (`local` 프로파일 한정, 운영 빌드 제외):
  - `POST /dev/test-users` — 테스트 계정 즉시 생성 + 토큰 발급 (소셜 로그인 우회)
  - `POST /dev/seed/couple` — 커플 연결 완료 상태까지 시드
  - `POST /dev/seed/memories` — Memory·사진·장소 더미 시드 (추천 엔진 검증용)
  - `POST /dev/time-travel` — 초대 만료·구독 만료·월 초기화 검증용 클럭 조작
- **두 계정 시나리오**: Swagger UI를 크롬 탭 2개(각각 A/B 토큰)로 열어 "A 초대 생성 → B 수락 → A 설문 → B 설문 → 추천 → 각자 투표" 전 과정을 API 레벨로 재현한다. 비공개 검증(“B 토큰으로 A의 survey 조회 → 403/404”)도 여기서 눈으로 확인.
- 반복 시나리오는 `docs/http/` 아래 `.http` 파일(IntelliJ HTTP Client)로 저장해 팀이 재사용.
- Push 발송 확인: 로컬에서는 실제 APNs 대신 **notification outbox 테이블 + `/dev/notifications` 조회**로 “무엇이 누구에게 발송됐는지”를 검증한다 (문구에 민감정보 미포함 검사 포함).

## 4. L3 — 앱 UI를 크롬에서: Expo Web

Expo(react-native-web)로 앱을 웹 타깃 빌드하면 **대부분의 화면·플로우를 크롬에서 직접 조작**할 수 있다.

- 스펙상 "웹 사용자 프런트 없음"은 **배포 정책**이다. Expo Web은 배포하지 않는 **로컬 개발·테스트 전용 타깃**으로만 쓴다 (프로덕션 빌드 대상에서 제외).
- 실행: `pnpm web` (`expo start --web`) → `http://localhost:8081`.
- 크롬 프로필/시크릿 창 2개로 **A·B 두 계정 동시 로그인** → 초대 코드 입력 방식으로 연결 → 설문/투표/피드백/Memory 작성까지 전 플로우 확인 가능. 크롬 DevTools 모바일 뷰포트(390×844)로 레이아웃 검증.
- 유지 규칙:
  - 네이티브 전용 모듈(지도, 카메라, Push, IAP, SecureStore)은 **platform adapter로 추상화**하고 web에는 stub/폴백 구현을 둔다. (예: 지도 → 리스트 폴백, 카메라 → 파일 선택, SecureStore → localStorage(dev 전용))
  - "web에서 빌드가 깨지지 않는다"를 CI에 포함 (`expo export --platform web`).
- **Expo Web으로 안 되는 것** (→ L4로):

| 기능 | Web 가능? | 대체 |
|---|---|---|
| 화면·네비게이션·폼·API 연동 | ✅ | — |
| 초대 **코드** 입력 연결 | ✅ | — |
| 초대 **딥링크** 수락 | ❌ | `simctl openurl` |
| Push 수신 | ❌ | `simctl push` + outbox 조회 |
| 카메라/사진첩 업로드 | △ 파일 선택으로 대체 | 실기기 |
| 네이버/카카오 지도 | ❌ (SDK 네이티브) | 시뮬레이터 + 실기기 |
| Apple/Google 소셜 로그인 | △ 제한적 | dev 토큰 발급으로 우회 |
| IAP 결제 | ❌ | sandbox 실기기 |
| AdMob 광고 | ❌ | 테스트 광고 + 실기기 |
| Film 기기 렌더링(1.1) | ❌ | 실기기 필수 |
| 백그라운드 업로드 | ❌ | 실기기 |

## 5. L4 — 네이티브 전용 기능 실제 테스트

크롬으로 안 되는 것들의 실행 경로. 시뮬레이터는 CLI로 조작 가능해서 **스크립트/자동화로도 돌릴 수 있다.**

- **딥링크**: `xcrun simctl openurl booted "https://dev.app.example.com/invite/{token}"` / Android `adb shell am start -a android.intent.action.VIEW -d "..."`. 앱 미설치 분기는 시뮬레이터에서 앱 삭제 후 사파리로 열어 확인.
- **Push**: `xcrun simctl push booted <bundleId> payload.json` 으로 로컬 페이로드 주입 (APNs 없이 수신 UX 검증). 실제 APNs/FCM 왕복은 실기기 + TestFlight에서.
- **두 기기 플로우**: iOS 시뮬레이터 2대 동시 부팅(`simctl boot` 두 번) 또는 시뮬레이터 1 + Expo Web 1 조합. 핵심 E2E 4개 시나리오(스펙 17.2)는 이 구성으로.
- **E2E 자동화는 Maestro 채택** (Detox 대비 셋업이 가볍고 Expo와 궁합 좋음). `e2e/` 에 YAML 플로우 저장, 핵심 4개 시나리오를 CI 후보로.
- **실기기 필수 항목**: 카메라·사진첩 권한, 백그라운드 업로드, 발열/메모리(Film), IAP sandbox, 실제 Push, ATT/광고. 실기기는 `localhost` 대신 맥북 LAN IP로 접속.
- IAP·광고·SSV는 자동화보다 **체크리스트 수동 검증** (스펙 27장 표 그대로 사용).

---

## 6. 기능별 실제 테스트 경로 요약

| 기능 (Phase) | 1차 확인 | 실제 조작 검증 |
|---|---|---|
| 가입/프로필 (P1) | L1 | L3 크롬 (소셜은 dev 토큰 우회) |
| 초대→연결 (P1) | L1 race 테스트 | L2 탭 2개 → L3 코드 입력 → L4 딥링크 |
| Push/알림 (P1) | outbox 검증 | L2 outbox 조회 + `simctl push` → 실기기 |
| Memory CRUD (P2) | L1 | L3 크롬 (파일 선택 업로드) |
| 업로드 quota (P2) | L1 동시성 | L2 Swagger로 한도 직전 상태 시드 후 재현 |
| Map (P2) | L1 | 시뮬레이터 (web은 리스트 폴백만) |
| Film 회고 재생 (P2) | EDL 단위 테스트 | L3 크롬 재생 → 실기기 성능 |
| 설문→추천→투표 (P3) | L1 상태머신 | **L2 탭 2개** + L3 창 2개 (핵심 검증 구간) |
| 추천 품질 (P3) | snapshot 재현 테스트 | L2 seed 조합 바꿔가며 결과 비교 |
| 종료/Archive (P4) | L1 invariant | L2 → L3 두 계정으로 격리 확인 |
| 결제 (P5) | 검증 로직 L1 | sandbox 실기기 + webhook 재현(L2) |
| 광고/SSV (P5) | 서명 검증 L1 | 테스트 광고 실기기 + SSV mock 콜백(L2) |

## 7. Docker Compose 구성 (로컬)

```yaml
# docker-compose.yml (개요)
services:
  postgres:   # 5432
  redis:      # 6379
  minio:      # 9000/9001 — object storage 대체, presigned URL 동일 플로우
  server:     # 8080 — local 프로파일: Swagger UI + /dev/* 활성
  # mailpit:  # magic link 이메일 확인용 (이메일 로그인 구현 시)
```

- 앱(Metro/Expo)은 컨테이너 밖 호스트에서 실행 (시뮬레이터 연결 때문).
- iOS 빌드는 Docker 불가(맥 호스트에서), Android 에뮬레이터도 로컬 설치 권장.
- `make up / make seed / make swagger` 수준의 진입 명령을 Makefile로 제공.

## 8. Phase 0에서 미리 깔아야 할 것

이 전략이 돌아가려면 다음을 **기능 개발 전에** 넣는다:

1. springdoc Swagger UI (dev 프로파일 한정)
2. `/dev/*` 시드·토큰·클럭 엔드포인트 (local 프로파일 한정, 프로덕션 빌드 제외 확인 테스트 포함)
3. Expo Web 타깃 유지 + platform adapter 패턴 + web 빌드 CI 체크
4. Testcontainers 기반 통합 테스트 골격 + MinIO
5. notification outbox 및 dev 조회 API
6. Maestro 설치와 스모크 플로우 1개
