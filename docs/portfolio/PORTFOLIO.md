# 커플 데이트 앱 — 포트폴리오 정리

> **함께할수록 우리를 더 잘 아는 커플 앱.**
> 두 사람이 서로의 답을 보지 않은 채 취향을 조율하고, 과거 데이트 기록을 학습해 다음 데이트 코스를 추천하며, 그 경험을 추억·지도·스토리로 쌓는 모바일 앱.

- **기간**: 2026.09 ~ (진행 중)
- **형태**: 1인 풀스택 (기획 문서 기반 설계 → 백엔드 → 모바일 → 검증 자동화)
- **스택**: Java 21 · Spring Boot 3.5 · JPA + MyBatis(CQRS) · PostgreSQL · Redis · MinIO(S3) / React Native(Expo) · TypeScript · TanStack Query · Zustand
- **저장소 구조**: `server/`(모듈형 모놀리스) + `mobile/`(feature-sliced) + 단일 원본 제품 스펙 md

---

## 1. 제품 컨셉과 설계 원칙

| 원칙 | 구현에서의 의미 |
|---|---|
| **Together** | 둘이 함께한 경험은 공동 추억으로 쌓인다 (Memory·Map·Story) |
| **Private Input, Couple Output** | 설문·투표·피드백 같은 개인 입력은 상대에게 절대 노출하지 않고, 함께 쓸 결론만 공유한다 |
| **Learn Our Story** | 질문·선택·장소 평가가 다음 추천에 반영된다 |

이 원칙은 문구가 아니라 **테스트로 강제되는 불변식(Privacy Invariants)** 으로 구현했다:

- 응답 DTO에 `partnerAnswer`·`partnerVote` 같은 필드 자체를 만들지 않는다 — 프런트에서 숨기는 게 아니라 **서버 계약에서 제거**.
- 커플은 2명뿐이라 평균조차 개인을 역산시킨다 → 진행률·응답 여부도 노출 금지, "응답 대기 중"만 표시.
- 조회 SQL에도 요청자 본인의 membership 조건(`couple_id` + 소속 검사)을 항상 포함 — ID 추측으로 타 커플 데이터 접근 불가.
- 관계 종료 시 즉시 공동 쓰기 차단, 공동 데이터는 복제가 아닌 **불변 asset + 사용자별 접근 grant**로 양쪽 Archive에 보존.

---

## 2. 핵심 화면

### 홈 — 우리만의 공간
![홈](screenshots/01-home.jpg)

커버 사진(길게 눌러 변경) + 커플 아바타 + D-day, **생일 D-day·만 나이 자동 계산** 칩, 다가오는 약속, 오늘의 질문(내 답은 비공개 🔒), 최근 추억.

### 꾸미기 공유 범위 — "나만 보기 vs 상대방도 적용"
![나만 보는 커버](screenshots/09-personal-cover.jpg)

커버 변경 시 **"우리 둘 다 💑 / 나만 보기 🔒"** 를 선택한다. 나만 보기는 `user_couple_settings`의 개인 오버라이드로 저장되어 **상대 화면에는 영향이 없고**, 배지를 누르면 공유 커버로 복귀한다. (내 화면 = 개인 커버 우선, 없으면 공유 커버)

### 캘린더 — 약속이 데이트 기록으로 이어진다
![캘린더](screenshots/02-calendar.jpg)

약속을 남기면 홈 glance에 뜨고, 지난 약속은 "이 날의 추억 남기기"로 자연스럽게 Memory 작성으로 이어진다 (약속 → RECORDED 전환).

### 데이트 추천 — 안정픽 1 + 새로운픽 1, 실제 장소 코스
![추천](screenshots/03-recommendation.jpg)

양쪽이 서로의 답을 못 보는 상태로 설문 → 규칙 기반 엔진이 **정확히 2개의 후보**(익숙한 취향의 안정픽 + 새로운 시도의 새로운픽)를 생성. "만날 동네"를 입력하면 카카오 로컬 API로 **실제 장소 3곳 코스**를 붙이고, 과거에 갔던 곳은 💗 표시. 투표도 비공개 — 갈리면 누가 뭘 골랐는지 밝히지 않고 절충안을 제시한다.

