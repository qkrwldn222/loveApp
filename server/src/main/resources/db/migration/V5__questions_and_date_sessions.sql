-- Phase 3: 질문·취향 신호·Date Session·추천·투표·피드백 (스펙 4.2~4.7, 9장, 11장, 14.1)

-- ── 질문 ─────────────────────────────────────────────────

CREATE TABLE question_templates (
    id            BIGSERIAL PRIMARY KEY,
    type          VARCHAR(20)  NOT NULL,          -- PREFERENCE / RELATIONSHIP
    prompt        VARCHAR(300) NOT NULL,
    dimension     VARCHAR(40),                    -- PREFERENCE 답이 반영될 취향 축
    answer_schema TEXT         NOT NULL,          -- 선택지 JSON
    active        BOOLEAN      NOT NULL DEFAULT true
);

CREATE TABLE question_instances (
    id          BIGSERIAL PRIMARY KEY,
    couple_id   BIGINT      NOT NULL REFERENCES couples(id),
    template_id BIGINT      NOT NULL REFERENCES question_templates(id),
    offered_on  DATE        NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    CONSTRAINT uq_question_daily UNIQUE (couple_id, offered_on)
);

-- 원답 비공개 (스펙 4.2). 사용자 간 조회 API를 만들지 않는다 (스펙 9.2).
CREATE TABLE question_answers (
    id          BIGSERIAL PRIMARY KEY,
    instance_id BIGINT      NOT NULL REFERENCES question_instances(id),
    user_id     BIGINT      NOT NULL REFERENCES users(id),
    answer_json TEXT        NOT NULL,
    visibility  VARCHAR(20) NOT NULL DEFAULT 'PRIVATE',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_answer_per_user UNIQUE (instance_id, user_id)
);

