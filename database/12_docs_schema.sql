-- =====================================================================
--  임장왕 (salzip.kr) — 12. 자료(Docs) 스키마
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  테이블 접두사 : iw_doc_
--  실행 : mysql -u USER -p DBNAME < 12_docs_schema.sql
--
--  ※ 기존 테이블은 건드리지 않고 테이블만 추가합니다.
--    공개 화면 /docs (좌측 20% 폴더 트리 + 우측 80% 자료 본문)
--    관리자 화면 /admin/docs (트리 CRUD + HTML 업로드/편집)
--
--  [설계 요약]
--    iw_doc_folder  자료 폴더 (자기참조 parent_id 로 N단계 트리)
--    iw_doc         자료 1건 (HTML 본문 html_body)
--
--  [인덱스 길이 주의]
--    Cafe24 MariaDB 10.1 은 InnoDB ROW_FORMAT=COMPACT / large_prefix OFF 인
--    경우가 많아 인덱스 키 최대 길이가 767 바이트입니다.
--    utf8mb4 는 문자당 4 바이트이므로 인덱스 대상 컬럼은 VARCHAR(190) 이하로
--    유지합니다. (folder_name 120자, title 300자는 인덱스 대상이 아님)
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- D1. 자료 폴더 (자기참조 트리, N단계)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_doc_folder (
    folder_id      BIGINT       NOT NULL AUTO_INCREMENT,

    parent_id      BIGINT       NULL COMMENT 'NULL = 최상위 폴더',

    folder_name    VARCHAR(120) NOT NULL COMMENT '폴더 이름',
    description    VARCHAR(500) NULL     COMMENT '폴더 설명',

    depth          INT          NOT NULL DEFAULT 1 COMMENT '1=최상위',
    sort_order     INT          NOT NULL DEFAULT 0 COMMENT '작을수록 먼저',

    is_active      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=공개, 0=숨김',
    is_deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '1=소프트 삭제',

    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (folder_id),
    KEY idx_doc_folder_parent (parent_id),
    KEY idx_doc_folder_order (parent_id, sort_order, folder_id),
    KEY idx_doc_folder_active (is_active, is_deleted),

    CONSTRAINT fk_doc_folder_parent
        FOREIGN KEY (parent_id) REFERENCES iw_doc_folder (folder_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- D2. 자료 (HTML 문서 1건)
--   status : PUBLISHED | DRAFT | PRIVATE
--   html_body : 업로드한 HTML 원문 또는 에디터로 편집한 HTML
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_doc (
    doc_id         BIGINT       NOT NULL AUTO_INCREMENT,

    folder_id      BIGINT       NULL COMMENT 'NULL = 폴더 없음(최상위)',
    title          VARCHAR(300) NOT NULL,
    summary        VARCHAR(500) NULL,

    html_body      LONGTEXT     NULL COMMENT '자료 HTML 본문 (저장 시 살균)',

    status         VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED | DRAFT | PRIVATE',

    source_name    VARCHAR(150)  NULL COMMENT '출처',
    source_url     VARCHAR(1000) NULL COMMENT '출처 URL',

    author_id      BIGINT       NULL COMMENT '작성 관리자 admin_id',
    view_count     BIGINT       NOT NULL DEFAULT 0,

    sort_order     INT          NOT NULL DEFAULT 0,
    is_deleted     TINYINT      NOT NULL DEFAULT 0,

    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (doc_id),
    KEY idx_doc_folder (folder_id, sort_order, doc_id),
    KEY idx_doc_status (status, is_deleted, updated_at),
    KEY idx_doc_updated (is_deleted, updated_at),

    CONSTRAINT fk_doc_folder
        FOREIGN KEY (folder_id) REFERENCES iw_doc_folder (folder_id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
