# 프로젝트 진행 계획

> 기준 문서: `COUPLE_APP_MOBILE_PRODUCT_DESIGN-2.md` (v1.2)
> 작성일: 2026-09-15 / 최종 갱신: 2026-09-15
>
> **진행 현황 (2026-09-15):**
> - ✅ Phase 0 완료 — 서버(클린아키텍처+JPA/MyBatis+ArchUnit), 모바일(Expo+탭), Docker Compose, 테스트 인프라
> - ✅ Phase 1 완료 — 초대 링크/코드, 잠금 수락, 딥링크 수락 UI, notification outbox, PATCH couple, Home
> - ✅ Phase 2 핵심 완료 — upload-intent→MinIO presigned→검증→확정, quota 원장(동시성 테스트 통과), Memory CRUD, 장소, 오늘의 한 장, Story/Map 조회, 모바일 Memory·Story 탭
> - ✅ Phase 2 잔여 완료 (2026-09-16) — OUR FILM 1단계(자동 EDL + 앱 재생), 삭제 시 고아 asset quota 회복, 개인 메모 API+UI, Map 리스트 화면
> - Phase 2에서 의도적으로 남긴 것 — 지도 provider SDK 연동(0장 결정 필요, 리스트 폴백 유지), 휴지통 7일 보관(현재 즉시 삭제, TODO 표시)
> - ✅ Phase 3 완료 (2026-09-16) — Date Session 상태머신, 비공개 설문(제출 시 snapshot 고정), 규칙 기반 추천 v1(안정픽/새로운픽, min 제약, avoid veto, algorithm_version+input_snapshot), 비공개 투표(동일/EITHER/절충안/reroll 1회), 비공개 피드백→신호, 오늘의 질문, Our Date DNA. E2E: 크롬(지우)+API(수지) 2계정으로 전 루프 완주
> - Phase 3에서 의도적으로 남긴 것 — 실제 장소 데이터 연동(카탈로그 기반 스타일 추천만), 설문 필드 암호화(TODO Phase 4), WebSocket 동시 투표 UX(1.5)
> - 테스트 계정 규칙: 지우♥수지 고정 (`scripts/seed-test-couple.sh`, 장소 여의도·이도)
> - ✅ Phase 4 완료 (2026-09-16) — 단독 연결 종료(즉시 쓰기 차단, 세션 자동 취소, 중립 알림, 차단 옵션), Archive snapshot(불변 asset+grant, 공동 데이터+본인 메모만), 조회/내보내기/삭제, 계정 삭제, privacy invariant 테스트 7종. 크롬 실검증 완료
> - Phase 4에서 의도적으로 남긴 것 — 종료 시 비밀번호/생체 최종 인증(TODO 출시 전), export job queue(현재 동기 JSON), 신고 기능, grant 전부 해제된 객체의 물리 삭제 배치
> - ✅ Phase 5 완료 (2026-09-16, 스토어 미연동 범위) — plan_policy(불변 버전)·entitlement 판정(결제자/혜택커플 분리, media·date 한도 전환), billing(StoreVerificationPort 뒤 DEV 어댑터, verify/restore/beneficiary, 영수증 재귀속 차단, webhook 멱등 스텁, 종료 시 혜택 해제), ad-reward(정책·intent·SSV HMAC·이중지급 방지·reroll 크레딧), Paywall UI. 27장 테스트 7종 통과
> - Phase 5에서 의도적으로 남긴 것(스토어/AdMob 계정 필요) — App Store Server API/Play Developer API 실검증 어댑터, RTDN/App Store 알림 서명 검증+상태 재조회+일일 대사, AdMob SDK 통합+실 SSV 공개키 검증, Date Explore 화면+네이티브 광고, UMP/ATT, sandbox 결제 실기기 테스트
> - **전 Phase(0~5) 로컬 구현 완료.** 다음: git 초기화, 스토어 계정 연동, 실기기 검증, 출시 준비(27장 체크리스트 잔여)
> - ✅ v1.3 디자인 시스템 (2026-09-16) — 3테마(warm/sage/midnight) 토큰·ThemeProvider·전 화면 HEX 제거, 테마 선택 화면(미리보기/적용 분리), user_preferences API(revision 충돌). 크롬 검증: 즉시 적용·서버 저장·상대 무영향·INVALID_THEME
> - **최종 목표 확정: 앱스토어 출시 수준 + 포트폴리오(시연 영상).** iOS 네이티브 검증에는 Xcode 설치 필요
> - ✅ 기초기능 1차 (2026-09-16) — V10: 생일(만나이·다음 생일 D-day 칩)·동그란 아바타·홈 커버(길게 눌러 변경, scrim)·couple_events 캘린더(월 그리드·약속→'추억 남기기' 프리필→RECORDED 연결)·장소 검색 어댑터(카카오, 키 없으면 수기 폴백)·하트 평가→CAT 신호. 탭 재구성(홈·캘린더·데이트·추억·My), 관리 메뉴는 My로 이동. 크롬 전 플로우 검증
> - ✅ 카카오 장소 검색 연동 (2026-09-16) — REST 키 적용(scripts/.env, gitignore), 실검색→선택→좌표·분류 저장, 카테고리 매핑(카페→CAFE_TOUR)→하트 평가 시 추천 신호 적재 확인, 우리의 장소 화면에 좌표 산점 미니맵(지도 SDK는 native adapter로 추후 교체)
> - ✅ 기념일 자동 계산 (2026-09-17) — Anniversaries 유틸(100단위·1000단위·주년, 첫날=1일 기준), CoupleAccessPort.findStartedOn, 홈 강조 칩(100일 💕 D-5) + 캘린더 ANNIVERSARY 항목. 단위테스트 4종 + 크롬 확인
> - ✅ 오늘의 질문 상호 공개 (2026-09-17) — 스펙 4.2 v1.2.1: RELATIONSHIP 질문은 둘 다 답하면 자동 상호 공개(제출 전 고지), PREFERENCE 원답 비공개 유지. 답변 API text 지원(500자), 한쪽만 답한 상태에선 상대 답·힌트 미노출 검증. 홈 카드 3상태(입력→대기 중→공개) 크롬 확인
> - ⏸ D-day 홈 위젯 (2026-09-17, 일시 중지) — 코드 완성 + 시뮬레이터 빌드 성공. @bacons/apple-targets로 DdayWidget 타깃(WidgetKit, small/medium, 자정 갱신 타임라인), App Group(group.com.loveapp.couple) UserDefaults로 앱→위젯 데이터 전달(widgetSync.ts, iOS 외 no-op), app.json 번들ID com.loveapp.couple. **남은 것: iOS 시뮬레이터 런타임 다운로드(Xcode Settings>Components에서 받는 게 확실) 후 시뮬레이터 검증만.** CocoaPods 1.17 brew 설치됨, prebuild 산출물은 ios/ (재생성: npx expo prebuild -p ios --clean)
> - ✅ 앨범 모아보기 (2026-09-17) — 추억 탭 월별 헤더 그룹핑 + 장소 필터 칩(등장 횟수순, 클라이언트 그룹핑). 크롬 검증(이도 필터)
> - ✅ Our Date DNA (2026-09-17) — 기존 date 모듈 /date-dna를 "커플 합산"에서 "둘 다 같은 방향(min·max 판정)"으로 업그레이드. preference_signals 집계는 question 모듈 PreferenceSignalPort.findCoupleDimensionAggregates(개인 귀속 없는 min/max만)로 노출. 성향 차원(웨이팅·활동량·novelty·인파·예산)은 양극 모두 긍정 문구. 데이트 탭 DNA 카드 + tryNext. 검증: 양쪽 카페 5점+웨이팅 OK → "감성 카페 투어·맛집 웨이팅쯤은 거뜬한 우리"
> - ✅ 데이트 가계부 (2026-09-17) — V14 date_expenses(공동 장부), POST/DELETE/GET ?month=, 조회는 MyBatis(ExpenseRow). 반반 정산 제안(차액/2, 관점별 문구). 캘린더 하단 카드(합계·나/상대·항목·인라인 추가). 검증: 168,000원 3건 양쪽 관점 정산 36,000원 일치 + 크롬 카드
> - ✅ 날씨 연동 추천 (2026-09-17) — WeatherPort + Open-Meteo 어댑터(무키). 만날 동네 좌표(장소 검색 첫 결과)→당일 예보, 비 60%↑면 야외(-0.35)/실내(+0.1) 가중치(veto 아님)+"비 예보" 이유 문구. weather는 input_snapshot에 포함(재현성), 조회 실패는 null로 추천 무중단. 단위테스트 3종 + 실예보 스냅샷 확인
> - ✅ 푸시 알림 실구현 (2026-09-17) — V13 push_tokens+outbox dedup_key. PushSender SPI: LoggingPushSender(로컬 기본)/ExpoPushSender(`app.push.mode=expo`, FCM 키 없이 Expo Push API — Dev Build 실기기용). OutboxDispatcher 10초 폴링(PENDING→SENT/NO_TOKEN/FAILED). 트리거 4종: 약속 전날 18시 리마인드·기념일 아침 9시(publishOnce dedup)·상대 추억 생성·질문 상호 공개. 스케줄러는 소유 모듈(memory/couple)에 두고 port로만 발행. 모바일 expo-notifications 토큰 등록(web no-op). 검증: /dev/run-notifiers ×2 → dedup 1회 적재, 토큰 등록 후 SENT+발송 로그 확인. 감시형 푸시(미응답 독촉) 없음
> - ✅ 포트폴리오 정리 1차 (2026-09-17) — `docs/portfolio/PORTFOLIO.md` + 핵심 화면 스크린샷 9장(`docs/portfolio/screenshots/`): 홈·캘린더·추천코스·추억·지도·프로필·My·테마·나만보는커버. 이력서용 3줄 요약 포함
> - ✅ 꾸미기 공유 범위 (2026-09-16) — V12 user_couple_settings(개인 커버 오버라이드), 커버 변경 시 "우리 둘 다 💑 / 나만 보기 🔒" 선택, 내 화면 = 개인 우선·없으면 공유, PUT·DELETE /couples/current/my-cover, 공유 커버 적용 시 내 오버라이드 자동 해제, 홈에 🔒 배지(누르면 공유로 복귀). 검증: 두 계정 API + 크롬(배지·복귀). 시드 스크립트가 데모 상태(손석구·신시아·남산 커버·생일) 자동 복원
> - ✅ 웹 폰 프레임 (2026-09-16) — 크롬(웹)에서 탭바가 풀폭·콘텐츠는 480px라 어긋나던 것 수정: 웹에서만 앱 전체를 480px 프레임으로 감쌈(실기기는 뷰포트=화면이라 원래 문제 없음). API base URL이 Expo hostUri에서 맥 LAN IP를 자동 추론 → 아이폰 Expo Go에서 무설정 접속 가능
> - ✅ 실지도 + 장소 코스 추천 (2026-09-16) — 우리의 장소에 OSM 타일 실지도(줌 자동, 핀+라벨, 어트리뷰션; 네이티브에선 카카오맵 SDK로 교체 예정), 세션에 '만날 동네' 입력 → 추천 후보마다 카카오 실장소 코스 3곳(stops_json) + 방문했던 곳 💗 표시. 검증: 성수동 → 안정픽 카페 코스에 5TO7💗, 새로운픽 전시관 코스
> - 대기: #31 꾸미기 공유 범위(나만/상대도 적용) 설계, Xcode 설치(네이티브 검증·시연 영상)

