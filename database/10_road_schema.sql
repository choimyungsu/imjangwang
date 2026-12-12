-- =====================================================================
--  임장왕 (salzip.kr) — 10. 도로(공사 노선) 스키마
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  테이블 접두사 : iw_road_
--  실행 : mysql -u USER -p DBNAME < 10_road_schema.sql
--
--  ※ 기존 테이블은 건드리지 않고 테이블만 추가합니다.
--    도로보기(/road) 화면 + 관리자(/admin/road) 전용 영역입니다.
--
--  [설계 요약]
--    iw_road        도로 1개 (도로명·공사기간·접속도로·색·정렬·공개여부)
--    iw_road_point  지도에서 그린 도로 선형 좌표 (point_index 순서)
--    iw_road_site   지정 위치 (사진이 매핑되는 지점, 접속도로·위치설명 포함)
--    iw_road_photo  위치별 사진 (기간대 period_label 별로 여러 장)
--
--  [인덱스 길이 주의]
--    Cafe24 MariaDB 10.1 은 InnoDB ROW_FORMAT=COMPACT / large_prefix OFF 인
--    경우가 많아 인덱스 키 최대 길이가 767 바이트입니다.
--    utf8mb4 는 문자당 4 바이트이므로 인덱스 대상 컬럼은 VARCHAR(190) 이하로
--    유지합니다.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- R1. 도로(공사 노선)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_road (
    road_id        BIGINT       NOT NULL AUTO_INCREMENT,

    -- 화면/URL 식별자. 영문 소문자·숫자·하이픈 권장 (예: daejang-3-2)
    road_code      VARCHAR(60)  NOT NULL COMMENT '도로 식별자 (유니크)',
    road_name      VARCHAR(120) NOT NULL COMMENT '도로명 (예: 대장지구 3-2호선)',
    short_name     VARCHAR(60)  NOT NULL COMMENT '지도·목록 짧은 이름',

    color          VARCHAR(9)   NOT NULL DEFAULT '#1D4ED8' COMMENT '도로 선 색',
    color_dark     VARCHAR(9)   NULL COMMENT '테두리용 진한 색 (없으면 color 사용)',

    description    VARCHAR(300) NULL COMMENT '설명 (관리자 메모 겸용)',

    -- 공사기간 (미정이면 NULL)
    work_start     DATE         NULL COMMENT '공사 시작일',
    work_end       DATE         NULL COMMENT '공사 종료일',
    work_period    VARCHAR(60)  NULL COMMENT '공사기간 표기 (예: 2026.01 ~ 2026.12, 미정)',

    -- 접속도로 / 발주처
    connect_road   VARCHAR(200) NULL COMMENT '접속도로 (예: 국도 39호선, 봉오대로)',
    contractor     VARCHAR(120) NULL COMMENT '시행사·발주처',

    sort_order     INT          NOT NULL DEFAULT 0 COMMENT '목록 정렬 (작을수록 위)',
    is_active      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=공개',
    is_deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '1=삭제(소프트)',

    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NULL,

    PRIMARY KEY (road_id),
    UNIQUE KEY uk_road_code (road_code),
    KEY idx_road_order (is_deleted, is_active, sort_order, road_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- R2. 도로 선형 좌표
--   지도에서 클릭해 그린 점들을 point_index 순서대로 저장합니다.
--   (전철노선의 역과 달리 "지점 이름"이 없는 순수 선형입니다)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_road_point (
    point_id      BIGINT       NOT NULL AUTO_INCREMENT,
    road_id       BIGINT       NOT NULL,

    point_index   INT          NOT NULL DEFAULT 0 COMMENT '선형 순서 (0부터)',

    lat           DECIMAL(9,6) NOT NULL,
    lng           DECIMAL(9,6) NOT NULL,

    PRIMARY KEY (point_id),
    KEY idx_road_point_road (road_id, point_index, point_id),
    CONSTRAINT fk_road_point_road
        FOREIGN KEY (road_id) REFERENCES iw_road (road_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- R3. 지정 위치 (사진 매핑 지점)
--   도로 위(또는 주변)의 지점. 이 지점마다 사진을 여러 장 붙입니다.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_road_site (
    site_id       BIGINT       NOT NULL AUTO_INCREMENT,
    road_id       BIGINT       NOT NULL,

    site_code     VARCHAR(16)  NOT NULL COMMENT '지점 번호 (예: P01)',
    site_name     VARCHAR(80)  NOT NULL COMMENT '지점 이름 (예: 대장교 남측)',

    lat           DECIMAL(9,6) NOT NULL,
    lng           DECIMAL(9,6) NOT NULL,

    address       VARCHAR(200) NULL COMMENT '위치 설명 (예: 부천시 오정구 대장동 123)',
    connect_road  VARCHAR(200) NULL COMMENT '이 지점의 접속도로',

    sort_order    INT          NOT NULL DEFAULT 0,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (site_id),
    KEY idx_road_site_road (road_id, sort_order, site_id),
    CONSTRAINT fk_road_site_road
        FOREIGN KEY (road_id) REFERENCES iw_road (road_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- R4. 위치별 사진
--   period_label = 기간대 (예: 2026-01, 2026 상반기, 1단계).
--   같은 지점·같은 기간대에 여러 장을 넣을 수 있습니다.
--   실제 파일은 업로드 폴더(upload.base.dir)에 저장되고 경로만 기록합니다.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_road_photo (
    photo_id      BIGINT       NOT NULL AUTO_INCREMENT,
    road_id       BIGINT       NOT NULL,
    site_id       BIGINT       NOT NULL,

    period_label  VARCHAR(40)  NOT NULL DEFAULT '' COMMENT '기간대 (예: 2026-01)',
    taken_at      DATE         NULL COMMENT '촬영일 (모르면 NULL)',

    caption       VARCHAR(200) NULL COMMENT '사진 설명',

    file_path     VARCHAR(500) NOT NULL COMMENT '업로드 폴더 기준 상대경로',
    original_name VARCHAR(255) NOT NULL,
    mime_type     VARCHAR(100) NULL,
    file_size     BIGINT       NOT NULL DEFAULT 0,

    sort_order    INT          NOT NULL DEFAULT 0,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (photo_id),
    KEY idx_road_photo_site (site_id, period_label, sort_order, photo_id),
    KEY idx_road_photo_road (road_id, period_label, photo_id),
    CONSTRAINT fk_road_photo_site
        FOREIGN KEY (site_id) REFERENCES iw_road_site (site_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_road_photo_road
        FOREIGN KEY (road_id) REFERENCES iw_road (road_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
