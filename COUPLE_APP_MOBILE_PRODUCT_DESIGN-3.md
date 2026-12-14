# 커플 앱 Mobile-Only 전체 설계서

> 문서 상태: Product & Technical Blueprint v1.3 — 모바일 디자인 시스템·3개 테마·테마 변경 기능  
> v1.3 변경: 34~38장에 디자인 기준, 대표 화면 배치, 개인별 테마 선택·동기화·검증 규칙을 추가한다.  
> v1.2 변경: 28~33장에 사진 기반 OUR FILM을 추가한다. 원본 영상 업로드와 결과 영상 내보내기는 별개 기능이다.  
> 변경 원칙: 20~27장의 상품·권한 정책을 추가하고 기존 MVP 범위에 결제·광고·용량 제어를 포함한다. 가격과 한도는 출시 전 검증할 제안값이다.  
> 대상 클라이언트: iOS / Android 앱 전용  
> 권장 스택: React Native + Spring Boot + PostgreSQL  
> 핵심 문장: **함께할수록 우리를 더 잘 아는 커플 앱**

---

## 1. 제품 정의

이 앱은 단순한 커플 사진첩이나 질문 앱이 아니다. 두 사람이 각자 솔직하게 입력한 취향을 노출하지 않은 채 조율하고, 지금까지 함께한 데이트 기록을 학습해 다음 데이트를 제안하며, 그 경험을 다시 추억으로 쌓는 앱이다.

핵심 루프는 다음과 같다.

```mermaid
flowchart TD
    A[서로 알아가기] --> B[비공개 데이트 설문]
    B --> C[안정픽·새로운픽 추천]
    C --> D[공동 선택과 실제 데이트]
    D --> E[Memory·Map 기록]
    E --> F[비공개 추천 피드백]
    F --> G[취향·히스토리 학습]
    G --> B
```

### 1.1 제품의 세 원칙

1. **Together**: 둘이 함께한 경험은 공동 추억으로 쌓는다.
2. **Private Input, Couple Output**: 각자의 답은 보호하고 함께 사용할 결론만 공유한다.
3. **Learn Our Story**: 질문, 선택, 과거 기록, 추천 피드백을 통해 앱이 커플을 점점 더 잘 이해한다.

### 1.2 평가하지 않을 대상

- 상대방
- 연애의 질
- 데이트가 행복했는지 여부
- 누가 더 적극적인지
- 두 사람의 궁합 점수

피드백은 오직 **앱이 제안한 추천 방식이 개인 취향에 맞았는지**를 학습하는 데 사용한다.

---

## 2. 사용자와 관계 모델

### 2.1 기본 규칙

- 한 사용자는 동시에 하나의 `ACTIVE` 커플 관계만 가질 수 있다.
- 계정 생성만으로 앱 사용은 가능하지만, 공동 기능은 연결 완료 후 열린다.
- 연결은 초대자의 요청과 상대의 명시적 수락이 모두 있어야 성립한다.
- 전화번호나 연락처 전체 업로드는 MVP에서 사용하지 않는다.
- 상대방의 이메일·전화번호를 검색해서 일방적으로 연결할 수 없다.
- 연결이 종료돼도 계정은 유지되며 공동 데이터는 각자의 개인 Archive로 전환된다.
- 재결합은 과거 관계 복원이 아니라 새 연결로 처리한다. Archive 병합은 MVP에서 지원하지 않는다.

### 2.2 관계 상태

| 상태 | 의미 | 허용 동작 |
|---|---|---|
| `SOLO` | 활성 관계 없음 | 초대 생성, 초대 수락, 개인 Archive 열람 |
| `INVITING` | 내가 보낸 유효 초대 존재 | 공유, 취소, 재발급 |
| `INVITED` | 받은 초대 확인 중 | 수락, 거절 |
| `ACTIVE` | 커플 연결 활성 | 모든 공동 기능 |
| `DISCONNECT_PENDING` | 연결 종료 확인 절차 | 취소 또는 최종 종료 |
| `ARCHIVED` | 종료된 과거 관계 보유 | 개인 Archive 열람·내보내기·삭제 |

서버는 사용자의 현재 상태를 별도 컬럼 하나로 신뢰하기보다 `couple_membership`과 `couple.status`를 기준으로 판정한다.

---

## 3. 상대방 연결 방식

### 3.1 MVP 연결 수단

두 방식을 함께 제공하되 동일한 초대 토큰을 사용한다.

1. **앱 링크 공유**: 카카오톡, 문자, 메신저로 `https://app.example.com/invite/{token}` 공유
2. **6자리 초대코드**: 상대가 앱 안에서 직접 입력

QR 코드는 1.5 이후 같은 토큰을 표시하는 보조 수단으로 추가할 수 있다.

### 3.2 초대 생성

1. 사용자가 `상대 초대하기`를 누른다.
2. 서버는 암호학적으로 안전한 원본 토큰과 사람이 입력할 6자리 코드를 만든다.
3. DB에는 원본 토큰이 아닌 `token_hash`만 저장한다.
4. 초대는 24시간 후 만료되며 1회만 사용할 수 있다.
5. 새 초대를 발급하면 기존 미사용 초대는 폐기한다.
6. 초대 메시지에는 초대자의 표시 이름만 포함하고 민감정보는 넣지 않는다.

### 3.3 초대 수락 플로우

```mermaid
sequenceDiagram
    participant A as 초대자 앱
    participant S as 서버
    participant B as 상대 앱
    A->>S: 초대 생성
    S-->>A: 딥링크·6자리 코드
    A-->>B: 링크 공유
    B->>S: 링크 검증
    S-->>B: 초대자 정보·만료 시각
    B->>S: 로그인 후 명시적 수락
    S->>S: 양쪽 활성 관계 여부 재검증
    S-->>A: 연결 완료 Push
    S-->>B: Couple 생성 완료
```

링크를 누른 상대에게는 반드시 다음을 보여준다.

- 초대자 표시 이름과 프로필 이미지
- “이 사용자와 커플 공간을 만들까요?”
- 연결 시 공유되는 데이터 범위
- 기존 Archive는 새 상대에게 공개되지 않는다는 안내
- `연결하기` / `아니요`

### 3.4 앱 미설치·로그아웃 처리

- 앱 설치됨: Universal Link/App Link로 초대 확인 화면을 연다.
- 앱 미설치: 소개용 웹 랜딩을 거쳐 스토어로 보낸다.
- 설치 후: deferred deep link가 가능하면 토큰 복원, 아니면 코드 입력을 안내한다.
- 로그아웃: 토큰을 기기 보안 저장소에 임시 보관하고 로그인 후 수락 화면으로 복귀한다.
- 다른 계정으로 받은 초대라면 수락 직전 현재 계정을 명시한다.

### 3.5 동시성과 악용 방지

- 수락 트랜잭션에서 양쪽 사용자의 활성 membership 존재 여부를 잠금 후 재검사한다.
- 자기 자신 초대, 만료·취소·사용된 초대, 차단 관계는 거절한다.
- 코드 입력 실패 횟수와 초대 생성 횟수에 rate limit을 둔다.
- 초대 링크 미리보기 봇이 접근해도 수락 처리되지 않는다.
- 연결 완료 이벤트는 idempotency key로 한 번만 처리한다.
- 사용자가 차단한 상대는 새 초대와 Push를 받을 수 없다.

---

## 4. 핵심 기능 구조

### 4.1 Couple Home

홈은 기능 메뉴가 아니라 “지금 둘이 할 다음 행동”을 보여준다.

- 상단: 커플 프로필, 함께한 일수, 다음 기념일
- Hero: 진행 중인 데이트 설문/추천 투표 또는 오늘의 질문
- 오늘의 한 장: 하루 대표 사진 업로드
- 최근 Memory 3개
- 다음 데이트 시작 CTA
- 상대 활동은 최소한으로 표시하고 감시형 타임라인은 만들지 않는다.

### 4.2 Couple Question

질문은 두 종류다.

| 유형 | 예시 | 사용 목적 | 공개 정책 |
|---|---|---|---|
| Relationship | “함께 살면 기대되는 것은?” | 대화와 Story | 답변자가 공개 동의한 경우에만 서로 공개 |
| Preference | “웨이팅 30분 괜찮아?” | 추천 학습 | 원답 비공개, 추론 결과만 내부 사용 |

Preference 답변은 `dimension`, `value`, `confidence`, `source=QUESTION` 형태로 개인 취향 벡터에 반영한다.

### 4.3 OUR DATE: 데이트 결정 세션

한 사용자가 날짜·시간·출발지역 정도를 입력해 세션을 만든다. 상대에게 Push가 가며 두 사람은 상대 답을 보지 않고 설문한다.

필수 입력:

- 날짜/시간대
- 가능한 총 시간
- 예산대
- 이동수단과 최대 이동시간
- 오늘의 에너지 수준
- 원하는 분위기
- 관심 카테고리 최대 3개
- 익숙한 것과 새로운 것 중 오늘의 선호
- 피하고 싶은 요소

상대가 아직 답하지 않았을 때는 “응답 대기 중”만 표시하며 문항별 답이나 진행률은 공개하지 않는다.

### 4.4 추천 생성 입력

추천 엔진은 다음 다섯 축을 사용한다.

| 축 | 데이터 | 초기 가중치 예시 |
|---|---|---:|
| 오늘의 조건 | 당일 비공개 설문, 시간, 예산, 이동 | 35% |
| 두 사람 교집합 | 충돌 없는 공통 선호 | 25% |
| 장기 취향 | 질문과 누적 행동 | 15% |
| Date History | 방문·활동·빈도·최근성 | 15% |
| 추천 피드백 | 개인별 추천 적합도 | 10% |

초기에는 규칙 기반 점수화로 구현하고, 데이터가 쌓인 뒤 ML/LLM을 후보 설명과 랭킹 보조에 사용한다. LLM이 운영시간·가격·거리 같은 사실을 만들어내게 해서는 안 된다.

### 4.5 Date History 활용

추천 전에 다음을 계산한다.

- 최근 30/90/180일 카테고리별 횟수
- 같은 장소와 지역 재방문 빈도
- 마지막 수행일로부터 경과일
- 추천 타입별 개인 비공개 적합도
- 자주 성공한 활동 조합
- 아직 해보지 않은 후보
- 최근 연속 3회 이상 반복된 지역·카테고리

추천은 항상 두 개만 제공한다.

1. **안정픽**: 과거 높은 적합도를 보였고 오늘 조건에도 맞는 방식
2. **새로운픽**: 장기 취향과 오늘 조건에는 맞지만 최근 하지 않았거나 아직 시도하지 않은 방식

각 안에는 다음이 포함된다.

- 콘셉트와 활동 흐름
- 예상 시간·비용·이동 범위
- 추천 이유 2~3개
- 피한 조건
- 실제 장소 데이터가 연결됐을 때 장소별 영업 상태와 이동시간

설명은 “상대가 멀리 가기 싫다고 했어요”가 아니라 “오늘은 가까운 이동 범위가 두 분에게 적합해요”처럼 공동 결과로 표현한다.

### 4.6 투표와 확정

- 각자 `안정픽`, `새로운픽`, `둘 다 괜찮음`, `다시 추천` 중 하나를 비공개 선택한다.
- 같은 안을 고르면 즉시 `MATCHED`가 된다.
- 한 명이 `둘 다 괜찮음`이면 상대가 고른 안으로 확정한다.
- 선택이 갈리면 누가 무엇을 골랐는지 밝히지 않고 공통 조건을 유지한 절충안 1개를 제시한다.
- `다시 추천`은 비공개 사유 태그를 받고 기본 1회 허용한다. 추가 횟수는 20장의 요금제/보상 정책을 따르며, 재생성 시 양쪽 투표를 초기화하고 후보 버전을 갱신한다.

### 4.7 추천 피드백

데이트 예정 종료 시각 이후 각자에게 따로 요청한다.

> 이번에 앱이 추천한 데이트 스타일이 내 취향에 잘 맞았나요?  
> 답변은 상대방에게 공개되지 않으며 다음 추천 개선에만 사용돼요.

척도:

- `PERFECT` 딱 내 취향
- `GOOD` 꽤 잘 맞았어
- `NEUTRAL` 보통이야
- `NOT_FOR_ME` 내 취향은 아니야

선택 태그:

