# CLAUDE.md

이 파일은 이 저장소에서 작업하는 Claude Code에게 주는 지침이다.

## 프로젝트

커플 앱 (모바일 전용). 두 사람이 **서로의 답을 보지 않은 채** 취향을 조율하고, 과거 데이트 기록을 학습해 다음 데이트를 추천하며, 그 경험을 Memory/Map/Story/Film으로 쌓는 앱.

핵심 문장: **함께할수록 우리를 더 잘 아는 커플 앱**

- 단일 원본 스펙: `COUPLE_APP_MOBILE_PRODUCT_DESIGN-2.md` (Product & Technical Blueprint v1.2)
- 진행 계획: `PROJECT_PLAN.md`
- 테스트 전략: `TESTING.md` — 로컬 Docker + 크롬(Swagger UI·Expo Web) + 시뮬레이터/실기기 4레이어
- 스펙과 코드가 충돌하면 **스펙이 기준**이다. 스펙을 바꿔야 한다면 코드보다 md를 먼저 고치고 사용자에게 확인받는다.
- 현재 상태: 코드 없음 (설계 문서만 존재). 스캐폴딩 전이다.

## 제품 3원칙 (모든 구현 판단의 기준)

1. **Together** — 둘이 함께한 경험은 공동 추억으로 쌓는다.
2. **Private Input, Couple Output** — 각자의 답은 보호하고, 함께 쓸 결론만 공유한다.
3. **Learn Our Story** — 질문·선택·기록·피드백으로 앱이 커플을 점점 더 잘 이해한다.

평가하지 않는 것: 상대방, 연애의 질, 데이트 만족도, 적극성, 궁합 점수. 피드백은 **추천 방식이 개인 취향에 맞았는지**만 학습한다.

## 절대 위반 금지 (Privacy Invariants)

스펙 13.1장. 이건 기능이 아니라 **테스트로 강제하는 불변식**이다. 코드 리뷰·구현 시 항상 확인한다.

1. 사용자 A의 survey/vote/feedback row를 사용자 B의 API로 조회할 수 없다.
2. 추천 응답에서 개인별 근거를 역산할 수 없다.
3. 커플은 항상 2명이므로 **평균·분포·응답 여부조차** 공개하지 않는다. ("상대가 3문항 남았어요" 같은 진행률 금지, "응답 대기 중"만 표시)
4. 관계 종료 즉시 상대의 활성 데이터 쓰기 권한이 사라진다.
5. 새 관계는 과거 Archive ID를 알더라도 조회할 수 없다.

파생 규칙:
- **응답 DTO에 `partnerAnswer` / `partnerVote` / `partnerFeedback` / 개인 점수 필드를 만들지 않는다.** 프런트에서 숨기지 말고 서버 계약에서 제거한다.
- 추천 이유는 공동 결과로 표현한다. ("상대가 멀리 가기 싫다고 했어요" ❌ → "오늘은 가까운 이동 범위가 두 분에게 적합해요" ✅)
- 오류 메시지에 상대 정보를 담지 않는다. ("상대 Archive 18GB 때문에 실패" ❌ → "저장공간 확인이 필요해요" ✅)
- 분석/크래시/광고 SDK에 질문 원문 답변, 개인 피드백, 개인 DNA, Memory 캡션·사진, 정밀 위치, couple ID를 보내지 않는다.
- `My Date DNA` 원점수와 개인 피드백은 UI에 노출하지 않는다. `Our Date DNA`는 긍정적 공동 항목만 보여준다.

## 기술 스택

| 영역 | 선택 |
|---|---|
| App | React Native + TypeScript, **Expo Development Build** (Expo Go 아님) |
| Navigation | React Navigation |
| Server State | TanStack Query |
| Local UI State | Zustand |
| Forms | React Hook Form + Zod |
| Secure Storage | Keychain/Keystore 기반 SecureStore |
| Push | APNs/FCM — 앱에서는 notification adapter로 추상화 |
| Deep Link | Universal Links + Android App Links |
| Maps | provider adapter (국내 대상이면 네이버/카카오 검토) |
| Backend | Java 21, Spring Boot, Spring Security, JPA — 모듈형 모놀리스 |
| Data | PostgreSQL, Redis, Object Storage |

Expo Go는 딥링크·Push·Apple 로그인·지도·네이티브 모듈 검증에 한계가 있다. **개발 기준은 Development Build.**

## 디렉터리 구조