### 추억 & 지도
![추억](screenshots/04-memories.jpg)
![지도](screenshots/05-map.jpg)

카카오 장소 검색으로 추억에 장소를 달고 하트(1~5)로 평가하면, 그 평가가 **다음 추천의 선호 신호**로 적재된다. 방문한 장소는 OSM 타일 실지도에 핀으로 표시.

### 프로필 · My · 테마
![프로필](screenshots/06-profile.jpg)
![My](screenshots/07-my.jpg)
![테마](screenshots/08-themes.jpg)

카톡 스타일 프로필 뷰(큰 사진 + 사진 변경/정보 수정 분리), 관리 메뉴는 메인이 아닌 My 탭으로 분리. 테마는 3종(따뜻한 기록/초록빛 산책/우리의 밤) — **미리보기와 적용을 분리**하고, 서버에 revision 기반으로 저장해 기기 간 동기화·충돌을 처리한다. 테마는 개인 설정이라 상대 화면은 바뀌지 않는다.

---

## 3. 백엔드 아키텍처

### 모듈형 모놀리스 + 모듈 내부 클린 아키텍처

```text
server/<module>/
├─ presentation/   Controller — Request DTO → Command/Query 변환
├─ application/    usecase 단위 Service — Command/Query 객체로만 호출
│  ├─ command/     XxxCommand(입력) / XxxResult(출력)
│  ├─ query/       XxxQuery / XxxView
│  └─ port/        다른 모듈에 노출하는 유일한 창구 (인터페이스)
├─ domain/         엔티티 · 도메인 규칙 · repository 인터페이스
└─ infrastructure/
   ├─ jpa/         쓰기(CUD) 전용
   └─ mybatis/     조회 전용 — 화면 맞춤 읽기 모델
```

- **CQRS**: 쓰기는 JPA(엔티티 + dirty checking + 락), 조회는 MyBatis(응답 맞춤 View로 바로 매핑). 같은 테이블이라도 쓰기 모델과 읽기 모델은 별개 클래스.
- **모듈 경계**: 다른 모듈의 repository 직접 주입 금지 — 반드시 상대 모듈 application 계층의 **port**를 통한다. 이 규칙은 **ArchUnit 테스트가 CI에서 강제**한다.
- 비동기(푸시·미디어 처리·Archive export)는 outbox + worker 패턴.

### 설계에서 공들인 지점 (이력서 bullet 후보)

1. **프라이버시를 계약 수준에서 강제** — "상대 답 비공개"를 UI 숨김이 아니라 DTO/SQL/테스트 3중으로 강제. 조회 mapper SQL까지 membership 조건을 포함시키고 위반 시나리오를 통합 테스트로 커버.
2. **동시성 안전한 저장 용량 관리** — 업로드를 예약(intent)→전송→검증→확정 4단계로 설계. 양쪽이 동시에 업로드해도 같은 quota row를 `SELECT FOR UPDATE`로 잠그고, 최초 생성 경합은 `INSERT ... ON CONFLICT DO NOTHING`으로 해결(동시 업로드 race 테스트 통과). MIME 선언을 믿지 않고 magic bytes 실검사.
3. **재현 가능한 추천 엔진** — 규칙 기반 v1: 갈등 조건은 평균이 아니라 **더 좁은 쪽을 hard constraint**로(이동 30분 vs 90분 → 30분), 절대 비선호는 veto. 실행마다 `algorithm_version` + `input_snapshot`을 저장해 "왜 이 추천이 나왔는지" 재현 가능. LLM에게 영업시간·가격 같은 사실 생성을 맡기지 않는 원칙.
4. **결제·보상의 서버 권위** — 클라이언트 콜백만으로 Premium을 주지 않고 스토어 서버 검증(port 뒤 어댑터). `is_premium` 플래그 대신 결제자(subscriber)/혜택 커플(beneficiary) 분리. 광고 보상은 AdMob SSV HMAC 검증 + 이중지급 방지.
5. **모바일 재시도 대비** — 모든 생성·수정 API가 `Idempotency-Key` 지원. 상태 전이의 권위는 항상 서버.
6. **초대 보안** — 초대 토큰은 원문이 아닌 hash만 저장, 24시간 만료·1회 사용, 수락 트랜잭션에서 양쪽 활성 membership을 잠근 뒤 재검사(1인 1활성관계 불변식).