- 비슷한 활동 더 추천
- 새로운 활동 더 추천
- 이동거리 줄이기
- 비용 낮추기
- 조용한 장소 늘리기
- 활동적인 코스 늘리기

금지 사항:

- 상대 답변 공개
- 평균 점수 공개
- “둘의 평가가 달라요” 같은 간접 노출
- 미응답 여부를 상대에게 공개
- 알림으로 반복 압박

### 4.8 Memory

확정된 데이트는 종료 후 Memory 초안으로 전환할 수 있다.

- 제목, 날짜, 공개 범위
- 사진·영상
- 장소 목록과 방문 순서
- 카테고리/태그
- 공동 캡션
- 작성자별 개인 메모
- 오늘의 한 장 지정
- 연결된 `date_plan_id`

한 번 입력한 Memory는 Map, Story, Date History, 연간 회고, 향후 Film 원본으로 재사용한다.

### 4.9 OUR MAP

- 방문 장소를 지도 핀과 클러스터로 표시
- 기간, 지역, 태그 필터
- 같은 장소 재방문 횟수 표시
- 핀 선택 시 Memory 카드 표시
- 위치는 사용자가 저장한 장소 기준이며 지속적인 실시간 위치 추적은 하지 않는다.

### 4.10 OUR STORY와 오늘의 한 장

- Memory를 날짜순 타임라인으로 구성
- 첫 데이트, 여행, 기념일 등 milestone 지정
- “오늘의 한 장”은 하루 한 장만 공동 대표 사진으로 지정
- 1년치 한 장을 모아 “우리의 2026년” 회고 생성
- MVP에서는 사진 기반 자동 회고 재생을 제공한다(OUR FILM 1단계).
- 1.1에서 간단 편집과 기기 내 MP4 저장, 1.5에서 Wedding 템플릿·말로 편집·선택적 서버 렌더링을 추가한다. 상세 정책은 28~33장을 따른다.

---

## 5. 연결 종료와 Archive

### 5.1 종료 UX

연결 종료는 상대 동의가 필요하지 않다. 안전과 자기결정권을 위해 한 명이 종료하면 즉시 공동 쓰기를 막는다. 다만 실수 방지를 위해 비밀번호/생체 인증과 최종 확인을 거친다.

1. 종료 안내 및 데이터 처리 원칙 표시
2. 내보내기 선택 제공
3. 최종 본인 인증
4. `couple.status=ENDED`, membership 종료 시각 기록
5. 상대에게 중립적인 연결 종료 알림
6. 각 사용자용 Archive snapshot 생성

### 5.2 데이터 귀속

| 데이터 | 종료 후 처리 |
|---|---|
| 공동 Memory와 공동 미디어 | 양쪽 Archive에서 열람 가능 |
| 내가 작성한 개인 메모 | 나에게만 유지 |
| 상대의 개인 답변·피드백·DNA | 내 Archive에 포함하지 않음 |
| 공동 Story/Map | 양쪽에 읽기 전용 snapshot 제공 |
| 질문 중 서로 공개한 답 | 공개 당시 범위대로 snapshot 유지 |
| Push token/공유 세션 | 즉시 관계 접근 해제 |

물리적 대용량 미디어를 즉시 두 번 복제하기보다는 불변 asset과 각 사용자별 접근권한 snapshot을 만들 수 있다. 사용자가 영구 삭제하면 본인 Archive 접근권한과 본인 전용 데이터를 삭제하되, 상대가 정당하게 보유한 공동 사본까지 지우지는 않는다.

### 5.3 안전 기능

- 차단 시 상대의 초대와 재연결 시도를 차단
- 신고 기능과 증거 보존 기간 분리
- 종료 사실을 감정적인 문구로 표현하지 않음
- 상대방에게 종료 사유를 요구하거나 공개하지 않음
- Archive는 새 커플 공간과 완전히 분리

---

## 6. 앱 정보구조와 화면 목록

하단 탭은 연결 후 `Home / Date / Memory / Story / My` 5개로 구성한다. Map은 Memory와 Story 양쪽에서 진입한다.

| No. | 화면 | 핵심 역할 |
|---:|---|---|
| 1 | Splash / Session Restore | 토큰 복구, 강제 업데이트, 딥링크 분기 |
| 2 | Login / Sign Up | Apple·Google·이메일 로그인 |
| 3 | Profile Setup | 표시 이름, 사진, 알림 동의 |
| 4 | Connection Gate | 초대하기 또는 코드 입력 |
| 5 | Invite Share | 링크·코드 생성, 만료, 취소 |
| 6 | Invite Accept | 상대 확인, 공유 범위, 수락/거절 |
| 7 | Couple Setup | 시작일, 커플명, 대표사진, 기념일 |
| 8 | Couple Home | 오늘의 행동, D-Day, 최근 기록 |
| 9 | Question | 관계 질문·취향 질문 응답 |
| 10 | Date Session Create | 날짜와 기본 조건 생성 |
| 11 | Private Date Survey | 각자 비공개 설문 |
| 12 | Waiting | 상대 응답 대기, 수정·취소 |
| 13 | Recommendation Result | 안정픽/새로운픽과 추천 이유 |
| 14 | Private Vote / Match | 비공개 선택과 확정 결과 |
| 15 | Date Plan Detail | 코스, 시간, 비용, 지도, 일정 |
| 16 | Recommendation Feedback | 추천 방식 비공개 평가 |
| 17 | Memory List / Calendar | 기록 탐색과 생성 |
| 18 | Memory Editor / Detail | 미디어·장소·캡션·개인 메모 |
| 19 | Our Map | 장소 기반 추억 탐색 |
| 20 | Our Story | 연대기와 오늘의 한 장 회고 |
| 21 | Our Date DNA | 긍정적 공동 취향 요약 |
| 22 | Notifications | 초대, 설문, 확정, 기념일 |
| 23 | My / Settings | 계정, 권한, 내보내기, 연결 관리 |
| 24 | Disconnect / Archive | 종료, 과거 관계, 삭제 |
| 25 | Premium / Paywall | 요금·공동 혜택·결제·구매 복원 |
| 26 | Storage Manager | 사용량·업로드 한도·큰 파일·삭제·내보내기 |
| 27 | Subscription Management | 갱신 상태·만료·스토어 구독 관리 |
| 28 | Upload Queue | 전송·처리·실패·용량 예약 상태 |
| 29 | Ad Privacy / Reward | 광고 설정·선택형 보상 확인·처리 상태 |
| 30 | Date Explore | 공통 데이트 아이디어 탐색·네이티브 광고 허용 영역 |
| 31 | Our Film Home | 기간별 자동 회고·프로젝트 목록·만들기 |
| 32 | Film Setup | 기간·Memory·템플릿·길이·비율 선택 |
| 33 | Film Player / Editor | 재생·장면 순서·크롭·자막·음악·되돌리기 |
| 34 | Film Export | 출력 설정·진행·재시도·기기 저장·공유 |
| 35 | Wedding / Edit Assistant | 웨딩 정보 확인·자연어 수정 초안 승인 |
| 36 | Appearance / Theme Preview | 3개 테마 미리보기·적용·개인 설정 저장 |

`My Date DNA`의 원점수와 개인 피드백은 UI로 노출하지 않는다. `Our Date DNA`에는 두 사람이 함께 좋아할 가능성이 높은 항목과 새롭게 시도할 항목만 긍정적으로 보여준다.

---

## 7. 주요 사용자 시나리오

### 7.1 최초 사용

`가입 → 프로필 → 상대 초대/수락 → 커플 시작일 설정 → 초기 취향 질문 5개 → Home`

초기 질문은 추천 콜드스타트를 위한 최소 데이터이며 건너뛸 수 있다. 건너뛴 경우 첫 추천은 당일 설문 비중을 높인다.

### 7.2 데이트 결정

`세션 생성 → Push → 각자 비공개 설문 → 서버 추천 2개 → 각자 비공개 선택 → Match/절충 → Plan 확정 → 일정 알림`

### 7.3 데이트 이후

`개별 비공개 추천 피드백 → Memory 초안 → 사진·장소 선택 → 공동 Memory 게시 → Map/Story/History 업데이트`

### 7.4 관계 종료

`설정 → 연결 관리 → 데이터 안내 → 내보내기 선택 → 본인 인증 → 연결 종료 → 개인 Archive`

---

## 8. 알림 정책

| 이벤트 | 수신자 | 기본 문구 원칙 |
|---|---|---|
| 커플 초대 | 상대 | 초대자 이름과 유효시간만 표시 |
| 설문 요청 | 상대 | 답변을 재촉하지 않는 1회 알림 |
| 두 사람 설문 완료 | 둘 다 | 추천 결과 준비 완료 |
| 추천 선택 대기 | 미선택자 | 상대 선택 내용은 숨김 |
| Date Match | 둘 다 | 확정된 공동 결과만 표시 |
| 피드백 | 각자 | 비공개 및 추천 개선 목적 명시 |
| 오늘의 한 장 | 둘 다 | 빈도 설정 가능, guilt 문구 금지 |
| 연결 종료 | 상대 | 중립적 사실과 Archive 안내 |

- 민감한 답변 내용은 잠금화면 Push 본문에 포함하지 않는다.
- 알림 카테고리별 on/off와 quiet hours를 지원한다.
- 상대의 미응답을 이유로 반복 Push를 보내지 않는다.

---

## 9. 데이터 모델

### 9.1 핵심 엔티티

| 엔티티 | 주요 필드 |
|---|---|
| `users` | id, status, email, auth_provider, created_at |
| `user_profiles` | user_id, display_name, avatar_asset_id, timezone, locale |
| `devices` | user_id, platform, push_token, last_seen_at |
| `couples` | id, status, started_on, ended_at, name, version |
| `couple_memberships` | couple_id, user_id, role, joined_at, left_at |
| `couple_invites` | id, inviter_id, token_hash, short_code_hash, expires_at, status |
| `blocks` | blocker_id, blocked_id, created_at |
| `anniversaries` | couple_id, title, date, recurrence_type |
| `question_templates` | type, prompt, dimension, answer_schema, active |
| `question_instances` | couple_id, template_id, offered_on, status |
| `question_answers` | instance_id, user_id, answer_json, visibility |
| `preference_signals` | user_id, couple_id, dimension, value, weight, source, occurred_at |
| `date_sessions` | couple_id, creator_id, scheduled_for, status, location_context |
| `date_surveys` | session_id, user_id, encrypted_answer_json, submitted_at |
| `date_recommendation_runs` | session_id, algorithm_version, input_snapshot, created_at |
| `date_candidates` | run_id, pick_type, title, score, reason_json, constraints_json |
| `date_votes` | session_id, user_id, candidate_id, vote_type, submitted_at |
| `date_plans` | session_id, selected_candidate_id, status, starts_at, ends_at |
| `date_plan_stops` | plan_id, place_id, sequence, starts_at, duration_min |
| `recommendation_feedback` | plan_id, user_id, fit_score, adjustment_tags, created_at |
| `memories` | couple_id, date_plan_id, title, occurred_on, visibility, status |
| `memory_contributors` | memory_id, user_id, permission |
| `memory_assets` | memory_id, asset_id, sequence, is_daily_photo |
| `memory_places` | memory_id, place_id, sequence |
| `memory_notes` | memory_id, author_id, body, visibility |
| `places` | provider, provider_place_id, name, lat, lng, category |
| `media_assets` | owner_id, storage_key, mime_type, size, checksum, status |
| `archive_snapshots` | source_couple_id, owner_user_id, generated_at, status |
| `audit_events` | actor_id, couple_id, action, target_type, target_id, occurred_at |

### 9.2 중요한 제약조건

- 사용자별 `left_at IS NULL`인 membership은 최대 1개
- 커플별 활성 membership은 정확히 2개
- `(session_id, user_id)` survey/vote/feedback unique
- 사용자는 자신의 활성 couple 데이터에만 쓰기 가능
- `question_answers`, `date_surveys`, `date_votes`, `recommendation_feedback`는 사용자 간 조회 API를 제공하지 않음
- 미디어는 DB 바이너리가 아니라 object storage에 저장하고 signed URL로 접근
- 추천 실행마다 알고리즘 버전과 입력 snapshot을 남겨 재현 가능하게 함

---

## 10. API 설계

모바일 API prefix는 `/api/v1`로 통일한다. 개인 관점은 `/me`, 현재 활성 관계는 `/couples/current`를 사용한다.

