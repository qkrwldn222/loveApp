# 커플 데이트 앱

> **함께할수록 우리를 더 잘 아는 커플 앱.**
> 두 사람이 서로의 답을 보지 않은 채 취향을 조율하고, 과거 데이트 기록을 학습해 다음 데이트 코스를 추천하며,
> 그 경험을 추억·지도·스토리로 쌓는 모바일 앱입니다.

`Java 21` · `Spring Boot 3.5` · `JPA + MyBatis (CQRS)` · `PostgreSQL` · `Redis` · `MinIO(S3)`
`React Native (Expo)` · `TypeScript` · `TanStack Query` · `Zustand`

1인 풀스택 프로젝트 (기획 문서 기반 설계 → 백엔드 → 모바일 → 검증 자동화) · 2026.09 ~ 진행 중

---

## 화면

<table>
<tr>
<td width="33%"><img src="docs/portfolio/screenshots/01-home.jpg" alt="홈"></td>
<td width="33%"><img src="docs/portfolio/screenshots/03-recommendation.jpg" alt="데이트 추천"></td>
<td width="33%"><img src="docs/portfolio/screenshots/04-memories.jpg" alt="추억"></td>
</tr>
<tr>
<td align="center"><b>홈</b><br/>D-day · 생일 · 다가오는 약속 · 오늘의 질문(내 답은 비공개)</td>
<td align="center"><b>데이트 추천</b><br/>안정픽 1 + 새로운픽 1, 실제 장소 3곳 코스</td>
<td align="center"><b>추억</b><br/>장소·하트 평가가 다음 추천 신호로 적재</td>
</tr>
<tr>
<td><img src="docs/portfolio/screenshots/05-map.jpg" alt="지도"></td>
<td><img src="docs/portfolio/screenshots/09-personal-cover.jpg" alt="개인 커버"></td>
<td><img src="docs/portfolio/screenshots/08-themes.jpg" alt="테마"></td>
</tr>
<tr>
<td align="center"><b>지도</b><br/>방문한 장소를 핀으로 표시</td>
<td align="center"><b>꾸미기 공유 범위</b><br/>"우리 둘 다 / 나만 보기" 선택</td>
<td align="center"><b>테마</b><br/>미리보기와 적용 분리, revision 기반 동기화</td>
</tr>
</table>

---

## 설계 원칙

| 원칙 | 구현에서의 의미 |
|---|---|
| **Together** | 둘이 함께한 경험은 공동 추억으로 쌓인다 (Memory · Map · Story) |
| **Private Input, Couple Output** | 설문·투표·피드백 같은 개인 입력은 상대에게 절대 노출하지 않고, 함께 쓸 결론만 공유한다 |
| **Learn Our Story** | 질문·선택·장소 평가가 다음 추천에 반영된다 |

### 프라이버시는 문구가 아니라 테스트로 강제되는 불변식

- 응답 DTO에 `partnerAnswer`·`partnerVote` 같은 필드를 **아예 만들지 않는다**.
  프런트에서 숨기는 것이 아니라 서버 계약에서 제거한다.
- 커플은 2명뿐이라 평균조차 개인을 역산시킨다 → 진행률·응답 여부도 노출하지 않고 "응답 대기 중"만 표시한다.
- 조회 SQL에도 요청자 본인의 membership 조건을 항상 포함한다 (ID 추측으로 타 커플 데이터 접근 불가).
- 관계 종료 시 공동 데이터는 복제가 아니라 **불변 asset + 사용자별 접근 grant**로 양쪽 Archive에 보존한다.

---

## 아키텍처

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

도메인 모듈: `user` `connection` `couple` `question` `date` `memory` `media` `film`
`archive` `notification` `billing` `entitlement` `adreward` `common`

- **CQRS** — 쓰기는 JPA(엔티티 + dirty checking + 락), 조회는 MyBatis(응답 맞춤 View로 바로 매핑).
  같은 테이블이라도 쓰기 모델과 읽기 모델은 별개 클래스다.
- **모듈 경계** — 다른 모듈의 repository 직접 주입 금지. 반드시 상대 모듈 application 계층의 **port**를 통한다.
  이 규칙은 **ArchUnit 테스트가 CI에서 강제**한다.
- 비동기(푸시 · 미디어 처리 · Archive export)는 outbox + worker 패턴.
- 스키마는 Flyway가 관리한다 (`ddl-auto: validate`).

### 공들인 구현 포인트

1. **동시성 안전한 저장 용량 관리** — 업로드를 예약(intent) → 전송 → 검증 → 확정 4단계로 설계했다.
   양쪽이 동시에 업로드해도 같은 quota row를 `SELECT FOR UPDATE`로 잠그고, 최초 생성 경합은
   `INSERT ... ON CONFLICT DO NOTHING`으로 해결한다. MIME 선언을 믿지 않고 magic bytes를 실검사한다.