```text
mobile/
├─ app/                    # route/screen entry
├─ src/
│  ├─ features/            # auth, connection, couple-home, questions, date-session,
│  │                       # recommendations, memories, map, story, archive,
│  │                       # billing, storage-manager, upload-queue, ads, date-explore,
│  │                       # film-library, film-editor, film-player, film-export
│  ├─ entities/
│  ├─ shared/              # api, components, hooks, storage, notifications, theme
│  └─ test/
├─ ios/ · android/ · e2e/

server/ (com.example.couple)
├─ auth · user · connection · couple · question
├─ date/{session,recommendation,feedback}
├─ memory · place · story · archive · media · notification
├─ billing · entitlement · quota · ad-reward
├─ film · film-render · film-edit-assistant
└─ common
```

기능별로 screen/api/hook/schema/component/test를 가까이 둔다(feature-sliced). 서버 DTO 타입은 OpenAPI에서 생성하되 **앱 도메인 모델과 동일시하지 않는다** — 매핑 레이어를 둔다.

## 백엔드 아키텍처 규칙 (클린 아키텍처)

모듈형 모놀리스 + 모듈 내부는 클린 아키텍처 계층을 따른다.

### 계층 구조 (모듈 공통)

```text
server/<module>/
├─ presentation/          # Controller — Request DTO 수신 → Command/Query 변환 → Response DTO 반환
├─ application/           # Service (usecase) — Command/Query 객체로만 호출됨
│  ├─ command/            # XxxCommand (CUD 입력), XxxResult (출력)
│  ├─ query/              # XxxQuery(조건), XxxView/XxxDto (조회 결과)
│  └─ port/               # 다른 모듈에 노출하는 인터페이스 (facade)
├─ domain/                # 엔티티, 도메인 규칙, repository 인터페이스
└─ infrastructure/
   ├─ jpa/                # CUD 전용 — JPA Entity, JpaRepository 구현
   └─ mybatis/            # 조회 전용 — Mapper interface + XML, 화면/응답 맞춤 조회 모델
```

### CQRS 분리: 조회 = MyBatis, CUD = JPA

- **쓰기(Create/Update/Delete)**: JPA. 엔티티 + 도메인 규칙 + 트랜잭션. dirty checking, 연관관계, unique/락 제약은 JPA 계층에서 처리한다.
- **읽기(조회)**: MyBatis. 화면·API 응답에 맞춘 전용 조회 모델(View/Dto)로 바로 매핑한다. JPA 엔티티를 조회 응답으로 재사용하지 않는다.
- 같은 테이블이라도 쓰기 모델(JPA Entity)과 읽기 모델(MyBatis result)은 별개 클래스다. 읽기 모델에는 setter·비즈니스 로직을 두지 않는다.
- MyBatis 조회 SQL에서도 privacy invariant를 지킨다 — 상대방의 survey/vote/feedback을 join으로라도 끌어오는 쿼리를 만들지 않는다. membership 검사 조건(`couple_id` + 요청자 소속)을 SQL 레벨에서 포함한다.

### Service 호출 규약

- Service는 **모듈별·핵심 기능별로 분리**한다. 하나의 거대 Service 금지. 예: `date` 모듈 안에서도 `DateSessionCommandService`, `DateSurveyCommandService`, `RecommendationService`, `DateVoteCommandService`, `DateSessionQueryService`처럼 usecase 단위로 나눈다.
- Service 메서드는 **Command/Query 객체만 받는다.** 낱개 파라미터 나열(`create(Long userId, String title, LocalDate date, ...)`) 금지 → `create(CreateDateSessionCommand cmd)`.
- Command 객체는 presentation 계층에서 Request DTO로부터 생성한다. Request DTO를 application 계층 안쪽으로 통과시키지 않는다.
- 계층 간 데이터 전달은 항상 DTO/Command/Result 객체다. JPA 엔티티를 Controller까지 노출하지 않는다.

### 모듈 간 의존 규칙

- **다른 모듈의 repository(JPA/MyBatis 모두)를 직접 호출하지 않는다.** 반드시 해당 모듈의 application 계층이 노출한 port(서비스 인터페이스)를 통한다.
  - ❌ `memory` 모듈에서 `CoupleMembershipRepository` 직접 주입
  - ✅ `memory` 모듈에서 `couple` 모듈의 `CoupleMembershipPort.validateActiveMember(coupleId, userId)` 호출
- 모듈 간 전달도 Command/Result 객체로 한다. 다른 모듈의 JPA 엔티티를 반환받지 않는다.
- 순환 의존이 생기면 port 인터페이스 분리 또는 도메인 이벤트(outbox)로 끊는다. Push·미디어 처리·Archive export는 스펙대로 outbox + worker 비동기.
- `common` 모듈은 순수 유틸/공통 타입만. 도메인 로직을 common에 넣지 않는다.
- 모듈 경계 위반은 ArchUnit 테스트로 강제한다 (Phase 0 CI에 포함).

## API 규약