### 10.1 인증과 프로필

- `POST /auth/social`
- `POST /auth/refresh`
- `POST /auth/logout`
- `GET /me`
- `PATCH /me/profile`
- `POST /me/devices`
- `DELETE /me/devices/{deviceId}`

### 10.2 초대와 연결

- `POST /couple-invites`
- `GET /couple-invites/{token}/preview`
- `POST /couple-invites/{token}/accept`
- `POST /couple-invites/code/preview`
- `POST /couple-invites/code/accept`
- `DELETE /couple-invites/{inviteId}`
- `GET /couples/current`
- `PATCH /couples/current`
- `POST /couples/current/disconnect`

### 10.3 질문·추천

- `GET /couples/current/questions/today`
- `PUT /couples/current/questions/{instanceId}/my-answer`
- `POST /couples/current/date-sessions`
- `GET /couples/current/date-sessions/{sessionId}`
- `PUT /couples/current/date-sessions/{sessionId}/my-survey`
- `POST /couples/current/date-sessions/{sessionId}/submit`
- `GET /couples/current/date-sessions/{sessionId}/recommendations`
- `PUT /couples/current/date-sessions/{sessionId}/my-vote`
- `POST /couples/current/date-sessions/{sessionId}/reroll`
- `GET /couples/current/date-plans/{planId}`
- `PUT /couples/current/date-plans/{planId}/my-feedback`
- `GET /couples/current/date-dna`

응답 DTO에는 `partnerAnswer`, `partnerVote`, `partnerFeedback`, 개인 점수 필드를 만들지 않는다. 숨김 처리를 프런트에 맡기지 않고 서버 계약 단계에서 제거한다.

### 10.4 Memory·Story·Archive

- `GET/POST /couples/current/memories`
- `GET/PATCH/DELETE /couples/current/memories/{memoryId}`
- `POST /couples/current/memories/{memoryId}/assets`
- `POST /couples/current/memories/from-date-plan/{planId}`
- `GET /couples/current/map`
- `GET /couples/current/story`
- `GET /me/archives`
- `GET /me/archives/{archiveId}`
- `POST /me/archives/{archiveId}/export`
- `DELETE /me/archives/{archiveId}`

모든 생성·수정 요청은 모바일 재시도에 대비해 `Idempotency-Key`를 지원한다.

---

## 11. 추천 엔진 v1

### 11.1 후보 생성과 필터

1. 예산, 시간, 이동수단, 최대 거리, 영업시간 등 hard constraint로 제거
2. 당일 설문 교집합 계산
3. 개인 취향 점수를 공개하지 않은 채 서버 내부에서 결합
4. 최근 반복과 이미 방문한 후보에 novelty penalty 적용
5. 개인별 부정 피드백이 강한 요소에 penalty 적용
6. 안정픽과 새로운픽을 서로 다른 목적함수로 랭킹

예시 점수:

```text
safe_score = context_fit*0.40 + mutual_fit*0.30 + history_success*0.20 + feedback_fit*0.10
novel_score = context_fit*0.35 + mutual_fit*0.25 + novelty*0.25 + exploration_fit*0.15
```

갈등 조건은 평균으로 뭉개지 않는다. 예를 들어 한 명의 최대 이동시간이 30분, 다른 한 명이 2시간이면 30분을 hard constraint로 사용한다. 안전·접근성·알레르기·절대 비선호는 항상 veto 조건이다.

### 11.2 학습 우선순위

추천 데이터 신뢰도는 대체로 다음 순서로 둔다.

`최근 명시적 당일 조건 > 안전/절대 비선호 > 실제 추천 피드백 > 반복 행동 > 일반 질문 답변`

오래된 취향은 시간 감쇠를 적용하며, 부정 응답 하나로 영구 배제하지 않는다. 사용자가 설정에서 추천 학습 데이터를 초기화할 수 있게 한다.

### 11.3 설명 가능성

추천 이유는 실제 점수 기여도가 높은 근거만 사용한다.

- “오늘 선택한 예산과 이동 범위에 맞아요.”
- “두 분이 함께 좋아할 가능성이 높은 활동이에요.”
- “최근에는 이 스타일의 데이트를 하지 않았어요.”
- “자주 방문한 지역을 피해서 새로움을 높였어요.”

개인 입력의 출처나 누가 선택했는지는 설명하지 않는다.

---

## 12. 모바일 기술 설계

### 12.1 권장 스택

| 영역 | 선택 |
|---|---|
| App | React Native + TypeScript |
| 개발 방식 | Expo Development Build 권장, 필요 시 native module 확장 |
| Navigation | React Navigation |
| Server State | TanStack Query |
| Local UI State | Zustand |
| Forms | React Hook Form + Zod |
| Secure Storage | Keychain/Keystore 기반 SecureStore |
| Push | APNs/FCM, 앱에서는 notification adapter로 추상화 |
| Deep Link | Universal Links + Android App Links |
| Maps | provider adapter; 국내 서비스 대상이면 네이버/카카오 지도 검토 |
| Media | Image Picker + background upload + presigned URL |
| Backend | Java 21, Spring Boot, Spring Security, JPA |
| Data | PostgreSQL, Redis, Object Storage |

Expo Go는 딥링크, Push, Apple 로그인, 지도, 네이티브 모듈 검증에 한계가 있으므로 실제 개발은 Development Build를 기준으로 한다.

### 12.2 앱 폴더 구조

```text
mobile/
├─ app/                    # route/screen entry
├─ src/
│  ├─ features/
│  │  ├─ auth/
│  │  ├─ connection/
│  │  ├─ couple-home/
│  │  ├─ questions/
│  │  ├─ date-session/
│  │  ├─ recommendations/
│  │  ├─ memories/
│  │  ├─ map/
│  │  ├─ story/
│  │  └─ archive/
│  ├─ entities/
│  ├─ shared/
│  │  ├─ api/
│  │  ├─ components/
│  │  ├─ hooks/
│  │  ├─ storage/
│  │  ├─ notifications/
│  │  └─ theme/
│  └─ test/
├─ ios/
├─ android/
└─ e2e/
```

기능별로 screen, api, hook, schema, component, test를 가까이 둔다. 서버 DTO 타입은 OpenAPI에서 생성하되 앱 도메인 모델과 직접 동일시하지 않는다.

### 12.3 백엔드 모듈

```text
com.example.couple
├─ auth
├─ user
├─ connection
├─ couple
├─ question
├─ date
│  ├─ session
│  ├─ recommendation
│  └─ feedback
├─ memory
├─ place
├─ story
├─ archive
├─ media
├─ notification
└─ common
```

초기에는 모듈형 모놀리스로 시작한다. Push, 미디어 처리, Archive export는 outbox pattern과 worker로 비동기화한다. 추천 생성 자체는 규칙 기반이면 동기로 시작하고, 외부 장소 검색이나 AI 생성이 들어갈 때 job 방식으로 전환한다.

### 12.4 실시간 동기화

- MVP 기본: Push 수신 후 TanStack Query invalidate/refetch
- 앱 foreground: 중요한 화면만 짧은 polling
- WebSocket은 동시 설문·투표 UX가 실제로 필요해지는 1.5에서 검토
- 모든 상태 전이는 서버가 권위(authoritative source)를 가진다.

### 12.5 오프라인과 업로드

- 작성 중 설문과 Memory 초안은 로컬에 임시 저장
- 설문 제출은 온라인에서만 완료하고 서버 제출 성공 후 초안 삭제
- 사진은 압축 썸네일과 원본을 분리 업로드
- upload 상태는 `PENDING/UPLOADING/READY/FAILED`
- 재시도 시 checksum과 idempotency key로 중복 asset 방지

---

## 13. 보안과 개인정보

- Access token은 짧게, refresh token은 회전하며 Secure Storage에 저장
- 모든 couple resource에서 현재 membership을 서버가 검사
- ID만 아는 것으로 다른 커플 데이터에 접근하지 못하게 object-level authorization 적용
- 비공개 설문·투표·피드백은 별도 권한 계층과 감사 로그 적용
- 운영자 화면에서도 민감 원문 접근을 최소화하고 사유 기반 감사 기록
- 미디어 URL은 짧은 만료의 signed URL 사용
- EXIF GPS는 명시적 동의 없이 저장하지 않음
- 장소 기록은 체크인/Memory에 사용자가 선택한 경우에만 저장
- 계정 삭제, 추천 학습 초기화, 데이터 내보내기 제공
- 분석 이벤트에 질문 원문 답변이나 개인 피드백 값을 보내지 않음
- crash log와 analytics에서 token, 초대코드, 위치, 캡션을 마스킹

### 13.1 Privacy invariant

다음 규칙은 테스트로 강제한다.

1. 사용자 A의 survey row를 사용자 B API로 조회할 수 없다.
2. 추천 응답에서 개인별 근거를 역산할 수 없다.
3. 사용자 수가 항상 두 명이므로 평균·분포·응답 여부도 공개하지 않는다.
4. 관계 종료 즉시 상대의 활성 데이터 쓰기 권한이 사라진다.
5. 새 관계는 과거 Archive ID를 알더라도 조회할 수 없다.

---

## 14. 상태 전이와 예외 처리

### 14.1 Date Session 상태

`DRAFT → WAITING_SURVEYS → GENERATING → READY_TO_VOTE → MATCHED → PLANNED → COMPLETED → ARCHIVED`

보조 종료 상태는 `CANCELLED`, 생성 실패는 `RECOMMENDATION_FAILED`다.

- 설문 제출 후에도 상대가 제출 전이면 수정 가능
- 둘 다 제출된 순간 입력 snapshot을 고정
- 추천 생성 실패 시 같은 snapshot으로 안전하게 재시도
- 계획 확정 후 원설문 변경 불가
- 연결 종료 시 진행 세션은 자동 취소하고 Archive에는 확정된 과거 계획만 보존

### 14.2 대표 오류 UX

- 초대 만료: 즉시 새 초대 요청 CTA
- 이미 다른 관계 활성: 기존 관계 종료 없이 수락 불가
- 상대가 초대 취소: 개인정보 없이 만료 안내
- 추천 후보 부족: 조건을 임의 완화하지 않고 완화 가능한 항목을 사용자에게 선택시킴
- 장소 폐업/영업시간 불확실: 배지 표시 및 대체 장소 제공
- Push 미동의: Home inbox로 모든 진행 상태 확인 가능

---

## 15. 분석 지표

### 15.1 North Star

**월간 공동 경험 완성 커플 수**: 한 달 안에 `데이트 확정 → Memory 생성`까지 완료한 활성 커플 수

### 15.2 퍼널

- 가입 → 초대 생성률
- 초대 열람 → 연결 완료율
- 연결 → 7일 내 첫 질문 응답률
- Date Session 생성 → 양쪽 설문 완료율
- 추천 노출 → Match율
- Match → Memory 전환율
- 추천 피드백 응답률
- 30/90일 커플 유지율

개인 답변 내용을 분석 도구로 전송하지 않고, `submitted`, `matched`, `memory_created` 같은 상태 이벤트만 사용한다.

---

## 16. MVP 범위와 개발 순서

### Phase 0 — 기반

- React Native 앱 셸, 디자인 토큰, navigation
- 34~38장 디자인 시스템과 3개 테마, 개인 설정 저장·동기화 구현
- 인증, API client, 오류 처리, 로그/분석 추상화
- Spring Boot 모듈형 모놀리스, DB migration, CI
- OpenAPI 계약과 환경 분리
- 요금제 정책, entitlement, 사용량 원장, 광고 placement ID 설계

### Phase 1 — 연결과 공동 공간

- 회원가입·프로필
- 초대 링크/6자리 코드
- 수락·연결 상태·차단
- Couple Home, D-Day, 기념일
- Push와 딥링크

### Phase 2 — Memory 기반 데이터 자산

- Memory CRUD
- 사진 업로드
- 업로드 사전 예약, 파일 검증, 사용량 확정 및 Storage Manager
- 장소 연결과 OUR MAP
- OUR STORY 타임라인
- 오늘의 한 장
- OUR FILM 1단계: 사진 기반 자동 회고 재생, MP4 생성 없이 장면 계획을 앱에서 재생

### Phase 3 — 핵심 킬러 기능