2. **재현 가능한 추천 엔진** — 규칙 기반 v1. 갈등 조건은 평균이 아니라 **더 좁은 쪽을 hard constraint**로
   병합하고(이동 30분 vs 90분 → 30분), 절대 비선호는 veto 처리한다. 실행마다 `algorithm_version` +
   `input_snapshot`을 저장해 "왜 이 추천이 나왔는지"를 재현할 수 있다.
   영업시간·가격 같은 사실 생성은 LLM에 맡기지 않고 카카오 로컬 API 실데이터로 구성한다.
3. **서버 권위 원칙** — 결제는 클라이언트 콜백이 아니라 스토어 서버 검증(port 뒤 어댑터)으로 확정한다.
   `is_premium` 플래그 대신 결제자(subscriber)와 혜택 커플(beneficiary)을 분리했다.
   광고 보상은 AdMob SSV HMAC 검증 + 이중지급 방지.
4. **모바일 재시도 대비** — 모든 생성·수정 API가 `Idempotency-Key`를 지원하고, 상태 전이의 권위는 항상 서버에 있다.
5. **초대 보안** — 초대 토큰은 원문이 아닌 hash만 저장하고 24시간 만료·1회 사용이다.
   수락 트랜잭션에서 양쪽 활성 membership을 잠근 뒤 재검사해 "1인 1활성관계" 불변식을 지킨다.

---

## 검증 전략 (4 레이어)

| 레이어 | 도구 | 내용 |
|---|---|---|
| L1 서버 테스트 | JUnit + **Testcontainers**(실 PostgreSQL · Redis · MinIO) | H2 대체 없이 실제 DB 동작 · 락 · 제약을 검증. ArchUnit으로 모듈 경계와 계층 규칙 강제 |
| L2 API 시나리오 | Swagger UI / curl | 탭 2개로 두 계정 시나리오를 재현해 프라이버시 불변식을 눈으로 확인 |
| L3 앱 실조작 | Expo Web + Chrome | 네이티브 모듈은 platform adapter로 추상화하고 web stub을 유지. 기능 완료마다 실제 클릭으로 검증 |
| L4 네이티브 | 시뮬레이터 / 실기기 | 딥링크 `simctl openurl`, 푸시 `simctl push`, E2E는 Maestro |

**완료 정의**: 테스트 통과 + L2/L3에서 실제 조작 확인, 둘 다 만족해야 한다.
표준 데모 상태는 시드 스크립트(`scripts/seed-test-couple.sh`) 한 번으로 재현된다.

---

## 로컬 실행

```bash
make up          # postgres(5434) · redis(6379) · minio(9000/9001) 기동
make server      # 서버 local 프로파일 기동 (http://localhost:8090)
make test        # 서버 테스트 (Testcontainers)

cd mobile && npm install
npm run web      # Expo Web (브라우저에서 실조작 검증)
npm start        # Expo Go / Dev Build
```

- Swagger UI: http://localhost:8090/swagger-ui (local · dev 프로파일에서만 활성)
- 데모 데이터: `./scripts/seed-test-couple.sh`
- 운영 비밀값은 전부 환경변수로 주입한다 (`APP_JWT_SECRET`, `APP_STORAGE_*`, `APP_KAKAO_REST_KEY` 등).
  저장소에 포함된 값은 로컬 개발용 기본값이다.

---

## 저장소 구조

```text
server/                     Spring Boot 모듈형 모놀리스
mobile/                     React Native (Expo), feature-sliced
  └─ targets/widget/        iOS 위젯 (D-day)
scripts/                    로컬 시드 · 데모 데이터
docs/portfolio/             포트폴리오 정리 문서 및 화면 스크린샷
COUPLE_APP_MOBILE_PRODUCT_DESIGN-2.md   제품 스펙 (단일 원본)
COUPLE_APP_MOBILE_PRODUCT_DESIGN-3.md
PROJECT_PLAN.md             단계별 진행 기록
TESTING.md                  검증 절차
```

더 자세한 설계 배경과 트러블슈팅 기록은 **[docs/portfolio/PORTFOLIO.md](docs/portfolio/PORTFOLIO.md)** 에 있습니다.

---

## 진행 중

- Xcode 설치 후 iOS 네이티브 검증 (지도 SDK · 푸시 · 딥링크 · SecureStore)
- 카카오맵 네이티브 SDK 어댑터 (현재 웹은 OSM 타일)
- 스토어 영수증 검증 실어댑터 (현재 port 뒤 DEV 어댑터)
- Film(추억 영상) 1.1 — EDL 기반 편집, 원본 무수정 · 자연어 편집은 제안 후 사용자 승인

> 화면에 보이는 인물·이름·생일은 모두 데모용 가상 데이터입니다.
