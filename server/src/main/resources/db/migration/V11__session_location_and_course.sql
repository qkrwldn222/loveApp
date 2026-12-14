-- 장소 기반 추천 코스: 세션에 만날 동네(location_context — 스펙 9.1 필드) + 후보에 실장소 코스
ALTER TABLE date_sessions ADD COLUMN location_context VARCHAR(60);
ALTER TABLE date_candidates ADD COLUMN stops_json TEXT;