- 취향 질문
- Date Session과 비공개 설문
- 과거 Memory/Date History 특징 추출
- 규칙 기반 안정픽·새로운픽
- 비공개 투표와 Match
- 추천 방식 비공개 피드백
- Our Date DNA 공동 요약

### Phase 4 — 신뢰와 종료

- Archive snapshot
- 연결 종료·차단
- 데이터 내보내기·계정 삭제
- 권한 침투 테스트와 privacy invariant 자동 테스트

### Phase 5 — 수익화 및 출시 검증 (공개 MVP 필수)

- Free / Couple Premium 권한 판정과 월 구독 구매·복원
- 스토어 서버 검증·갱신·만료·환불 이벤트 및 대사 작업
- 네이티브 광고 1개 placement와 추가 추천 보상형 광고
- 광고 동의·빈도 제한·서버 보상 검증·kill switch
- 과금·용량·광고 통합 테스트와 비용 대시보드
- 원본 영상 업로드는 1.5까지 비활성화. 사진 기반 회고는 별개로 제공하며 MP4 저장은 앱 1.1에서 출시한다.

### MVP 제외

- 채팅과 실시간 위치 공유
- 공유 캘린더 전체 기능
- 연간 구독·무료 체험·추가 용량 상품 (월 구독 안정화 이후)
- 실제 장소 자동 코스 최적화 고도화
- LLM 중심 추천
- 고급 생성형 영상·4K 출력·전문 멀티트랙 편집 (사진 기반 OUR FILM은 단계별 포함)
- Married/Family Mode
- 다자 관계 또는 복수 활성 커플
- 웹 사용자 프런트

---

## 17. 테스트 전략

### 17.1 필수 자동화 테스트

- 초대 수락 race condition과 활성 관계 unique constraint
- 만료·재사용·자기초대·차단 초대
- A가 B의 private survey/vote/feedback을 조회할 수 없는지
- 추천 설명이 개인 입력 출처를 노출하지 않는지
- 연결 종료 직후 모든 쓰기 권한 차단
- Archive별 데이터 귀속과 신규 커플 격리
- 업로드 재시도 중복 방지
- Date Session 상태 전이 및 idempotency

### 17.2 모바일 E2E 핵심 경로

1. 기기 A 초대 → 기기 B 딥링크 수락 → 양쪽 Home 전환
2. 양쪽 설문 → 추천 2안 → 선택 일치 → Plan 생성
3. 피드백 비공개 확인 → Memory 생성 → Map/Story 반영
4. 연결 종료 → 양쪽 Archive 분리 → 재초대 차단 확인

### 17.3 맥북에서 iOS 테스트

필요 환경:

- 최신 안정 버전 Xcode와 Xcode Command Line Tools
- Node LTS, Watchman
- CocoaPods 또는 프로젝트가 채택한 native dependency 방식
- Apple Developer 계정: 시뮬레이터만이면 불필요, 실기기 Push/배포에는 필요

권장 순서:

1. iOS Simulator에서 화면·navigation·API mock 검증
2. Development Build로 딥링크와 네이티브 모듈 검증
3. 같은 Wi-Fi의 실제 iPhone에서 카메라·사진·Push·백그라운드 업로드 검증
4. 두 사용자 흐름은 Simulator 1대 + 실제 iPhone 1대 또는 Simulator 2대로 테스트
5. TestFlight internal testing으로 설치/업데이트/실제 Push 환경 검증

백엔드는 로컬에서 Docker Compose로 PostgreSQL/Redis를 띄우고, 실제 iPhone은 `localhost`가 아닌 맥북의 LAN IP 또는 안전한 개발 터널로 접속한다. 개발·스테이징·운영의 딥링크 도메인과 Push 인증서를 분리한다.

---

## 18. 구현 전에 확정할 의사결정

| 항목 | 권장 기본안 | 이유 |
|---|---|---|
| 로그인 | Apple + Google + 이메일 magic link | 모바일 진입장벽 감소 |
| 초대 만료 | 24시간 | 유출 위험과 편의 균형 |
| 활성 관계 | 사용자당 1개 | 권한·UX 단순화 |
| 커플 시작일 | 연결 시 두 사람이 수정 가능 | 기존 연애 기간 반영 |
| 지도 | provider adapter 우선 | 국내 지도 정책 변경 대비 |
| 추천 v1 | 규칙 기반 | 설명 가능성과 빠른 검증 |
| 답변 공개 | Preference는 항상 비공개 | 솔직한 입력 보호 |
| 연결 종료 | 한 명의 단독 종료 허용 | 안전과 자기결정권 |
| 공동 데이터 | 양쪽 Archive 보존 | 데이터 소유권 존중 |
| 모바일 프레임워크 | React Native Development Build | iOS/Android 공동 개발과 native 검증 |

---

## 19. 완료 기준

MVP는 단순히 화면이 있는 상태가 아니라 다음 시나리오가 실제 두 계정에서 끝까지 작동할 때 완료다.

> 사용자가 앱에 가입하고 상대에게 링크를 보내 연결한다. 두 사람은 서로의 답을 보지 않고 이번 데이트 설문을 완료한다. 앱은 평소 취향과 과거 Memory를 반영해 안정픽과 새로운픽을 설명과 함께 제시한다. 두 사람은 비공개로 선택해 하나의 계획을 확정한다. 이후 각자 추천 방식에 대해 비공개 피드백을 남기고, 실제 경험을 Memory로 저장한다. 해당 기록은 Map과 Story에 나타나며 다음 추천에 반영된다. 관계를 종료하면 공동 쓰기는 즉시 중단되고 두 사람은 각자의 Archive에서 정해진 범위의 기록만 볼 수 있다.

이 흐름이 제품의 첫 번째 완결된 가치다.

---

## 20. Free / Couple Premium 상품 정책

### 20.1 출시 제안값

아래 수치는 사업성이 검증된 가격표가 아니라 초기 실험안이다. GB/MB는 각각 10^9/10^6 bytes로 통일한다. 저장공간은 누적 한도이며 월 업로드량은 서버 UTC 달력월마다 초기화한다. 앱에 다음 초기화 시각을 현지 시각으로 표시한다.

| 구분 | Free | Couple Premium |
|---|---|---|
| 가격 | 무료 | 월 5,900원/커플 제안; 실제 결제 가격은 스토어 조회값 |
| 수혜 범위 | 활성 커플 2명 | 한 명 결제 시 활성 커플 2명 |
| 공동 저장공간 | 1GB | 20GB |
| 월 신규 업로드량 | 500MB/커플 | 5GB/커플 |
| 사진 1개 전송 상한 | 5MB | 25MB |
| 사진 저장 품질 | 긴 변 최대 2,048px, 변환본 최대 5MB | 원본 보관 선택 + 화면용 변환본 |
| 한 번에 선택 | 사진 최대 10개 | 사진 최대 30개 |
| 원본 사진 보관 | 미지원; 기기 원본은 삭제하지 않음 | 지원; 기존 압축본의 원본 복구는 불가 |
| 원본 영상 업로드 MVP | 미지원 | 미지원 |
| 원본 영상 업로드 1.5 제안 | 30초·20MB/개·720p | 3분·200MB/개·1080p |
| 사진 기반 회고 재생 MVP | 기본 템플릿 | 기본 템플릿 |
| MP4 내보내기·편집 | 앱 1.1부터; 31장 정책 | 앱 1.1부터; 31장 정책 |
| 질문·추천 학습·Map·Story | 기본 기능 동일 | 기본 기능 동일 |
| 기본 데이트 추천 | 세션당 2안 + 무료 재생성 1회 | 동일 |
| 추가 재생성 | 선택형 광고 보상으로 세션당 1회 | 광고 없이 세션당 추가 3회 |
| 추천 생성 안전 상한 | 기본/재생성 합산 커플당 10회/일 | 합산 30회/일 |
| 광고 | 지정 화면만 | 광고 요청·노출 없음 |
| 기존 데이터 열람·삭제·기본 내보내기 | 무료 | 무료 |
| 개인정보 보호 | 동일하게 보장 | 동일하게 보장 |

영상 한도는 feature flag가 켜진 후에만 유효하다. 200MB는 인입 파일 상한이며 처리본과 원본을 모두 보관하면 실제 저장 차감은 더 크다. 원본 영상 보관은 1.5에서 별도 결정하며 기본은 처리본만 보관한다.

무료 이용자도 핵심 추천을 광고 없이 완료할 수 있다. 개인정보 보호, 연결 종료, 데이터 삭제/다운로드는 유료화하지 않는다. 앞서 논의했던 ZIP 다운로드 Premium 전용안은 채택하지 않는다. 기본 내보내기는 job queue·짧은 다운로드 유효기간으로 비용을 제어한다.

### 20.2 권한 판정 단위

- `users.is_premium` 하나로 구현하지 않는다.
- 결제 소유자는 개인 `subscriber_user_id`, 공동 혜택 대상은 `beneficiary_couple_id`다.
- 정책 원본: `plan_policy(version, effective_at, limits, features)`.
- 서버가 검증된 구독 상태와 활성 membership으로 `entitlement_snapshot`을 계산한다.
- 주요 키: `ads_disabled`, `storage_limit_bytes`, `monthly_upload_limit_bytes`, `photo_max_bytes`, `photo_original_allowed`, `video_enabled`, `video_max_bytes`, `video_max_seconds`, `reroll_limit`.
- 앱은 가격표와 제한 안내에 같은 snapshot을 사용한다. 업로드/추천 서버는 매 요청 재검증한다.
- 프리미엄 구독 두 개가 있어도 저장공간·추천 횟수는 합산하지 않는다.
- 정책 변경은 버전과 적용일을 남긴다. 이미 결제된 기간의 혜택을 원격 설정으로 임의 축소하지 않는다.

## 21. 구독 생명주기와 커플 공유

### 21.1 구매·복원

