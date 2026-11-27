-- =====================================================================
--  임장왕 (salzip.kr) — 01. 스키마
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x  (Cafe24 제공 MySQL 호환)
--  문자셋 : utf8mb4 (이모지·한글 완전 지원)
--  테이블 접두사 : iw_
--  실행 : mysql -u USER -p DBNAME < 01_schema.sql
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 계층형 카테고리 (자기참조, 3단계 운용 / DB는 N단계 수용)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_category (
    category_id   BIGINT       NOT NULL AUTO_INCREMENT,
    parent_id     BIGINT       NULL,
    category_name VARCHAR(100) NOT NULL,
    category_slug VARCHAR(150) NOT NULL,
    description   VARCHAR(500) NULL,
    thumbnail_path VARCHAR(500) NULL,

    depth         INT          NOT NULL DEFAULT 1,
    sort_order    INT          NOT NULL DEFAULT 0,

    is_active     TINYINT      NOT NULL DEFAULT 1 COMMENT '1=사용, 0=숨김',
    is_monitoring TINYINT      NOT NULL DEFAULT 0 COMMENT '1=모니터링 주제',
    is_main       TINYINT      NOT NULL DEFAULT 0 COMMENT '1=메인 노출',
    is_deleted    TINYINT      NOT NULL DEFAULT 0 COMMENT '소프트 삭제',

    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (category_id),
    UNIQUE KEY uk_category_slug (category_slug),
    KEY idx_category_parent (parent_id),
    KEY idx_category_order (parent_id, sort_order),
    KEY idx_category_active (is_active, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 2. 콘텐츠 기본 (모든 유형을 단일 테이블에서 관리)
--    content_type : POST | YOUTUBE | IMAGE | GALLERY | LINK | DOCUMENT
--    status       : DRAFT | PUBLISHED | PRIVATE | DELETED
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_content (
    content_id     BIGINT       NOT NULL AUTO_INCREMENT,

    title          VARCHAR(300) NOT NULL,
    summary        VARCHAR(500) NULL,
    body           LONGTEXT     NULL,

    content_type   VARCHAR(20)  NOT NULL DEFAULT 'POST',
    thumbnail_path VARCHAR(500) NULL,

    source_name    VARCHAR(150) NULL,
    source_url     VARCHAR(1000) NULL,

    status         VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',

    is_featured    TINYINT      NOT NULL DEFAULT 0 COMMENT '1=메인 헤드라인',
    is_notice      TINYINT      NOT NULL DEFAULT 0,
    is_main        TINYINT      NOT NULL DEFAULT 0 COMMENT '1=메인 영역 노출',

    view_count     BIGINT       NOT NULL DEFAULT 0,

    author_id      BIGINT       NOT NULL,

    published_at   DATETIME     NULL,
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (content_id),
    KEY idx_content_date (status, published_at),
    KEY idx_content_type (content_type, status),
    KEY idx_content_featured (is_featured, status, published_at),
    KEY idx_content_main (is_main, status, published_at),
    KEY idx_content_ctime (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 3. 콘텐츠 ↔ 카테고리 (N:M)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_content_category (
    content_id  BIGINT  NOT NULL,
    category_id BIGINT  NOT NULL,
    is_primary  TINYINT NOT NULL DEFAULT 0,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (content_id, category_id),
    KEY idx_cc_category (category_id, content_id),

    CONSTRAINT fk_cc_content  FOREIGN KEY (content_id)  REFERENCES iw_content (content_id)  ON DELETE CASCADE,
    CONSTRAINT fk_cc_category FOREIGN KEY (category_id) REFERENCES iw_category (category_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 4. 첨부 파일 (사진 / PDF)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_content_file (
    file_id       BIGINT       NOT NULL AUTO_INCREMENT,
    content_id    BIGINT       NULL COMMENT 'NULL = 업로드 직후 임시(콘텐츠 저장 시 연결)',

    original_name VARCHAR(255) NOT NULL,
    stored_name   VARCHAR(255) NOT NULL,
    file_path     VARCHAR(500) NOT NULL,

    mime_type     VARCHAR(100) NULL,
    file_size     BIGINT       NOT NULL DEFAULT 0,

    file_type     VARCHAR(20)  NULL COMMENT 'IMAGE | DOCUMENT',
    sort_order    INT          NOT NULL DEFAULT 0,

    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (file_id),
    KEY idx_file_content (content_id, sort_order),

    CONSTRAINT fk_file_content FOREIGN KEY (content_id) REFERENCES iw_content (content_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 5. 유튜브 / 외부 링크
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_content_link (
    link_id    BIGINT        NOT NULL AUTO_INCREMENT,
    content_id BIGINT        NOT NULL,

    link_type  VARCHAR(20)   NOT NULL COMMENT 'YOUTUBE | EXTERNAL',
    link_url   VARCHAR(1000) NOT NULL,

    video_id   VARCHAR(50)   NULL COMMENT 'YouTube 11자리 ID',
    link_title VARCHAR(300)  NULL,

    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (link_id),
    KEY idx_link_content (content_id),

    CONSTRAINT fk_link_content FOREIGN KEY (content_id) REFERENCES iw_content (content_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 6. 태그
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_tag (
    tag_id   BIGINT       NOT NULL AUTO_INCREMENT,
    tag_name VARCHAR(100) NOT NULL,

    PRIMARY KEY (tag_id),
    UNIQUE KEY uk_tag_name (tag_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS iw_content_tag (
    content_id BIGINT NOT NULL,
    tag_id     BIGINT NOT NULL,

    PRIMARY KEY (content_id, tag_id),
    KEY idx_ct_tag (tag_id),

    CONSTRAINT fk_ct_content FOREIGN KEY (content_id) REFERENCES iw_content (content_id) ON DELETE CASCADE,
    CONSTRAINT fk_ct_tag     FOREIGN KEY (tag_id)     REFERENCES iw_tag (tag_id)     ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 7. 관리자 계정 (BCrypt 해시)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_admin (
    admin_id      BIGINT       NOT NULL AUTO_INCREMENT,

    login_id      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    admin_name    VARCHAR(100) NOT NULL,

    role          VARCHAR(20)  NOT NULL DEFAULT 'ADMIN' COMMENT 'ADMIN | EDITOR',
    is_active     TINYINT      NOT NULL DEFAULT 1,

    fail_count    INT          NOT NULL DEFAULT 0,
    locked_until  DATETIME     NULL,
    last_login_at DATETIME     NULL,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (admin_id),
    UNIQUE KEY uk_admin_login (login_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 8. 관리자 작업 로그
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_admin_log (
    log_id      BIGINT        NOT NULL AUTO_INCREMENT,

    admin_id    BIGINT        NOT NULL,
    action_type VARCHAR(30)   NOT NULL COMMENT 'LOGIN | LOGOUT | CREATE | UPDATE | DELETE',
    target_type VARCHAR(30)   NULL COMMENT 'CONTENT | CATEGORY | ADMIN',
    target_id   BIGINT        NULL,

    description VARCHAR(1000) NULL,
    ip_address  VARCHAR(45)   NULL,

    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (log_id),
    KEY idx_admin_log_date (created_at),
    KEY idx_admin_log_admin (admin_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 9. 콘텐츠 변경 이력
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_content_history (
    history_id BIGINT      NOT NULL AUTO_INCREMENT,

    content_id BIGINT      NOT NULL,
    admin_id   BIGINT      NOT NULL,

    change_type VARCHAR(30) NOT NULL COMMENT 'CREATE | UPDATE | DELETE | PUBLISH | STATUS',
    old_title   VARCHAR(300) NULL,
    new_title   VARCHAR(300) NULL,

    old_body    LONGTEXT    NULL,
    new_body    LONGTEXT    NULL,

    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (history_id),
    KEY idx_history_content (content_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 10. 사이트 설정
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_site_config (
    config_key   VARCHAR(100) NOT NULL,
    config_value TEXT         NULL,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- 11. 콘텐츠 조회 중복 방지 (세션/쿠키 보조용 — IP+콘텐츠 일 단위)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_content_view (
    content_id BIGINT      NOT NULL,
    viewer_key VARCHAR(80) NOT NULL COMMENT 'IP + User-Agent 해시',
    viewed_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (content_id, viewer_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
