-- =====================================================================
--  임장왕 (salzip.kr) — 03. 인덱스 / 튜닝
--  01_schema.sql 의 기본 인덱스에 더해 검색·집계 성능용 보조 인덱스
--  (이미 존재하면 무시되도록 저장 프로시저로 존재 여부를 검사)
-- =====================================================================

SET NAMES utf8mb4;

DROP PROCEDURE IF EXISTS iw_add_index;
DELIMITER $$
CREATE PROCEDURE iw_add_index(IN p_table VARCHAR(64), IN p_index VARCHAR(64), IN p_cols VARCHAR(255))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE()
          AND table_name   = p_table
          AND index_name   = p_index
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE `', p_table, '` ADD INDEX `', p_index, '` (', p_cols, ')');
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

-- 제목 검색 (LIKE 'prefix%' 활용)
CALL iw_add_index('iw_content', 'idx_content_title',  '`title`(100)');
-- 출처명 검색
CALL iw_add_index('iw_content', 'idx_content_source', '`source_name`');
-- 조회수 랭킹
CALL iw_add_index('iw_content', 'idx_content_views',  '`status`, `view_count`');
-- 태그명 검색
CALL iw_add_index('iw_tag',     'idx_tag_name',       '`tag_name`');
-- 카테고리 슬러그 + 활성
CALL iw_add_index('iw_category','idx_category_slug_active', '`category_slug`, `is_active`');
-- 모니터링 카테고리
CALL iw_add_index('iw_category','idx_category_monitoring',  '`is_monitoring`, `is_active`');

DROP PROCEDURE IF EXISTS iw_add_index;

-- ---------------------------------------------------------------------
--  참고: 데이터가 누적되어 LIKE 검색이 느려질 경우 (MySQL 5.7+ / InnoDB)
--        ngram 파서 기반 FULLTEXT 인덱스로 전환합니다.
--
--  ALTER TABLE iw_content ADD FULLTEXT INDEX ft_content (title, summary, body) WITH PARSER ngram;
--  이후 검색 쿼리:
--  SELECT * FROM iw_content
--   WHERE MATCH(title, summary, body) AGAINST (? IN BOOLEAN MODE);
-- ---------------------------------------------------------------------