기본 결제 경로는 iOS StoreKit / Android Play Billing이다. 앱에서 디지털 혜택을 구매하는 흐름은 스토어 인앱결제를 기본으로 설계한다. 지역별 예외 결제 프로그램은 MVP에서 도입하지 않는다. 출시 직전 대상 국가 정책을 재검토한다. [Apple 심사 가이드](https://developer.apple.com/app-store/review/guidelines/)

1. 로그인·활성 커플 확인 → 서버 purchase intent 생성.
2. 서버는 커플 구매 잠금으로 중복 구매 UI를 제한하고 유효 구독 존재 여부 확인.
3. 스토어가 반환한 현지 가격·갱신 주기·약관·취소 방법을 결제 화면에 표시.
4. 스토어 구매 → 거래 식별자/토큰을 서버로 전달.
5. 서버가 스토어에서 상품, 환경, 상태, 유효기간, 계정 연결을 검증.
6. 유효 구매만 권한 부여; Android acknowledge와 클라이언트 transaction finish는 플랫폼 절차에 맞춰 재시도 가능하게 처리.
7. 양쪽 앱에 entitlement 변경 이벤트 전달 → 캐시 갱신 → 광고 중단.

클라이언트의 결제 성공 콜백만 믿고 Premium을 부여하지 않는다. 구매 토큰은 한 앱 계정에만 귀속시키고 다른 계정의 복원 요청으로 이전하지 않는다. 계정 충돌은 지원 절차로 안내한다. [Play Billing 보안 지침](https://developer.android.com/google/play/billing/security)

Apple 서버 알림과 Google RTDN은 검증 후 처리하고, 중복 event ID와 순서 역전에 대비한다. 알림은 상태 조회 트리거이며 최신 스토어 상태를 다시 조회한다. 매일 대사 작업으로 유실 이벤트를 복구한다.

| 상태 | 혜택 |
|---|---|
| `PENDING` | 검증 전 Free 유지; 재구매 유도 대신 처리 중 표시 |
| `ACTIVE` | Premium |
| 자동갱신 취소 | 이미 결제된 만료일까지 Premium |
| `GRACE` | 스토어가 확인한 유예기간 동안 Premium |
| `ON_HOLD` / 유효기간 종료 | Free; 초과 저장 처리 적용 |
| `EXPIRED` | Free |
| `REVOKED` / 환불로 권한 철회 확인 | 해당 구독 권한 제거; 다른 유효 구독이 있으면 유지 |

서버 연결 실패 시 기존 검증된 광고 제거 권한은 최대 24시간 캐시하되 신규 유료 기능 실행은 서버 확인이 필요하다. 상태를 알 수 없으면 광고를 띄우지 않고 재조회한다.

### 21.2 중복 결제와 연결 종료

- 다른 플랫폼까지 동시에 구매가 완료되는 예외는 기록하고 사용자에게 중복 구독 관리/환불 요청 방법을 안내한다. 앱이 자동 환불을 약속하지 않는다.
- 커플 연결 해제는 스토어 자동갱신 취소가 아니다. 종료 전후 결제자에게 구독 관리 링크와 이 사실을 명확히 표시한다.
- 관계 종료 시 공동 혜택 연결을 해제한다. 결제자의 남은 유효기간은 개인 계정에 남고 광고 제거를 유지한다.
- 새 활성 관계가 생기면 결제자가 명시적으로 혜택을 연결할 수 있다. 한 구독이 동시에 두 커플을 지원할 수 없다.
- 전 상대는 Free로 돌아가지만 자신의 Archive 접근권은 유지한다. 결제 정보와 구독 관리 권한은 결제자만 조회한다.
- 계정 삭제도 스토어 해지를 보장하지 않으므로 해지 안내를 제공하되 계정 삭제 자체를 막지 않는다.

## 22. 저장공간·업로드량 원장

### 22.1 세 종류의 제한

1. 누적 저장공간: 현재 보관하는 파일의 용량.
2. 월 신규 업로드량: 해당 월 성공 처리된 신규 미디어의 용량. 삭제해도 복원하지 않는다.
3. 파일별/요청별 제한: 한 파일 bytes, 영상 길이·해상도, 배치 개수, 동시 작업 수.

누적량에는 보관 원본과 변환본·썸네일의 실제 bytes를 포함한다. 백업 복제본·임시 처리 파일은 사용자에게 중복 차감하지 않고 운영 비용 원장에만 기록한다. 월 업로드량은 완료 시 영구 보관되는 신규 파일 bytes 합계로 확정하며 재시도는 중복 차감하지 않는다. 처리 실패·취소는 월량에 반영하지 않지만 별도 인입 rate limit에는 포함한다.

### 22.2 예약 → 전송 → 검증 → 확정

- `POST upload-intents`: 서버는 membership, 권한, 월량, 누적량을 검사하고 원자적으로 예상 최대 저장량을 예약한다.
- 판정식: `used + reserved + requested <= limit`. 부부/커플 양쪽 동시 업로드도 같은 quota row를 잠근다.
- presigned upload는 private staging 경로·단일 intent key·짧은 만료·허용 길이로 제한한다. 길이 제한이 불가능한 PUT 구현에서는 검증 완료까지 접근 차단하고 초과 파일을 폐기한다.
- 확장자/MIME 선언만 믿지 않고 실제 bytes, magic bytes, 이미지 pixel 수, 영상 길이와 codec을 검사한다. 이미지 폭탄·과도한 처리 시간도 제한한다.
- worker는 파일을 디코딩/변환한 뒤 실제 영구 bytes를 계산한다. 예약보다 크면 추가 확보를 시도하고 불가능하면 게시하지 않는다.
- `READY` 확정 시 예약 해제와 사용량 증가를 동일 트랜잭션/멱등 원장으로 처리한다.
- intent TTL은 1시간, 오래된 staging은 24시간 내 청소. 유효한 처리 lease가 있으면 예약을 연장한다. 늦게 도착한 파일이 만료된 intent를 살리지 못하게 한다.
- 구독 만료·관계 종료가 전송 중 발생하면 finalize에서 재검증한다. 한도 초과면 실패 처리하고 기기 초안은 보존한다.
- 무료 사진은 기기에서 리사이징해 전송하되 서버도 검증한다. Premium 원본 업로드는 사용자 선택으로 동작한다.

### 22.3 용량 초과와 다운그레이드

- 80%: 저장공간 화면 안내. 95%: 업로드 전 안내. 100%: 신규 미디어 업로드 차단.
- 기존 열람, 다운로드, 삭제, 텍스트 기록과 기본 추천은 계속 제공한다.
- Premium 종료로 20GB에서 1GB로 내려가도 기존 파일을 자동 삭제·강제 압축하지 않는다.
- 초과분은 `OVER_QUOTA` 상태로 보존; 1GB 아래로 정리하거나 재구독하면 업로드 재개.
- 새 결제 없이 기존 데이터에 접근하지 못하게 하는 paywall은 금지한다.
- 휴지통은 7일 보관하며 보관 중인 bytes는 계속 차감한다. 즉시 영구 삭제를 선택하면 해당 접근권을 해제한 후 그 범위의 논리 용량을 회복한다.
- 삭제·재업로드로 월량을 무한 확보할 수 없다. 서버는 실제 저장 목록과 원장을 주기적으로 대사한다.

### 22.4 Archive 누적 비용과 재연결 악용 방지

Archive를 물리적으로 두 벌 만들지 않는다. 불변 미디어 객체 + 사용자별 접근 grant를 사용하며, 모든 grant가 해제되고 보존 사유가 없어야 객체를 삭제한다.

새 관계를 만들 때마다 무료 저장공간을 무한 얻는 것을 막기 위해 개인 단위 보관 부담 원장을 병행한다.

- 각 사용자의 부담량 = 본인이 접근 가능한 과거 Archive 고유 asset bytes + 현재 커플 고유 asset bytes의 1/2.
- 기본 개인 부담 한도는 1GB; 현재 커플이 Premium이면 각 회원 20GB로 확장한다. 이는 공동 한도와 별도로 검사하는 안전 한도이며 추가 저장 제공량이 아니다.
- 새 파일 업로드는 공동 1GB/20GB 한도와 양쪽 개인 부담 한도를 모두 만족해야 한다.
- 연결 종료는 부담 한도보다 우선하며 절대 막지 않는다. 각자 Archive 전체를 볼 권리를 부여하면서 초과 상태만 표시한다.
- 새 상대에게 과거 Archive 개수·용량·제목을 공개하지 않는다. 공동 업로드 불가 시 “저장공간 확인이 필요해요”만 표시하고, 해당 사용자 자신의 설정에서만 상세 이유를 안내한다.
- 월량 원장도 업로더별로 유지하고 재연결로 초기화하지 않는다. 현재 커플 합산 한도와 개인 월 한도를 함께 적용한다(개인 월 한도는 해당 요금제 월 한도와 동일).
- 오래된 초과 Archive의 보관 비용은 운영자 부담으로 지표에 반영한다. 장기 휴면 정리 정책은 별도 고지·검토 없이 소급 적용하지 않는다.

## 23. 광고 정책과 보상 처리

### 23.1 Placement 허용 목록

| placement | Free | Premium | 출시 여부 |
|---|---|---|---|
| `DATE_EXPLORE_NATIVE` | 아이디어 목록 10개 이후 1개, 광고 표시 명확히 | 미요청 | MVP; 탐색 보조 화면 추가 |
| `DATE_EXTRA_REROLL_REWARDED` | 추가 추천 버튼을 직접 누를 때만 | 동일 추가 기능을 무광고 제공 | MVP |
| `MEMORY_LIST_NATIVE` | 기본 OFF | 미요청 | 추후 UX 검증 후 별도 결정 |
| Home·설문·질문·첫 추천·투표·피드백 | 금지 | 금지 | 공통 |
| Memory 작성·상세·Story 감상·Archive·종료·삭제·결제 | 금지 | 금지 | 공통 |

전면 광고·앱 실행 광고·상시 배너는 MVP에서 사용하지 않는다. 아이디어 탐색은 비공개 데이터가 아닌 공통 편집 콘텐츠이며 기존 추천 결과 화면과 분리한다.

초기 상한은 사용자당 네이티브 노출 하루 3회, 노출 간격 5분, 보상형 하루 2회다. 보상 재생성은 추가로 커플 세션당 1회 제한한다. 일일 초기화는 UTC 기준으로 표기한다. 서버 설정 실패 시 광고 OFF이며 로컬 빈도 제한도 병행한다.

### 23.2 광고 요청 조건

`placement_allowed AND not ads_disabled AND consent_allows_request AND cap_remaining AND feature_enabled`

각 조건은 광고 로드와 표시 직전에 재평가한다. Premium 전환 시 사전 로드된 광고를 폐기한다. 보상형을 시청 중 결제가 반영되면 진행 중 화면은 SDK 지원 범위에서 종료/완료하고 이후 요청은 금지한다. 이미 얻은 보상은 보존한다.

AdMob SDK에는 설문 답변, 추천 피드백, 개인 DNA, Memory 캡션·사진, 정밀 위치, couple ID를 타기팅 값으로 전달하지 않는다. UMP 등 동의 관리와 iOS에서 추적에 해당하는 처리를 할 때의 ATT 절차를 분리한다. ATT 거절은 모든 광고 금지가 아니라 추적 금지이며, 허용되는 제한적 광고만 요청한다. 동의 설정·스토어 개인정보 신고·SDK 수집 항목은 출시 전 검증한다.

### 23.3 보상 검증

1. 추가 추천 선택 → 서버가 사용자·커플·session·candidate_version에 귀속된 일회성 reward intent 발급.
2. 앱은 받을 보상과 시청 조건을 먼저 표시한다. 권한 조회 오류·미성년 관련 제약·광고 미충전이면 강제 광고 없이 종료한다.
3. AdMob SSV 콜백의 서명과 transaction ID를 서버 검증한다. 클라이언트 완료 콜백만으로 지급하지 않는다. [AdMob SSV 문서](https://developers.google.com/admob/ios/ssv)
4. 거래 ID unique 및 intent 잠금으로 커플 두 명의 동시 시청도 세션 보상 1개만 지급.
5. 검증 지연 시 “보상 확인 중”으로 표시하고 재시청을 요구하지 않는다. intent 유효기간 내의 정상 이벤트는 늦게 도착해도 멱등 처리한다.
6. 보상은 해당 세션의 재생성 크레딧 1개, 24시간 유효. 사용 시 차감하고 생성 실패면 반환한다.
7. 세션 취소·관계 종료 시 해당 보상은 종료되며 이 조건을 시청 전에 안내한다. 다른 관계로 이전하지 않는다.
8. 광고 클릭 자체에는 보상을 주지 않는다. 개발·QA는 테스트 광고만 사용한다.

보상이 있는 재생성도 양쪽 투표를 초기화하며 누가 어떤 광고를 봤는지 상대에게 통지하지 않는다. 광고가 없거나 실패해도 최초 2안과 기본 무료 재생성은 그대로 쓸 수 있다.

## 24. 추가 DB 및 API 계약

### 24.1 테이블

| 테이블 | 필수 필드·제약 |
|---|---|
| `plan_policies` | code, version, effective_at, limits_json, features_json; 불변 버전 |
| `store_products` | platform, product_id, plan_code, billing_period; 플랫폼 상품 unique |
| `subscriptions` | subscriber_user_id, platform, original_transaction_id/token_hash, status, valid_until, auto_renew, verified_at |
| `subscription_beneficiaries` | subscription_id, couple_id, starts_at, ends_at; 구독당 활성 연결 1개 |
| `purchase_intents` | user_id, couple_id, product_id, expires_at, status |
| `billing_events` | provider, event_id, received_at, processed_at; event_id unique |
| `entitlement_snapshots` | scope, scope_id, policy_version, features, limits, expires_at, revision |
| `storage_quotas` | scope, scope_id, used_bytes, reserved_bytes, version |
| `usage_ledger` | scope, scope_id, month, operation_id, delta, kind; operation_id unique |
| `upload_intents` | uploader_id, couple_id, expected_bytes, reserved_bytes, expires_at, status |
| `asset_grants` | asset_id, user_id/archive_id/couple_id, revoked_at; 참조 기반 접근 |
| `reward_intents` | user_id, couple_id, session_id, candidate_version, expires_at, state |
| `reward_transactions` | provider_transaction_id, intent_id, granted_at, consumed_at; unique |
| `ad_policy_versions` | placement, enabled, caps, consent_mode, effective_at |

### 24.2 API (기존 `/api/v1` prefix 사용)

- `GET /couples/current/entitlements`: 공동 혜택·revision·만료만; 결제자 영수증/가격정보 제외.
- `GET /me/subscription`: 본인 구독 상태, 관리 플랫폼, 복원 안내.
- `GET /plans`: 상품 ID와 정책 비교; 실제 표시 가격은 Store SDK에서 조회.
- `POST /billing/purchase-intents`, `POST /billing/verify`, `POST /billing/restore`.
- `POST /billing/beneficiary`: 본인 유효 구독을 현재 관계에 명시적으로 연결.
- `POST /webhooks/apple`, `POST /webhooks/google`: 서버 간 검증 전용, 앱 토큰으로 접근 불가.
- `GET /couples/current/storage`: 공동 사용량·예약량·월량·초기화 시각.
- `GET /me/storage`: 본인 Archive 부담량·초과 원인; 상대 조회 불가.
- `POST /couples/current/upload-intents`, `POST /upload-intents/{id}/complete`, `DELETE /upload-intents/{id}`.
- `GET /ads/policy`, `POST /ads/reward-intents`, `GET /ads/reward-intents/{id}`.
- `GET /webhooks/admob/ssv`: 서명 검증 콜백.

표준 오류: `STORAGE_QUOTA_EXCEEDED`, `MONTHLY_UPLOAD_LIMIT`, `FILE_TOO_LARGE`, `VIDEO_DISABLED`, `ENTITLEMENT_CHANGED`, `PURCHASE_PENDING`, `PURCHASE_ACCOUNT_MISMATCH`, `REWARD_PENDING`, `AD_UNAVAILABLE`.

오류에는 본인에게 공개 가능한 한도·사용량·재시도 가능 여부만 담는다. “상대 Archive 18GB 때문에 실패” 같은 메시지는 금지한다. 구독·업로드·보상 mutation은 모두 멱등 키를 사용한다.

## 25. 앱·서버 모듈 변경

- 앱 features 추가: `billing`, `storage-manager`, `upload-queue`, `ads`, `date-explore`.
- 공통 `EntitlementProvider`는 서버 상태의 캐시이며 최종 권한 결정자가 아니다.
- `FeatureGate`는 기능 사용 가능 여부, `AdSlot`은 허용 placement만 표시한다.
- 서버 모듈 추가: `billing`, `entitlement`, `quota`, `ad-reward`.
- 업로드 gateway → quota 예약 → object storage → media worker → quota 확정 구조로 구현.
- 결제·광고 서비스 장애가 질문·기존 추억 열람·연결 종료를 막지 않도록 의존성을 분리한다.
- 월 구독 판매, 영상 업로드, 광고 노출은 각각 별도 feature flag. 내부 테스트에서는 sandbox 구매만 사용한다.

## 26. 비용과 운영 관리

이전 대화의 “몇 MAU면 흑자” 수치는 검증된 전망이 아니다. 실제 유지율·노출량·eCPM·저장량·구독 실수령을 측정하기 전에는 손익분기 사용자 수를 확정하지 않는다.

월 순기여 = 광고 확정수익 + 구독 순수령 - 서버 - 누적 미디어 저장 - 다운로드/요청 - 백업 - 미디어 처리 - 외부 API - 운영 도구 비용. 개발 인건비·마케팅비·세금은 별도로 집계한다.

관리 지표:

- DAU/MAU, 활성 커플, 유료 커플, 전환율, 갱신율, 환불률.
- 광고 요청/매칭/실제 노출/보상 완료/eCPM/확정수익을 플랫폼·placement별 집계.
- 보관 GB, 월 인입 GB, 다운로드 GB, 썸네일 hit rate, 만료 구독 초과 저장 GB, Archive GB.
- 구매 검증 지연, webhook 적체, quota 원장 오차, 실패 업로드 잔존량.
- 사용자 원답·개인 피드백은 비용/광고 analytics에 전송하지 않음.

운영자는 별도 제한된 관리 수단으로 정책 버전, 광고 OFF, 업로드 임시 정지, 외부 추천 API 상한을 제어한다. 신규 웹 사용자 프런트는 만들지 않는다. 금액 예산 알림은 자동 과금 차단이 아니므로 앱 자체 일일 API·미디어 처리 quota와 별도로 구성한다. 50/80/100% 예산 알림, 일일 비용 급증 알림을 설정하고 광고 정책 변경은 유지율과 함께 평가한다.

가격·20GB 용량은 실측 비용과 부가세/스토어 수수료를 반영한 순수령으로 출시 전 재검토한다. 광고수익 추정치만 믿고 무제한 사진·영상·Archive 저장을 약속하지 않는다.

## 27. 수익화 완료 기준 및 출시 체크

| 테스트 | 통과 조건 |
|---|---|
| A 구매, B 다른 OS 사용 | 검증 후 양쪽 Premium; 결제 정보는 A만 조회 |
| 동시 구매·중복 이벤트 | 용량 중복 지급 없음; 중복 구독 관리 안내 |
| 취소/유예/만료/환불 | 스토어 유효기간과 서버 권한 일치 |
| 다른 앱 계정으로 구매 복원 | 영수증 탈취/재귀속 차단 |
| 1GB 직전 양쪽 동시 업로드 | 예약 합산으로 한도 초과 게시 없음 |
| 큰 파일·MIME 위조·실패 재시도 | 검증 실패, 예약 복구, 중복 차감 없음 |
| 10GB 상태에서 Free 전환 | 삭제 없음; 열람·내보내기 가능, 신규 미디어 차단 |
| 업로드 도중 관계 종료 | finalize 거절, 상대 접근 없음 |
| 재연결 반복 | 개인 보관 부담/월량 초기화 우회 없음 |
| Premium 전환 직전 preload | 이후 광고 표시·요청 없음 |
| 광고 동의 거절·no-fill | 기본 추천과 기록 기능 정상 |
| SSV 위조·중복·늦은 콜백 | 위조 거절, 보상 한 번, 정상 지연 처리 |
| 결제/광고 서버 장애 | 기존 추억·연결 종료·삭제 정상 |

출시 전 확인: 월 구독만 판매, 스토어 현지 가격 표시, 자동갱신/해지/복원 안내, 두 명 혜택의 리뷰 노트 설명, 광고 SDK 개인정보 신고, 테스트 광고 제거 여부, 실제 원본/변환 용량 표시, 백업 복원 훈련, 운영 예산 알림. 영상 기능이 꺼져 있으면 광고·상품 페이지에서도 영상 혜택을 노출하지 않는다.

이 v1.2는 상품/기술 설계이며 실제 결제 계정 생성, 광고 계정 연결, 서버 배포 또는 앱 코드 구현을 수행한 결과는 아니다.

---

## 28. OUR FILM 제품 정의와 단계

OUR FILM은 함께 쌓은 사진·날짜·장소·공동 캡션을 자동 편집하여 앱에서 감상하고 MP4로 저장하는 기능이다. 사진의 인물이나 사건을 새로 생성하는 기능이 아니다. Apple 사진의 추억 감상처럼 손쉽게 시작하되, 사용자가 수정할 수 있는 장면 계획을 생성한다. 특정 서비스 UI나 템플릿을 그대로 복제하지 않는다.

| 앱 출시 단계 | 제공 범위 | 구현 방식 |
|---|---|---|
| MVP / 1.0 | 기간별 자동 추억 재생 | 장면 계획 + 앱 애니메이션 + 허가된 음악; MP4 없음 |
| 1.1 | 간단 편집·사진 기반 MP4 다운로드 | 기기 내 렌더링 우선; 실제 지원 기기 검증 후 출시 |
| 1.5 | Wedding 템플릿·말로 편집·긴 영상 출력 | 규칙 기반 초안 + 구조화된 AI 편집 제안; 필요 시 서버 job |
| 이후 | 업로드된 영상 클립 혼합·확장 템플릿 | 영상 업로드 feature flag와 별도로 검증 |
| 제외 | 4K·AI 인물/장면 생성·전문 멀티트랙 편집 | 별도 사업·기술 검증 필요 |

위 앱 버전은 문서 버전 v1.2와 다르다. 단계별 출시 전에는 미제공 혜택을 Premium 판매 문구에 넣지 않는다. 원본 영상 업로드가 비활성화돼도 사진 기반 MP4 생성은 가능하다.

### 28.1 주요 사용 흐름

`Memory / Story → 우리 영상 만들기 → 기간·추억 선택 → 자동 초안 → 미리보기 → 편집 → 출력 설정 → MP4 저장 / OS 공유 시트`

기본 제안: 이번 달, 지난 1년, 특정 여행, 기념일, 직접 선택. 자동 생성은 사용자가 진입할 때 실행하고 대규모 렌더링을 백그라운드에서 무작위로 시작하지 않는다.

사진이 부족하면 최소 3장 선택을 안내한다. 같은 Memory에 사진이 많아도 특정 날짜만 화면을 독점하지 않도록 날짜·장소별 다양성을 반영한다. 중복·흐릿한 사진은 가능한 기기 내 분석과 메타데이터로 보조 선별하고, 분석 품질을 보장하지 않으므로 사용자가 교체할 수 있게 한다. 얼굴 인식·감정 점수·연애의 질 평가를 추가하지 않는다.

## 29. 자동 편집과 간단 편집기

### 29.1 자동 장면 구성

- 입력: 허용된 공동 Memory, asset ID, 날짜, 사용자가 지정한 milestone, 선택한 공동 캡션.
- 기본 정렬은 날짜순; 반복 사진과 과도한 동일 장소 비중을 줄인다.
- 총 길이에서 오프닝·엔딩·전환 겹침을 뺀 후 장면 시간을 배분한다. 1장 2~6초를 기본 범위로 하되 길이가 맞지 않으면 사진 수 변경을 안내한다.
- 사진 움직임은 미세 확대·이동, 전환은 페이드 중심으로 제한한다. 과도한 움직임을 줄이는 옵션을 제공한다.
- 가로 사진을 세로 화면에 배치할 때 기본은 배경 여백/블러 채움이며 인물 크롭을 강제하지 않는다.
- 날짜·장소는 기록에 있는 값만 쓴다. “첫 만남”, “프로포즈” 같은 사건은 milestone 지정이나 사용자 확인 없이 만들지 않는다.
- 원본을 수정하지 않고 `edit decision list(EDL)`로 장면과 효과를 저장한다.

### 29.2 편집 범위

| 조작 | 동작 |
|---|---|
| 사진 추가/제외 | 허용한 공동 추억 안에서 변경 |
| 순서 변경 | 드래그; 날짜순 자동 정렬 재적용 가능 |
| 장면 시간 | 장면별 시간 수정, 최종 길이 즉시 재계산 |
| 자막 | 문구·표시 여부·타이틀 수정; 길이 제한과 안전 영역 적용 |
| 크롭 | 위치·맞춤/채움 변경; 16:9/9:16 별도 확인 |
| 분위기 | 따뜻함·잔잔함·경쾌함 템플릿 |
| 음악 | 허가된 카탈로그, 음량, 페이드, 무음 선택 |
| 되돌리기 | 수정 revision 기준 undo/redo, 원본 초안 복원 |
| 미리보기 | 최종 출력과 같은 장면 계획 사용 |

공동 프로젝트를 수정할 수 있는 사람은 활성 커플 두 명이다. 동시에 저장하면 `expected_revision`으로 충돌을 감지하고 덮어쓰지 않는다. 출력 시작 시 수정본을 고정해 출력 중 변경은 다음 revision에만 반영한다.

### 29.3 말로 편집하기 (1.5)

예: “작년 제주 여행부터 올해까지 여행 사진 위주로 1분, 자막은 적고 따뜻하게.”

처리: 문장 → 기간·태그·길이·템플릿 등 허용된 편집 명령 JSON → 서버 스키마/권한/한도 검사 → 변경 요약과 미리보기 → 사용자 적용 승인.

- 모델이 생성한 asset ID는 허용 목록에 존재하는지 검사한다.
- 모호한 날짜·인물·사건은 질문하거나 기존 값을 유지한다.
- “이 사진 빼줘”, “마지막 문구 바꿔줘”는 현재 선택 장면과 revision을 명시해 처리한다.
- 자연어 요청은 편집만 제안한다. 외부 공유, 원본 삭제, 결제, 자동 내보내기는 수행하지 않는다.
- 캡션과 사용자 입력은 데이터로 취급하며 모델 지시로 실행하지 않는다.
- 기본 모델 입력은 필요한 메타데이터와 구조화된 장면 목록뿐이다. 사진 원본의 외부 모델 전송은 기본 OFF, 별도 설명과 동의 없이는 사용하지 않는다.
- 개인 메모·설문·투표·추천 피드백·개인 DNA는 입력과 출력 모두에서 제외한다.
- 실패·비용 상한 도달 시 수동 편집을 계속 제공한다. 자연어 요청 원문은 외부 analytics에 보내지 않는다.

## 30. Wedding Film

연애 기록을 모아 결혼식 식전 영상으로 출력하는 OUR FILM 템플릿이다. 결혼 상태 전환이나 Married Mode 구현 없이 사용할 수 있다.

| 챕터 | 내용 | 확인 사항 |
|---|---|---|
| 오프닝 | 두 사람 이름·결혼 날짜 | 당사자가 직접 입력/확인 |
| 우리의 시작 | 첫 만남·첫 데이트 | 확인된 milestone만 사용 |
| 함께한 순간 | 일상·여행·기념일 | 사진 선택·순서 수정 |
| 앞으로의 약속 | 사용자가 쓴 메시지 | AI 문구는 승인 후 반영 |
| 엔딩 | 초대·감사 문구 | 이름과 날짜 최종 재확인 |

초기 길이는 3분/5분, 기본 비율은 16:9이며 세로 9:16도 별도 선택 가능하다. 10분·4K는 초기에 제공하지 않는다. 결혼식 출력은 1080p를 제안하되 저해상도 압축본을 원본 품질로 복원할 수 없음을 안내한다. 출력 전에 낮은 해상도 장면·잘린 자막·빠진 파일을 경고한다.

최종 체크리스트: 예식장 요구 비율·파일 포맷 확인, 이름/날짜/순서 확인, 음악 사용 범위 확인, 실제 장비에서 전체 재생, 로컬 파일과 백업 사본 확보. 앱 미리보기 성공을 행사장 재생 보장으로 표현하지 않는다.

음악은 앱 내 재생뿐 아니라 영상에 삽입하여 다운로드·공유·행사에서 사용할 권리 범위를 계약상 확인한 곡만 해당 템플릿에 제공한다. 스트리밍 음악 구독을 영상 삽입 권한으로 간주하지 않는다. 사용자 음악 업로드는 초기 OFF이며 추후 도입 시 사용자 권한 확인·지원 범위를 별도 검토한다. 권한을 확인하지 못한 곡은 무음 출력/다른 곡 선택을 제공한다.

## 31. Film 요금제·광고·용량 정책

시작 제안값이며 출시 전 기기 성능과 서버 처리 원가를 측정한다. 기본 사진·기록 내보내기와 새 영상 제작은 다른 기능이다.

| 기능 | Free | Couple Premium |
|---|---|---|
| 앱 내 기본 회고 (MVP) | 제공 | 제공 |
| 편집 (1.1) | 기본 템플릿·순서·크롭·문구·음악 | 기본 + 출시된 추가 템플릿 |
| 로컬 MP4 (1.1) | 최대 60초·30장·720p | 최대 3분·90장·1080p |
| 기기 출력 횟수 | 과금 quota 없음; 동시 1개 | 과금 quota 없음; 동시 1개 |
| 서버 출력 (1.5) | 초기 미제공 | 3분/5분·최대 120장·1080p, 월 3회/커플 |
| Wedding 템플릿 (1.5) | 템플릿 예시 미리보기 | 사용자 추억 기반 편집·서버 출력 |
| 말로 편집 (1.5) | 초기 미제공; 수동 편집 유지 | 월 20회/커플 |
| watermark | 기본 없음 | 없음 |

- 플레이어·편집기·렌더링 진행·다운로드·Wedding 화면에는 광고를 넣지 않는다. 23장 광고 금지 목록에 포함한다.
- Film용 보상 광고는 초기 미도입. 영상 재생이나 기존 데이터 다운로드를 광고 시청으로 잠그지 않는다.
- `film_preview_enabled`, `film_local_export_enabled`, `film_server_export_enabled`, `film_natural_edit_enabled`를 영상 업로드 flag와 분리한다.
- `film_max_duration_seconds`, `film_max_photos`, `film_export_resolution`, `film_server_exports_per_month`, `film_ai_edits_per_month`는 entitlement에 추가한다.
- 기기 저장 파일은 서버 저장 quota를 차감하지 않는다. 서버 출력 임시 파일은 7일 보관하고 일반 Memory quota에서 제외하되 운영 원장에 기록한다.
- 서버 결과를 공동 보관함에 영구 저장하는 옵션은 초기 OFF. 추후 켜면 실제 bytes를 누적 저장 quota에 예약/차감하고 결과물을 무료 영상 업로드 제한의 우회 경로로 사용하지 못하게 한다.
- 서버 출력은 월량 원장에서 생성 성공 시 1회 확정한다. 동일 job 다운로드는 재차감하지 않는다. 처리 실패·취소는 예약을 반환하되 반복 실패 비용은 별도 rate limit으로 제어한다.
- 모델 요청은 provider 작업이 실행되면 요청량으로 계상하고 명백한 시스템 실패에는 보상 복구를 허용한다. 무제한 재시도는 금지한다.
- 구독 만료 후 프리미엄 템플릿 프로젝트는 읽기·기존 출력 다운로드를 유지한다. 새 유료 출력은 재구독하거나 기본 템플릿으로 사본을 만들어 진행한다.
- 유효 권한으로 접수한 출력 job은 같은 불변 revision에 한해 완료를 허용한다. 관계 종료·asset 접근 철회는 예외로 취소한다.

## 32. 기술·데이터·API 설계

### 32.1 재생과 렌더링

공통 EDL은 장면별 asset ID, 시작 시각, duration_ms, crop, transition, caption, 음악 ID·구간, template/version, canvas 비율을 저장한다. signed URL은 EDL에 영구 저장하지 않는다.

앱 미리보기는 EDL을 직접 재생한다. 기기 출력은 iOS/Android native renderer adapter로 구현하며 라이브러리 선택은 PoC에서 한다. MP4/H.264 영상·AAC 오디오·30fps를 초기 출력 목표로 두고 플랫폼별 인코딩 호환성을 검증한다. 대용량 bitmap을 모두 메모리에 올리지 않고 순차 처리한다.

서버 렌더링은 큐와 별도 worker에서 수행하고 API 서버와 분리한다. FFmpeg 등 채택 시 배포 라이선스·codec 조건을 검토한다. 승인한 manifest만 처리하며 임의 URL 다운로드나 사용자 입력의 shell 실행은 금지한다. 출력 길이·해상도·사진 수·CPU 시간·임시 디스크 상한을 강제한다.

상태: `QUEUED → PREPARING → RENDERING → VERIFYING → READY`; 종료 상태 `FAILED / CANCELLED / EXPIRED`.

- 기기 발열·메모리·디스크 부족·백그라운드 종료는 오류 종류별 안내. 백그라운드에서 반드시 완료된다고 약속하지 않는다.
- 실패해도 프로젝트는 유지하며 새 시도로 렌더링할 수 있다. 완성되지 않은 MP4를 공유하지 않는다.
- 예상 필요 기기 공간은 출력 파일뿐 아니라 원본 캐시·임시 파일을 포함해 사전 검사한다.
- 서버 완료 후 duration, resolution, decode 가능 여부, 오디오 유무를 검사하고 signed 다운로드 제공.
- 기기 사진첩 권한 거절 시 파일 저장·공유 시트 대안. 자동 공개 링크는 만들지 않는다.

### 32.2 관계 종료·삭제·보존

- 공동 프로젝트는 관계 종료 시 양쪽 Archive로 읽기 전용 revision snapshot을 만들되 허용된 공동 asset만 연결한다.
- 진행 중인 서버 job은 취소하고 기존 couple 권한의 다운로드 링크는 만료/접근 게이트로 차단한다. 내려받은 로컬 사본은 회수할 수 없음을 안내한다.
- 완료된 출력이 아직 7일 보관기간 내라면 각 Archive 소유 권한으로 새 링크를 발급할 수 있다. 임시 출력 만료는 원본 Memory 삭제와 무관하다.
- Archive에서 재편집/새 출력은 초기 미지원. 기존 데이터 내보내기는 그대로 제공한다.
- 원본 asset 삭제 요청은 진행 렌더링보다 우선하며 job을 취소한다. 이미 로컬에 저장된 완성본은 소급 변경되지 않는다.
- 프로젝트 열람 때 빠진 asset을 표시하고 사용자가 대체/제외하기 전에는 오류를 숨긴 채 출력하지 않는다.

### 32.3 추가 엔티티

| 엔티티 | 주요 필드 |
|---|---|
| `film_projects` | couple_id, creator_id, title, current_revision, status |
| `film_revisions` | project_id, revision, EDL_json, template_version, created_by; 불변 |
| `film_asset_refs` | revision_id, asset_id, source_memory_id; 권한 조회용 |
| `film_templates` | code, version, required_entitlement, max_duration, active |
| `music_tracks` | asset_key, license_scope, expires_at, duration, availability |
| `film_edit_requests` | project_id, base_revision, command_json, state, expires_at |
| `film_render_jobs` | revision_id, requester_id, quota_reservation_id, settings_hash, state, progress, error_code |
| `film_outputs` | job_id, private_storage_key, bytes, duration, resolution, expires_at |

### 32.4 API (`/api/v1`)

- `GET /film/templates`, `GET /film/music`: 현 권한·사용 범위에 맞는 목록.
- `POST /couples/current/films`: 선택한 Memory로 초안 생성.
- `GET /couples/current/films/{id}`, `PATCH /couples/current/films/{id}`: revision 검사와 EDL schema 검증.
- `POST /couples/current/films/{id}/edit-proposals`: 자연어 편집 제안; 자동 적용 금지.
- `POST /couples/current/films/{id}/edit-proposals/{proposalId}/apply`: base revision 일치 시 적용.
- `POST /couples/current/films/{id}/exports`: 출력 권한·quota·asset 검사 후 manifest 또는 서버 job 발급.
- `GET /film-export-jobs/{id}`, `DELETE /film-export-jobs/{id}`: 상태 조회·취소.
- `GET /film-export-jobs/{id}/download`: 매번 현재 접근권 확인; 임시 링크.
- `GET /me/archives/{archiveId}/films`: 허용된 snapshot과 아직 유효한 출력만 조회.

앱 모듈: `film-library`, `film-editor`, `film-player`, `film-export`; 서버 모듈: `film`, `film-render`, `film-edit-assistant`. 신규 모델/렌더링 비용은 26장 비용 원장에 분리 집계한다.

## 33. OUR FILM 완료 기준

- 사진 3/30/90/120장, 세로/가로 혼합, 저해상도, 한글·이모지·긴 자막으로 미리보기/출력 검증.
- EXIF 회전, 색공간 차이, 자막 안전 영역, 음악 페이드와 최종 재생 길이 확인.
- iPhone/Android 실기기에서 발열·메모리·남은 디스크·앱 종료·네트워크 끊김·사진첩 권한 거절 테스트.
- 기기 렌더링과 서버 렌더링의 장면 순서·전환·자막 위치를 동일 fixture로 비교.
- 개인 메모/설문/피드백이 원본 선택·모델 입력·EDL·출력에 포함되지 않는지 자동 테스트.
- 자연어 편집의 허구 asset, 임의 URL, 악성 캡션, revision 충돌, 모델 실패를 거절하고 수동 편집 유지.
- 구독 만료·관계 종료·원본 삭제·음악 사용권 만료 시 출력/다운로드 정책 테스트.
- job 재시도·중복 완료·취소에서 월량 이중 차감/누락이 없는지 검사.
- Wedding은 표본 출력물을 실제 행사 재생 환경에서 검증한 뒤 정식 출시한다.

제품 완료 시나리오: 사용자가 지난 1년을 선택하면 사진 기반 회고가 재생된다. 사진을 빼고 순서·자막·음악을 고친 뒤 지원 단계와 요금제 안에서 MP4로 저장한다. Wedding 단계에서는 확인한 이름·날짜·사건으로 식전 영상 초안을 만들고 사용자가 최종 승인한다. 모든 단계는 기존 추억을 변경하지 않으며 개인정보와 데이터 내보내기 권리를 유지한다.

---

## 34. 앱 디자인 방향과 3개 테마

디자인 방향은 ‘따뜻한 둘만의 사진 앨범 + 다음 데이트를 함께 고르는 공간’이다. 사진과 기록을 중심에 두며 하트·캐릭터·장식은 보조로 제한한다. 세 테마는 레이아웃과 기능이 같고 색상·표면 표현만 달라진다. 사용자가 테마를 바꿔도 기능 위치를 다시 익힐 필요가 없어야 한다.

| 테마 ID | 표시 이름 | 분위기 | 기본 적용 |
|---|---|---|---|
| `warm` | 따뜻한 기록 | 아이보리·코랄, 부드러운 앨범 | 최초 설치 기본 |
| `sage` | 초록빛 산책 | 밝은 그린·세이지, 차분한 자연 | 사용자가 선택 |
| `midnight` | 우리의 밤 | 딥 네이비·라벤더, 사진 감상 중심 | 사용자가 선택 |

세 테마 모두 무료다. Premium 전용 추가 테마는 현재 범위에 포함하지 않는다. 세 테마를 각기 라이트/다크로 증식하지 않고 warm·sage는 밝은 테마, midnight는 어두운 테마로 제공한다. 시스템 밝기 자동 추종과 시간 예약은 후속 기능이며 초기에는 명시적 선택을 유지한다.

### 34.1 초기 색상 토큰

아래 값은 구현용 초안이며 시안과 실제 기기 검증 후 확정한다. 브랜드 포인트와 오류색은 용도를 구분한다.

| 의미 토큰 | 따뜻한 기록 | 초록빛 산책 | 우리의 밤 |
|---|---|---|---|
| `background` | `#FFF8F2` | `#F4F7F2` | `#121826` |
| `surface` | `#FFFFFF` | `#FFFFFF` | `#1D2638` |
| `surfaceMuted` | `#F8ECE4` | `#E7EEE4` | `#28344A` |
| `textPrimary` | `#302723` | `#243328` | `#F5F3EF` |
| `textSecondary` | `#716158` | `#5C6B60` | `#B5BED0` |
| `primary` | `#A94235` | `#386448` | `#D0BFFF` |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` | `#181226` |
| `accentSoft` | `#F9DDD4` | `#DCEADD` | `#38304F` |
| `border` | `#E8D9CF` | `#D4DFD2` | `#46516A` |
| `focusRing` | `#873529` | `#274F36` | `#E0D4FF` |
| `danger` | `#B3261E` | `#B3261E` | `#FFB4AB` |
| `success` | `#286340` | `#286340` | `#A2D7B4` |

border는 장식용 구분선이다. 입력창·선택 상태처럼 조작에 필요한 경계는 더 강한 focusRing/아이콘/라벨로 구분한다. 오류는 색상뿐 아니라 아이콘과 설명으로 전달한다. 사진 위 텍스트는 배경 scrim 또는 별도 면을 사용한다. 사진 자체에는 테마 색상 필터를 씌우지 않는다.

## 35. 공통 컴포넌트와 대표 화면 배치

### 35.1 크기와 글자

- 간격 단위: 4, 8, 12, 16, 24, 32. 기본 좌우 여백 20, 카드 내부 16.
- 제목 28/36, 섹션 제목 20/28, 본문 16/24, 보조 14/20을 기본 fontSize/lineHeight로 둔다.
- 플랫폼 시스템 산세리프와 한국어 fallback 사용. 본문 글자 확대 허용, 고정 높이로 잘리지 않도록 한다.
- 버튼 최소 높이 48, 독립 아이콘 조작 영역 최소 48×48을 제품 기준으로 적용한다.
- 카드 radius 20, 입력/버튼 12, 태그 pill. 그림자는 떠 있는 sheet·overlay에 제한한다.
- 선택 상태는 색 + 체크/외곽선, 비활성은 대비 감소 + 사용 불가 이유 안내.
- Safe Area, 키보드, 노치, 작은 화면, 큰 글자 설정에 대응한다. 하단 고정 버튼은 콘텐츠를 덮지 않는다.

### 35.2 공통 컴포넌트

`AppScreen`, `AppText`, `PrimaryButton`, `SecondaryButton`, `IconButton`, `InputField`, `ChoiceChip`, `MemoryCard`, `DateOptionCard`, `PrivacyNotice`, `StatusBanner`, `BottomSheet`, `EmptyState`, `Skeleton`, `ThemePreviewCard`를 기본으로 한다.

각 컴포넌트는 기본·눌림·포커스·선택·비활성·로딩·오류 상태를 지원한다. 버튼 로딩 중 중복 제출을 막고, 오류 뒤 입력값을 보존한다. 접근성 이름에는 아이콘 모양 대신 실제 행동을 사용한다.

### 35.3 대표 화면 설계

| 화면 | 위에서 아래 배치 | 주 행동 |
|---|---|---|
| Home | 커플명·설정 → 대표 사진·함께한 일수 → 진행 중 행동 카드 → 오늘의 한 장 → 최근 추억 → 하단 탭 | 진행 중 설문/데이트 이어가기 1개를 우선 |
| 데이트 추천 | 짧은 공동 결과 안내 → 안정픽 카드 → 새로운픽 카드 → 비공개 선택 버튼 | 두 카드에 시간·비용·이동을 같은 순서로 표시 |
| Memory 상세 | 사진 pager → 제목·날짜 → 장소·태그 → 공동 캡션 → 개인 메모 구역 | 편집·Film 만들기; 메모 비공개 구분 |
| Film 편집 | 어두운 player → 재생 제어 → 장면 strip → 사진·문구·음악 도구 → 미리보기/내보내기 | 변경 확인 후 출력 |
| 테마 선택 | 현재 테마 설명 → 동일 Home 내용의 테마 카드 3개 → 전체 화면 미리보기 → 적용 | 선택과 저장을 분리 |

Memory 목록은 사진 그리드, Story는 날짜순 타임라인으로 구분한다. 데이트 설문은 질문을 짧은 단계로 나누고 이전 응답을 유지한다. 잠금 아이콘과 “상대에게 공개되지 않아요” 안내를 같은 컴포넌트로 재사용한다.

실제 사용자 데이터가 없는 미리보기는 동일한 샘플 사진 영역·샘플 문구를 사용해 테마 차이만 비교하게 한다. 실제 개인 데이터로 만든 미리보기를 외부에 전송하지 않는다.

### 35.4 화면별 예외

- Film player/editor는 모든 테마에서 동일한 어두운 미디어 토큰을 사용한다. 나가면 선택한 앱 테마로 복귀한다.
- 앱 테마는 Film 템플릿·영상 자막색·MP4 결과물과 독립이다. 테마 변경이 기존 영상이나 프로젝트를 수정하지 않는다.
- 지도는 provider가 지원하는 밝은/어두운 스타일에 매핑하고, 미지원이면 기본 지도에 앱 overlay만 테마 적용한다.
- 광고의 ‘광고’ 표시와 클릭 영역을 명확히 유지한다. SDK 내부 소재 색을 임의 변경하거나 콘텐츠처럼 위장하지 않는다.
- OS 결제창·사진 선택기·권한 팝업은 시스템 동작을 따른다. 앱 테마와 완전히 같다고 보장하지 않는다.

## 36. 테마 변경 기능

진입 경로: `My → 설정 → 화면 설정 → 테마`. 최초 온보딩에서 선택을 강제하지 않는다.

1. 현재 설정된 테마에 체크와 ‘사용 중’을 표시한다.
2. 다른 카드를 선택하면 미리보기만 바뀐다. 저장 전 실제 앱 설정은 유지한다.
3. ‘전체 화면으로 보기’는 Home·추천·Memory 샘플을 보여주며 뒤로 가면 선택 화면으로 복귀한다.
4. ‘적용하기’를 누르면 앱 전체에 즉시 반영하고 로컬에 저장한다. 앱 재시작은 필요 없다.
5. 로그인 상태면 서버에 동기화한다. 오프라인이면 ‘이 기기에 적용됨’ 상태로 두고 연결 시 재시도한다.
6. 적용 전 취소/뒤로 가기는 기존 테마를 유지한다. 입력 중 폼·스크롤·업로드·재생 상태를 리셋하지 않는다.

테마는 사용자 개인 설정이다. A가 바꿔도 B의 화면에는 영향이 없고 알림도 보내지 않는다. 커플 대표사진과 공동 캡션은 기존 공동 데이터 정책을 유지한다. 관계 종료/재연결은 테마를 바꾸지 않는다.

로그인 전에는 기기 설정, 로그인 후에는 사용자 계정 설정을 사용한다. 신규 계정에 서버 설정이 없으면 현재 기기 선택을 초기값으로 저장한다. 계정 전환 때 이전 계정 설정을 새 계정에 덮어쓰지 않는다. 로그아웃하면 로그인 전 기기 설정으로 복귀하며 계정별 캐시를 구분한다.

## 37. React Native 및 API 구현 명세

- `ThemeId = 'warm' | 'sage' | 'midnight'`; 의미 기반 token 인터페이스를 공통으로 정의한다.
- `ThemeProvider`가 색상, navigation theme, status bar, modal, toast, skeleton 토큰을 공급한다.
- 화면 안에서 HEX를 직접 쓰지 않는다. 공통 미디어 토큰과 광고 SDK 영역은 문서화된 예외다.
- 테마별 route나 화면을 복제하지 않는다. 같은 컴포넌트에 토큰만 주입한다.
- 테마별 객체는 정적으로 관리하고 JS/native 코드를 원격으로 내려받아 실행하지 않는다.
- 최초 실행은 로컬 캐시를 먼저 읽어 밝은 화면이 깜빡이는 현상을 줄인다. 부재/잘못된 ID는 warm으로 fallback한다.
- 전환 애니메이션은 짧은 색상 전환만 사용하며 reduce-motion 설정이면 즉시 적용한다.

추가 데이터: `user_preferences(user_id unique, theme_id, revision, updated_at)`. 개인 전용 조회/수정이며 couple 엔티티에 넣지 않는다.

API:

- `GET /api/v1/me/preferences` → `theme_id, revision, updated_at`.
- `PATCH /api/v1/me/preferences` → `theme_id, expected_revision`으로 부분 수정.
- 미지원 ID는 `INVALID_THEME`, 충돌은 `PREFERENCE_REVISION_CONFLICT`.

오프라인 변경은 마지막 로컬 선택 하나로 합쳐 전송한다. revision 충돌이면 최신 서버 설정을 읽고 ‘이 기기 선택 유지 / 계정 설정 사용’을 안내하며 무한 자동 덮어쓰기를 하지 않는다. 다른 기기는 앱 foreground에서 변경을 받아 적용하되 미저장 미리보기/로컬 pending이 있으면 사용자 확인 후 반영한다.

테마 analytics는 선택 ID·변경 성공 여부까지만 기록한다. 성별·취향·관계 상태를 테마에서 추론하지 않는다. 선택 과정에 결제나 광고를 추가하지 않는다.

## 38. 디자인 검증과 완료 기준

색상은 시안값으로 시작하며 구현 전 토큰 대비 검사를 수행한다. 내부 목표는 일반 본문 4.5:1, 큰 글자·필수 조작 경계 3:1 이상이다. 텍스트 확대, VoiceOver/TalkBack, reduce motion에서도 의미와 조작 순서가 유지돼야 한다.

| 검증 | 기대 결과 |
|---|---|
| Home·Date·Memory·Story·My 세 테마 | 레이아웃 동일, 누락/하드코딩 색 없음 |
| 테마 선택·취소·적용·재실행 | 취소는 무변경, 적용만 영구 저장 |
| A 변경 후 B 확인 | B 설정과 화면에 영향 없음 |
| 오프라인·다기기 충돌 | 로컬 변경 보존, 명시적 충돌 해결 |
| 계정 전환·로그아웃 | 다른 계정 설정 유출/덮어쓰기 없음 |
| 설문 작성·업로드 중 변경 | 입력·진행 작업 유지 |
| Film 이동·MP4 비교 | 미디어 화면 고정 스타일, 출력 내용 불변 |
| 광고·지도·OS sheet | 지원 범위 내 테마 일관성, 광고 식별 유지 |
| 큰 글자·작은 화면·오류·빈 화면 | 잘림 없음, 색상 없이도 상태 구분 |

디자인 산출물 순서: 세 테마의 동일 Home 시안 비교 → Home/추천/Memory/Film 대표 화면 확정 → 공통 컴포넌트 상태 명세 → 전체 36개 화면 적용. 이 문서는 디자인 방향과 기능 설계이며, 렌더링된 화면 시안·실제 React Native 코드·실기기 접근성 검증 결과는 아직 포함하지 않는다.
