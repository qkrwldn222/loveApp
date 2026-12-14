-- 진행 중 세션 unique에 PLANNED 포함 — 피드백 완료 전 새 세션 생성을 막는다.
DROP INDEX uq_session_active_couple;
CREATE UNIQUE INDEX uq_session_active_couple ON date_sessions(couple_id)
    WHERE status IN ('WAITING_SURVEYS','GENERATING','READY_TO_VOTE','MATCHED','PLANNED');