---

## 4. 테스트/검증 전략 (4-레이어)

| 레이어 | 도구 | 내용 |
|---|---|---|
| L1 서버 테스트 | JUnit + **Testcontainers**(실 PostgreSQL·Redis) + MinIO | H2 대체 없이 실제 DB 동작·락·제약 검증. ArchUnit으로 모듈 경계·계층 규칙 강제 |
| L2 API 시나리오 | Swagger UI / curl | 탭 2개로 **두 계정(지우·수지)** 시나리오 재현 — 프라이버시 불변식 눈으로 확인 |
| L3 앱 실조작 | **Expo Web + Chrome** | 네이티브 모듈은 platform adapter로 추상화하고 web stub 유지. 매 기능 완료마다 실제 클릭으로 검증 |
| L4 네이티브 | 시뮬레이터/실기기 (Expo Go·Dev Build) | 딥링크 `simctl openurl`, 푸시 `simctl push`, E2E는 Maestro (Xcode 설치 후 진행 예정) |

**완료 정의**: 테스트 통과 + L2/L3에서 실제 조작 확인, 둘 다.
표준 데모 상태(지우♥수지 커플, 사진·생일·추억·평가)는 시드 스크립트 한 번으로 재현된다.

---

## 5. 트러블슈팅 기록 (선별)

- **동시 업로드 quota race** — 두 계정이 동시에 quota row를 최초 생성하면 unique 충돌로 트랜잭션이 rollback-only가 되는 문제 → native `INSERT ... ON CONFLICT DO NOTHING`으로 존재 보장 후 락 획득하는 2단계로 재설계, 동시성 테스트로 고정.
- **Testcontainers × Docker 29** — 기본 Docker API 버전(1.32) 협상이 400으로 실패 → `~/.docker-java.properties`에 `api.version=1.44` 지정으로 해결(재현 절차 문서화).
- **웹/앱 렌더링 차이** — Expo Web에서 탭바(풀폭)와 콘텐츠(480px) 폭이 어긋나는 문제 → 실기기는 뷰포트 특성상 문제 없음을 확인하고, 웹 한정 480px 폰 프레임 래퍼로 시연 품질 확보.
- **실기기 API 접속** — 아이폰에서 `localhost`가 무의미한 문제 → Expo `hostUri`에서 개발 머신 LAN IP를 추론해 base URL 자동 구성(무설정 실기기 테스트).
- **추천 코스의 사실성** — LLM 생성 대신 카카오 로컬 API 실데이터 + 카테고리 매핑(CE7→카페투어 등)으로 코스 구성, 방문 이력과 조인해 "우리가 갔던 곳 💗" 표시.

---

## 6. 남은 로드맵

- Xcode 설치 후 iOS 시뮬레이터/실기기 네이티브 검증 (지도 SDK·푸시·딥링크·SecureStore)
- 카카오맵 네이티브 SDK adapter (현재 웹은 OSM 타일)
- 스토어 영수증 검증 실어댑터 (현재 port 뒤 DEV 어댑터)
- TestFlight 배포 + **시연 영상** 촬영
- Film(추억 영상) 1.1: EDL 기반 편집 — 원본 무수정, 자연어 편집은 제안→사용자 승인

---

## 부록 — 이력서용 3줄 요약

> **커플 데이트 앱 (1인 풀스택, Spring Boot + React Native)**
> - 프라이버시 불변식("서로의 답 비공개")을 DTO 계약·SQL·ArchUnit/통합테스트 3중으로 강제한 모듈형 모놀리스 설계 (클린 아키텍처, CQRS: JPA 쓰기/MyBatis 조회)
> - 예약→검증→확정 업로드 파이프라인과 row-lock + ON CONFLICT로 동시 업로드 정합성 확보, 모든 변경 API Idempotency-Key 지원
> - 규칙 기반 추천 엔진(제약 병합·veto·입력 스냅샷 재현성) + 카카오 로컬 API 실장소 코스, Testcontainers·Expo Web 크롬 2계정 실조작까지 4레이어 검증 체계 운영