---

## 0. 시작 전에 정해야 할 것 (블로커)

설계서 18장에 권장 기본안이 있지만, 아래는 코드를 쓰기 전에 **실제로 결정**해야 진행이 막히지 않는다.

| # | 결정 항목 | 권장안 | 왜 지금 필요한가 |
|---:|---|---|---|
| 1 | 팀 규모·기간 | — | Phase 병렬화 가능 여부가 갈린다 |
| 2 | 앱 배포 대상 국가 | 한국 우선 | 지도 provider, 결제 정책, 개인정보 고지가 달라진다 |
| 3 | 지도 provider | 네이버 or 카카오 (adapter 뒤) | Phase 2 Map 구현의 선행 조건 |
| 4 | 장소 데이터 소스 | 초기엔 사용자 수기 입력 + 최소 검색 | 추천 엔진의 "실제 장소 연결" 범위를 정한다 |
| 5 | 인프라 | AWS(S3+RDS+ElastiCache) 등 1개 | object storage / presigned URL 구현이 바뀐다 |
| 6 | 딥링크 도메인 | `app.<도메인>` 3환경 분리 | Phase 1 초대 링크의 선행 조건 |
| 7 | Apple Developer 계정 | 실기기 Push·TestFlight에 필수 | Phase 1 Push 검증이 막힌다 |
| 8 | 저장소 형태 | 모노레포(mobile + server) 권장 | 스캐폴딩 구조가 바뀐다 |