- prefix `/api/v1`. 개인 관점은 `/me`, 현재 활성 관계는 `/couples/current`.
- 모든 생성·수정 요청은 `Idempotency-Key`를 지원한다 (모바일 재시도 대비).
- 모든 couple resource에서 서버가 현재 membership을 검사한다 (object-level authorization). ID 추측으로 타 커플 데이터 접근 불가.
- 미디어는 DB 바이너리가 아닌 object storage + 짧은 만료의 signed URL.
- 상태 전이의 권위(authoritative source)는 항상 서버다.
- 표준 오류 코드: `STORAGE_QUOTA_EXCEEDED`, `MONTHLY_UPLOAD_LIMIT`, `FILE_TOO_LARGE`, `VIDEO_DISABLED`, `ENTITLEMENT_CHANGED`, `PURCHASE_PENDING`, `PURCHASE_ACCOUNT_MISMATCH`, `REWARD_PENDING`, `AD_UNAVAILABLE`.

## 데이터 모델 핵심 제약

- 사용자별 `left_at IS NULL`인 membership은 **최대 1개** (활성 관계 1개).
- 커플별 활성 membership은 **정확히 2개**.
- `(session_id, user_id)` 기준 survey/vote/feedback unique.
- 사용자 상태는 별도 컬럼 하나로 신뢰하지 않고 `couple_membership` + `couple.status`로 판정한다.
- 추천 실행마다 `algorithm_version` + `input_snapshot`을 남겨 재현 가능하게 한다.
- 초대는 원본 토큰이 아니라 `token_hash`만 저장. 24시간 만료, 1회 사용.

## 도메인 규칙 요약

**연결** — 초대자 요청 + 상대의 명시적 수락이 모두 있어야 성립. 전화번호/연락처 업로드 없음. 이메일·전화번호 검색으로 일방 연결 불가. 수락 트랜잭션에서 양쪽 활성 membership을 **잠근 뒤 재검사**한다.

**Date Session 상태** — `DRAFT → WAITING_SURVEYS → GENERATING → READY_TO_VOTE → MATCHED → PLANNED → COMPLETED → ARCHIVED` (+ `CANCELLED`, `RECOMMENDATION_FAILED`). 둘 다 제출된 순간 입력 snapshot 고정. 계획 확정 후 원설문 변경 불가.

**추천** — 항상 **안정픽 1 + 새로운픽 1, 정확히 2개**. v1은 규칙 기반(설명 가능성 우선). 갈등 조건은 평균으로 뭉개지 않고 더 좁은 쪽을 hard constraint로 쓴다 (이동시간 30분 vs 2시간 → 30분). 안전·접근성·알레르기·절대 비선호는 항상 veto. **LLM이 영업시간·가격·거리 같은 사실을 생성하게 하지 않는다.**

**투표** — 같은 안 선택 시 즉시 `MATCHED`. 한 명이 `둘 다 괜찮음`이면 상대 선택으로 확정. 갈리면 누가 뭘 골랐는지 밝히지 않고 절충안 1개 제시. 재생성은 양쪽 투표를 초기화한다.

**종료** — 한 명의 단독 종료를 허용한다(안전·자기결정권). 본인 인증 + 최종 확인 후 즉시 공동 쓰기 차단. 공동 데이터는 **물리적 2벌 복제가 아니라 불변 asset + 사용자별 접근 grant**로 양쪽 Archive에 보존한다.

**용량** — 예약(`upload-intent`) → 전송 → 검증 → 확정(`READY`) 4단계. 판정식 `used + reserved + requested <= limit`, 양쪽 동시 업로드도 같은 quota row를 잠근다. MIME 선언을 믿지 않고 magic bytes·pixel·duration을 실검사한다. **다운그레이드해도 기존 파일을 자동 삭제·강제 압축하지 않는다.** 기존 데이터 열람/삭제/내보내기에 paywall을 걸지 않는다.

**결제** — 클라이언트 결제 성공 콜백만으로 Premium을 부여하지 않는다. 항상 스토어 서버 검증. `users.is_premium` 단일 플래그로 구현하지 않고 `subscriber_user_id`(결제자) / `beneficiary_couple_id`(혜택 대상)를 분리한다. 구독 2개여도 한도를 합산하지 않는다.

**광고** — 허용 placement는 `DATE_EXPLORE_NATIVE`, `DATE_EXTRA_REROLL_REWARDED` 둘뿐. Home·설문·질문·첫 추천·투표·피드백·Memory·Story·Archive·종료·삭제·결제·Film 전 화면은 **금지**. 전면/앱 실행/상시 배너 없음. 서버 설정 실패 시 광고 OFF. 보상은 AdMob SSV 서버 검증으로만 지급한다.

