-- 데이트 가계부 (2026-09-17): 공동 장부 — 두 사람이 함께 보는 명시적 공유 입력이다.
-- (비공개 개인 입력이 아니므로 privacy invariant의 개인 답변 보호 대상이 아니다)
CREATE TABLE date_expenses (
    id            BIGSERIAL PRIMARY KEY,
    couple_id     BIGINT NOT NULL REFERENCES couples(id),
    memory_id     BIGINT REFERENCES memories(id),
    spent_on      DATE NOT NULL,
    title         VARCHAR(100) NOT NULL,
    amount        BIGINT NOT NULL CHECK (amount >= 0),
    payer_user_id BIGINT NOT NULL REFERENCES users(id),
    created_by    BIGINT NOT NULL REFERENCES users(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_expenses_couple_month ON date_expenses (couple_id, spent_on);