**1~8이 다 정해지기 전에도 Phase 0의 상당 부분(앱 셸, 디자인 토큰, 서버 골격, DB 스키마, OpenAPI 계약)은 시작할 수 있다.** 3·4·5·6·7만 각 Phase 직전에 맞추면 된다.

---

## 1. 전체 로드맵

설계서 16장의 Phase 정의를 따르되, 실행 순서와 검증 게이트를 붙였다.

```mermaid
flowchart LR
    P0[Phase 0<br/>기반] --> P1[Phase 1<br/>연결·공동공간]
    P1 --> P2[Phase 2<br/>Memory 자산]
    P2 --> P3[Phase 3<br/>추천 킬러기능]
    P3 --> P4[Phase 4<br/>신뢰·종료]
    P4 --> P5[Phase 5<br/>수익화·출시]
    P2 -.Film 1단계.-> P2
    P5 --> R1[1.1<br/>MP4·편집]
    R1 --> R15[1.5<br/>Wedding·말로편집]
```

순서를 이렇게 두는 이유: **Phase 2(Memory)를 Phase 3(추천)보다 먼저** 한다. 추천 엔진의 Date History 축이 Memory 데이터에 의존하고, Memory 없이 만든 추천은 검증할 데이터가 없다.

---

## 2. Phase별 상세