**Film** — 원본을 수정하지 않고 EDL(edit decision list)로 장면/효과를 저장한다. 얼굴 인식·감정 점수·연애의 질 평가를 넣지 않는다. milestone 확인 없이 "첫 만남", "프로포즈" 같은 사건을 만들어내지 않는다. 자연어 편집은 **제안만** 하고 적용은 사용자 승인 후. 모델이 만든 asset ID는 허용 목록 대조 필수. 캡션·사용자 입력은 데이터이지 모델 지시가 아니다. 사진 원본의 외부 모델 전송은 기본 OFF.

## 코딩 시 주의

- **새 화면/엔드포인트를 만들 때 스펙 6장(화면 35개)·10장·24장·32.4장에 이미 정의된 이름을 쓴다.** 임의로 새 이름을 짓지 않는다.
- 스펙의 가격·한도 수치(5,900원 / 1GB / 20GB / 500MB / 5GB 등)는 **검증 전 제안값**이다. 하드코딩하지 말고 `plan_policy` / entitlement로 읽는다.
- feature flag는 각각 독립이다: 월 구독 판매 / 영상 업로드 / 광고 노출 / `film_preview_enabled` / `film_local_export_enabled` / `film_server_export_enabled` / `film_natural_edit_enabled`.
- 결제·광고 서비스 장애가 질문·추억 열람·연결 종료를 막지 않도록 의존성을 분리한다.
- 문서 버전(v1.2)과 앱 출시 버전(1.0/1.1/1.5)은 다른 축이다. 혼동하지 않는다.
- 감시형 UX를 만들지 않는다: 상대 활동 타임라인, 미응답 반복 Push, 실시간 위치 추적, guilt 유발 문구 모두 금지.

## 명령어

```bash
make up          # postgres(5434)/redis(6379)/minio(9000) 기동
make server      # 서버 local 프로파일 (포트 8090, Swagger: /swagger-ui)
make test        # 서버 테스트 (ArchUnit + Testcontainers)

cd server && ./gradlew test        # 시스템 java는 17이지만 toolchain이 JDK21 자동 사용
cd mobile && pnpm web              # Expo Web → http://localhost:8081 (크롬 테스트용)
cd mobile && pnpm exec tsc --noEmit  # 타입 체크
```

로컬 포트: 서버 **8090** (8080은 타 프로젝트), PG **5434** (5432/5433은 타 프로젝트), Expo **8081**.
Testcontainers는 `~/.docker-java.properties`의 `api.version=1.44` 설정이 필요하다 (Docker 29 호환, 설정 완료됨).
dev 계정: `POST /dev/test-users {"displayName":"..."}` → accessToken 반환 (local 프로파일 한정).

실기기 테스트 시 iPhone은 `localhost`가 아니라 맥북 LAN IP 또는 개발 터널로 접속한다. 개발·스테이징·운영의 딥링크 도메인과 Push 인증서는 분리한다.

## 테스트 규칙 (상세: TESTING.md)

- 백엔드 통합 테스트는 H2가 아니라 **Testcontainers(실제 PostgreSQL/Redis)**. object storage는 로컬 MinIO.
- 크롬에서 직접 검증하는 두 경로를 항상 살려둔다:
  1. **Swagger UI** (dev 프로파일 한정) — 탭 2개로 A/B 두 계정 시나리오 재현
  2. **Expo Web** — 배포하지 않는 로컬 테스트 전용 타깃. 네이티브 모듈(지도/카메라/Push/IAP/SecureStore)은 platform adapter로 추상화하고 web stub을 유지한다. web 빌드가 깨지면 CI 실패.
- `/dev/*` 엔드포인트(테스트 계정·시드·클럭 조작)는 `local` 프로파일 한정이며 프로덕션 빌드에서 제외됨을 테스트로 보장한다.
- 딥링크는 `xcrun simctl openurl`, Push는 `xcrun simctl push`(로컬 페이로드) + notification outbox 조회로 검증한다. E2E 자동화는 Maestro.
- 새 기능 완료 정의: 테스트코드 통과 **+ L2(Swagger) 또는 L3(Expo Web)에서 실제 조작 확인** 둘 다.

## 완료 기준

MVP는 화면이 있는 상태가 아니라, **실제 두 계정에서** 다음이 끝까지 작동할 때 완료다:

> 가입 → 링크로 연결 → 서로의 답을 보지 않고 설문 완료 → 취향·과거 Memory 반영한 안정픽/새로운픽 제시 → 비공개 선택으로 계획 확정 → 각자 비공개 피드백 → Memory 저장 → Map/Story 반영 및 다음 추천에 반영 → 관계 종료 시 공동 쓰기 즉시 중단, 각자 Archive에서 정해진 범위만 열람.