-- 개인 취향 벡터의 원천 신호 (스펙 4.2). API로 원값을 노출하지 않는다.
CREATE TABLE preference_signals (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    couple_id   BIGINT       NOT NULL REFERENCES couples(id),
    dimension   VARCHAR(40)  NOT NULL,
    value       DOUBLE PRECISION NOT NULL,       -- -1.0 ~ 1.0
    weight      DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    source      VARCHAR(20)  NOT NULL,           -- QUESTION / FEEDBACK
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_pref_signals_user ON preference_signals(user_id, dimension, occurred_at);

-- ── Date Session (스펙 14.1 상태머신) ─────────────────────

CREATE TABLE date_sessions (
    id            BIGSERIAL PRIMARY KEY,
    couple_id     BIGINT      NOT NULL REFERENCES couples(id),
    creator_id    BIGINT      NOT NULL REFERENCES users(id),
    scheduled_for DATE        NOT NULL,
    time_slot     VARCHAR(20) NOT NULL DEFAULT 'AFTERNOON', -- MORNING/AFTERNOON/EVENING
    status        VARCHAR(30) NOT NULL DEFAULT 'WAITING_SURVEYS',
    reroll_count  INT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_sessions_couple ON date_sessions(couple_id, status);
-- 커플당 진행 중 세션 1개 (완료/취소 전 새 세션 금지 — UX 단순화)
CREATE UNIQUE INDEX uq_session_active_couple ON date_sessions(couple_id)
    WHERE status IN ('WAITING_SURVEYS','GENERATING','READY_TO_VOTE','MATCHED');

-- 비공개 설문. TODO(Phase 4 보안): answer_json 필드 수준 암호화(encrypted_answer_json) 적용.
CREATE TABLE date_surveys (
    id           BIGSERIAL PRIMARY KEY,
    session_id   BIGINT      NOT NULL REFERENCES date_sessions(id),
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    answer_json  TEXT        NOT NULL,
    submitted    BOOLEAN     NOT NULL DEFAULT false,
    submitted_at TIMESTAMPTZ,
    CONSTRAINT uq_survey_per_user UNIQUE (session_id, user_id)
);

-- 추천 실행마다 버전·입력 snapshot 저장 → 재현 가능 (스펙 9.2). API로 노출하지 않는다.
CREATE TABLE date_recommendation_runs (
    id                BIGSERIAL PRIMARY KEY,
    session_id        BIGINT      NOT NULL REFERENCES date_sessions(id),
    version           INT         NOT NULL,              -- 세션 내 후보 버전 (reroll마다 +1)
    algorithm_version VARCHAR(20) NOT NULL,
    input_snapshot    TEXT        NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_run_version UNIQUE (session_id, version)
);

CREATE TABLE date_candidates (
    id               BIGSERIAL PRIMARY KEY,
    run_id           BIGINT       NOT NULL REFERENCES date_recommendation_runs(id),
    pick_type        VARCHAR(20)  NOT NULL,   -- SAFE / NOVEL / COMPROMISE
    category         VARCHAR(40)  NOT NULL,
    title            VARCHAR(100) NOT NULL,
    description      VARCHAR(500) NOT NULL,
    score            DOUBLE PRECISION NOT NULL,
    reason_json      TEXT         NOT NULL,   -- 공동 표현 이유 목록 (개인 출처 없음)
    constraints_json TEXT         NOT NULL    -- 예산/이동 등 공동 조건
);

-- 비공개 투표 (스펙 4.6). (session, user, run) unique — reroll 시 새 run으로 초기화.
CREATE TABLE date_votes (
    id           BIGSERIAL PRIMARY KEY,
    session_id   BIGINT      NOT NULL REFERENCES date_sessions(id),
    run_id       BIGINT      NOT NULL REFERENCES date_recommendation_runs(id),
    user_id      BIGINT      NOT NULL REFERENCES users(id),
    vote_type    VARCHAR(20) NOT NULL,        -- SAFE / NOVEL / COMPROMISE / EITHER / REROLL
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_vote_per_user UNIQUE (run_id, user_id)
);

CREATE TABLE date_plans (
    id                    BIGSERIAL PRIMARY KEY,
    session_id            BIGINT      NOT NULL UNIQUE REFERENCES date_sessions(id),
    selected_candidate_id BIGINT      NOT NULL REFERENCES date_candidates(id),
    status                VARCHAR(20) NOT NULL DEFAULT 'PLANNED', -- PLANNED / COMPLETED
    scheduled_for         DATE        NOT NULL,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 비공개 추천 피드백 (스펙 4.7). 상대에게 어떤 API로도 노출하지 않는다.
CREATE TABLE recommendation_feedback (
    id              BIGSERIAL PRIMARY KEY,
    plan_id         BIGINT      NOT NULL REFERENCES date_plans(id),
    user_id         BIGINT      NOT NULL REFERENCES users(id),
    fit_score       VARCHAR(20) NOT NULL,     -- PERFECT / GOOD / NEUTRAL / NOT_FOR_ME
    adjustment_tags TEXT,                     -- JSON 배열
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_feedback_per_user UNIQUE (plan_id, user_id)
);

-- ── 질문 시드 (콜드스타트용 Preference 5 + Relationship 2) ──

INSERT INTO question_templates (type, prompt, dimension, answer_schema) VALUES
 ('PREFERENCE', '웨이팅 30분, 괜찮은 편인가요?', 'WAIT_TOLERANCE',
  '{"options":[{"value":1,"label":"맛집이라면 기꺼이"},{"value":0,"label":"상황 따라"},{"value":-1,"label":"기다리는 건 별로"}]}'),
 ('PREFERENCE', '데이트에서 더 끌리는 쪽은?', 'ACTIVITY_LEVEL',
  '{"options":[{"value":1,"label":"몸을 움직이는 활동"},{"value":-1,"label":"앉아서 즐기는 여유"}]}'),
 ('PREFERENCE', '새로 생긴 곳 vs 늘 가던 곳?', 'NOVELTY_SEEKING',
  '{"options":[{"value":1,"label":"새로운 곳 탐험"},{"value":-1,"label":"익숙한 단골집"}]}'),
 ('PREFERENCE', '사람 많은 핫플레이스, 어때요?', 'CROWD_TOLERANCE',
  '{"options":[{"value":1,"label":"북적여야 재밌지"},{"value":-1,"label":"한적한 곳이 좋아"}]}'),
 ('PREFERENCE', '데이트 비용, 어느 쪽에 가깝나요?', 'BUDGET_STYLE',
  '{"options":[{"value":1,"label":"특별한 날엔 아낌없이"},{"value":-1,"label":"가성비 있게 자주"}]}'),
 ('RELATIONSHIP', '함께 살게 되면 가장 기대되는 것은?', NULL,
  '{"freeText":true}'),
 ('RELATIONSHIP', '올해 둘이 꼭 해보고 싶은 한 가지는?', NULL,
  '{"freeText":true}');