### Phase 0 — 기반

목표: 두 저장소가 서로 통신하고, 로그인 한 번이 끝까지 되는 상태.

- [ ] 모노레포 스캐폴딩 (`mobile/`, `server/`, `docs/`)
- [ ] RN + Expo **Development Build** 부팅, React Navigation 골격
- [ ] 디자인 토큰 (색/타이포/spacing/radius), 공통 컴포넌트 10~15개
- [ ] API client (TanStack Query + 인증 인터셉터 + 오류 정규화)
- [ ] 로그/분석 **추상화 레이어** — 민감 필드 마스킹을 이 레이어에서 강제
- [ ] Spring Boot 모듈형 모놀리스 골격 + Flyway migration + Docker Compose(PostgreSQL, Redis)
- [ ] 클린 아키텍처 계층 골격: presentation / application(command·query·port) / domain / infrastructure(jpa·mybatis) — CLAUDE.md 규칙 참조
- [ ] JPA(CUD) + MyBatis(조회) 병행 설정, 샘플 usecase 1개로 패턴 확립 (Command 객체 → Service → Result)
- [ ] ArchUnit 테스트: 모듈 간 repository 직접 참조 금지, 계층 의존 방향 강제
- [ ] 테스트 인프라 (TESTING.md 8장): Swagger UI(dev), `/dev/*` 시드·토큰·클럭 API(local 한정), Testcontainers + MinIO, Expo Web 타깃 + platform adapter, notification outbox, Maestro 스모크 1개
- [ ] OpenAPI 계약 작성 → 앱 타입 코드 생성 파이프라인
- [ ] 환경 분리 (dev/staging/prod): 딥링크 도메인, Push 인증서, 스토어 sandbox
- [ ] CI: lint + type check + unit test + 서버 test
- [ ] `plan_policy` / entitlement / usage_ledger / 광고 placement ID **스키마만** 미리 설계

완료 게이트: iOS 시뮬레이터 + Android 에뮬레이터에서 소셜 로그인 → `/me` 호출 성공, CI 그린.

### Phase 1 — 연결과 공동 공간

화면 1~8, 22. 목표: 두 기기가 실제로 커플로 연결된다.

- [ ] 회원가입·프로필 (Apple / Google / 이메일 magic link)
- [ ] 초대 생성: 원본 토큰 + 6자리 코드, **`token_hash`만 저장**, 24h 만료, 1회 사용
- [ ] 초대 수락: 링크 preview → 명시적 수락 → 트랜잭션 내 양쪽 활성 membership **잠금 후 재검사**
- [ ] 앱 미설치 / 로그아웃 / 다른 계정 케이스 처리
- [ ] rate limit (코드 입력 실패, 초대 생성), 자기초대·차단 거절
- [ ] Couple Setup (시작일, 커플명, 대표사진, 기념일), Couple Home, D-Day
- [ ] Push (APNs/FCM) + Universal Link / App Link
- [ ] 알림 카테고리 on/off, quiet hours

