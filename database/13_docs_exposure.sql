-- =====================================================================
--  임장왕 (salzip.kr) — 13. 자료(iw_doc) 노출 옵션 컬럼 추가
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  실행 : mysql -u USER -p DBNAME < 13_docs_exposure.sql
--
--  ※ 12_docs_schema.sql 을 먼저 실행한 뒤에 실행하세요.
--    (운영 중인 DB 에 그대로 적용해도 안전합니다 — 데이터는 그대로 남습니다)
--
--  [왜 필요한가]
--    콘텐츠(iw_content)에는 이미 노출 옵션 3종이 있습니다.
--      is_main     메인 노출
--      is_featured 헤드라인
--      is_notice   공지
--    자료(iw_doc)에는 같은 옵션이 없어 관리자 화면에서 설정할 수 없었습니다.
--    iw_content 와 같은 이름·타입(TINYINT NOT NULL DEFAULT 0)으로 컬럼을
--    추가해, 자료에도 동일한 노출 옵션 기능을 제공합니다.
--
--  [동작 규칙]
--    · 기본값 0 → 기존 자료·기존 동작은 전혀 바뀌지 않습니다.
--    · 1 = 적용. 메인 화면 '자료' 영역 정렬과 노출에 사용합니다.
--      (is_featured DESC, is_notice DESC, is_main DESC, updated_at DESC)
-- =====================================================================

SET NAMES utf8mb4;

ALTER TABLE iw_doc
    ADD COLUMN is_featured TINYINT NOT NULL DEFAULT 0 COMMENT '1=헤드라인' AFTER status,
    ADD COLUMN is_notice   TINYINT NOT NULL DEFAULT 0 COMMENT '1=공지'    AFTER is_featured,
    ADD COLUMN is_main     TINYINT NOT NULL DEFAULT 0 COMMENT '1=메인 노출' AFTER is_notice;

ALTER TABLE iw_doc
    ADD KEY idx_doc_exposure (is_deleted, status, is_featured, is_notice, is_main);
