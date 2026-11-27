-- 게임 모드 구분: RECALL(설명 보고 키워드 떠올리기) / DICTATION(키워드 보고 받아쓰기)
-- 기존 행은 모두 RECALL로 채워진다. 기본값이 있는 컬럼 추가라 PostgreSQL 11+에서는 테이블 재작성 없이 끝난다.
ALTER TABLE attempt ADD COLUMN mode VARCHAR(10) DEFAULT 'RECALL' NOT NULL;