완료 게이트 (E2E #1): **기기 A 초대 → 기기 B 딥링크 수락 → 양쪽 Home 전환.** 동시 수락 race condition 테스트 통과.

⚠️ 여기가 가장 위험한 구간이다. 딥링크 + Push + 실기기 2대 + 동시성이 한꺼번에 걸린다. 일정 버퍼를 여기에 둔다.

### Phase 2 — Memory 기반 데이터 자산

화면 17~20, 26, 28, 31. 목표: 추천이 학습할 데이터가 쌓이기 시작한다.

- [ ] Memory CRUD (제목/날짜/공개범위/공동 캡션/개인 메모/장소/태그)
- [ ] 사진 업로드: **upload-intent 예약 → presigned PUT → 서버 검증 → `READY` 확정**
- [ ] 파일 검증 (magic bytes, pixel 수, 실제 bytes), 썸네일·변환본 분리
- [ ] `storage_quotas` + `usage_ledger` 원장, 동시 업로드 잠금
- [ ] Storage Manager / Upload Queue 화면, 80·95·100% 안내
- [ ] 장소 연결 + OUR MAP (provider adapter)
- [ ] OUR STORY 타임라인, 오늘의 한 장, milestone
- [ ] **OUR FILM 1단계**: EDL 생성 + 앱 내 재생 (MP4 없음)

완료 게이트: 1GB 직전 양쪽 동시 업로드에서 한도 초과 게시 없음. 업로드 재시도 중복 차감 없음. EXIF GPS 미동의 시 미저장 확인.

### Phase 3 — 핵심 킬러 기능

화면 9~16, 21. 목표: 제품의 차별점이 동작한다.

- [ ] Preference / Relationship 질문, `preference_signals` 적재
- [ ] Date Session 생성 → 각자 비공개 설문 → 상태 머신 전이
- [ ] Date History 특징 추출 (30/90/180일 카테고리 빈도, 재방문, 경과일, novelty 후보)
- [ ] **규칙 기반 추천 v1**: hard constraint 필터 → 교집합 → 안정픽/새로운픽 2개
- [ ] 추천 이유 생성 (점수 기여도 상위 근거만, 개인 출처 비노출)
- [ ] 비공개 투표 + Match/절충, reroll 1회
- [ ] 비공개 추천 피드백 (`PERFECT`/`GOOD`/`NEUTRAL`/`NOT_FOR_ME` + 조정 태그)
- [ ] Our Date DNA (긍정적 공동 요약만)

완료 게이트 (E2E #2, #3): 양쪽 설문 → 추천 2안 → 일치 → Plan 생성 → 피드백 비공개 확인 → Memory 생성 → Map/Story 반영.

추천 품질은 이 단계에서 완성되지 않는다. **설명 가능성과 재현성(`algorithm_version` + `input_snapshot`)을 먼저 확보**하고, 가중치 튜닝은 데이터가 쌓인 뒤 한다.

### Phase 4 — 신뢰와 종료

화면 23, 24. 목표: 사용자가 안심하고 떠날 수 있다.

- [ ] 연결 종료 (본인 인증 → 즉시 공동 쓰기 차단 → 중립 알림)
- [ ] Archive snapshot: **불변 asset + 사용자별 grant** 방식 (물리 2벌 복제 금지)
- [ ] 차단, 신고, 재연결 차단
- [ ] 데이터 내보내기 (job queue + 짧은 유효기간), 계정 삭제
- [ ] 개인 보관 부담 원장 (재연결로 무료 용량 무한 확보 방지)
- [ ] **privacy invariant 5개 자동 테스트** + 권한 침투 테스트

완료 게이트 (E2E #4): 연결 종료 → 양쪽 Archive 분리 → 재초대 차단. 새 커플에서 과거 Archive ID 조회 불가.

### Phase 5 — 수익화 및 출시 검증

화면 25, 27, 29, 30. 목표: 공개 출시 가능.

- [ ] `plan_policy` → `entitlement_snapshot` 판정 (결제자 / 혜택 커플 분리)
- [ ] StoreKit / Play Billing 구매·복원, **서버 검증 필수**
- [ ] Apple 서버 알림 / Google RTDN 처리 + 일일 대사 작업
- [ ] 구독 상태별 혜택 (`PENDING`/`ACTIVE`/`GRACE`/`ON_HOLD`/`EXPIRED`/`REVOKED`)
- [ ] Date Explore 화면 + `DATE_EXPLORE_NATIVE` 네이티브 광고
- [ ] `DATE_EXTRA_REROLL_REWARDED` 보상형 + **AdMob SSV 서버 검증**
- [ ] 동의 관리(UMP) / ATT, 빈도 제한, kill switch
- [ ] 비용 대시보드 + 예산 알림 (50/80/100%)

완료 게이트: 설계서 27장 체크리스트 13개 전부 통과.

### 출시 후: 1.1 / 1.5

- **1.1** — Film 간단 편집 + 기기 내 MP4 렌더링. native renderer adapter PoC 선행 필수. 실기기 발열·메모리·디스크 테스트가 관문.
- **1.5** — Wedding 템플릿, 말로 편집(자연어 → 편집 명령 JSON → 승인), 서버 렌더링 worker, 원본 영상 업로드 검토.

---

## 3. 횡단 작업 (매 Phase마다)

| 항목 | 규칙 |
|---|---|
| Privacy invariant 테스트 | Phase 3부터는 **새 API마다** 추가한다. 나중에 몰아서 하지 않는다 |
| Idempotency | 모든 mutation에 키 적용. 새로 만들 때 함께 넣는다 |
| OpenAPI 갱신 | 엔드포인트 추가 시 계약 먼저 → 타입 생성 → 구현 |
| 실기기 검증 | Phase 1·2는 시뮬레이터로 부족하다. iPhone 실기기 필수 |
| 분석 이벤트 | 상태 이벤트만 (`submitted`, `matched`, `memory_created`). 원문 금지 |

---

## 4. 리스크와 대응

| 리스크 | 영향 | 대응 |
|---|---|---|
| 딥링크 + Push 실기기 검증 지연 | Phase 1 전체 블로킹 | Phase 0에서 Apple Developer 계정·도메인 먼저 확보. 딥링크 hello-world를 Phase 0 말에 미리 뚫는다 |
| 추천 품질이 "그럴듯하지 않음" | 핵심 가치 실패 | 규칙 기반 + 설명 가능성 우선. 내부 dogfooding 커플 5~10쌍으로 추천 이유를 정성 평가 |
| 콜드스타트 (Memory 0개) | 첫 추천이 빈약 | 초기 질문 5개 + 당일 설문 비중 상향. 설계서 7.1 정책 그대로 |
| 장소 데이터 확보 비용 | Map/코스 품질 | MVP는 사용자 수기 입력 + 최소 검색. 자동 코스 최적화는 MVP 제외 |
| 저장 비용 폭증 | 운영 적자 | quota 원장을 Phase 2에 **함께** 넣는다. 나중에 붙이면 데이터 정합성이 깨진다 |
| 스토어 심사 (커플 2인 혜택) | 출시 지연 | 리뷰 노트에 "1인 결제 → 활성 커플 2인 혜택" 명시. 설계서 27장 |
| 광고 SDK 개인정보 신고 누락 | 리젝 | Phase 5에서 SDK 수집 항목을 실제로 점검. 타기팅 값 전달 금지 규칙은 코드로 강제 |
| Film 기기 렌더링 성능 | 1.1 출시 불가 | 1.1 착수 전 **PoC 필수**. 저사양 기기 3종 실측 후 한도(60초/30장/720p) 확정 |

---

## 5. 지금 당장 할 일 (다음 세션)

1. **0장의 결정 1~8 확정** — 특히 3·5·6·8
2. 모노레포 스캐폴딩: `mobile/` (Expo Dev Build) + `server/` (Spring Boot) + Docker Compose
3. DB 초기 migration: `users`, `user_profiles`, `devices`, `couples`, `couple_memberships`, `couple_invites`, `blocks`
4. OpenAPI 최소 계약: 10.1 인증·프로필 + 10.2 초대·연결
5. CI 파이프라인 구성
6. 스캐폴딩 후 `CLAUDE.md`의 "명령어" 섹션 채우기

---

## 6. 진행 지표

설계서 15장의 North Star: **월간 공동 경험 완성 커플 수** — 한 달 안에 `데이트 확정 → Memory 생성`까지 완료한 활성 커플 수.

개발 단계 퍼널 계측은 Phase 3 완료 시점부터 붙인다. 그 전에는 E2E 시나리오 4개의 통과 여부가 실질 지표다.
