-- =====================================================================
--  임장왕 (salzip.kr) — 06. 전철노선(지하철 노선도) 스키마
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  테이블 접두사 : iw_metro_
--  실행 : mysql -u USER -p DBNAME < 06_metro_schema.sql
--
--  ※ 기존 테이블(iw_category, iw_content, iw_apt_* 등)은 건드리지 않고
--    테이블만 추가합니다. 전철노선보기(/network) 화면 전용 영역입니다.
--
--  [설계 요약]
--    iw_metro_line          노선 1개 (이름·색·배지·정렬·공개여부)
--    iw_metro_station       노선에 속한 역 (순서 = sort_order)
--    iw_metro_transfer      역의 환승 정보 (한 역에 여러 개)
--    iw_metro_path_point    역과 역 사이 곡선 제어점 (구간별)
--    iw_metro_future_point  노선 연장(점선) 방향 오프셋
--
--  [인덱스 길이 주의]
--    Cafe24 MariaDB 10.1 은 InnoDB ROW_FORMAT=COMPACT / large_prefix OFF 인
--    경우가 많아 인덱스 키 최대 길이가 767 바이트입니다.
--    utf8mb4 는 문자당 4 바이트이므로 인덱스 대상 컬럼은 VARCHAR(190) 이하로
--    유지합니다. (line_code VARCHAR(60) = 240B, station_code VARCHAR(16) = 64B)
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- M1. 노선
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_line (
    line_id            BIGINT       NOT NULL AUTO_INCREMENT,

    -- 화면/URL 식별자. 영문 소문자·숫자·하이픈 권장 (예: daegang-hongdae)
    line_code          VARCHAR(60)  NOT NULL COMMENT '노선 식별자 (유니크)',
    line_name          VARCHAR(120) NOT NULL COMMENT '정식 명칭 (예: 대장홍대선)',
    short_name         VARCHAR(60)  NOT NULL COMMENT '탭·전광판 짧은 이름',
    badge              VARCHAR(4)   NOT NULL DEFAULT '노' COMMENT '원형 배지 글자 1~2자',
    color              VARCHAR(9)   NOT NULL DEFAULT '#0E7490' COMMENT '노선 대표색',
    color_dark         VARCHAR(9)   NULL COMMENT '테두리용 진한 색 (없으면 color 사용)',

    description        VARCHAR(300) NULL COMMENT '노선 설명 (관리자 메모 겸용)',

    -- 기점/종점 바깥으로 뻗는 짧은 선(스텁) 오프셋
    stub_d_lat         DECIMAL(9,6) NOT NULL DEFAULT 0,
    stub_d_lng         DECIMAL(9,6) NOT NULL DEFAULT 0,

    -- 방향 표기 (1 = 정방향, -1 = 역방향)
    dir_label_forward  VARCHAR(60)  NULL COMMENT '예: 하행 · 홍대입구행',
    dir_label_backward VARCHAR(60)  NULL COMMENT '예: 상행 · 대장지구행',

    -- 장래 연장 점선
    future_label       VARCHAR(80)  NULL,
    future_anchor      VARCHAR(10)  NOT NULL DEFAULT 'first' COMMENT 'first | last',

    sort_order         INT          NOT NULL DEFAULT 0 COMMENT '목록 정렬 (작을수록 위)',
    is_active          TINYINT      NOT NULL DEFAULT 1 COMMENT '1=공개',
    is_deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '1=삭제(소프트)',

    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         DATETIME     NULL,

    PRIMARY KEY (line_id),
    UNIQUE KEY uk_metro_line_code (line_code),
    KEY idx_metro_line_order (is_deleted, is_active, sort_order, line_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- M2. 역
--   한 노선의 역을 sort_order 순서대로 나열합니다.
--   앞뒤 역을 잇는 구간(i → i+1)의 곡선 제어점은 iw_metro_path_point 에
--   segment_index = i 로 저장합니다.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_station (
    station_id    BIGINT       NOT NULL AUTO_INCREMENT,
    line_id       BIGINT       NOT NULL,

    station_code  VARCHAR(16)  NOT NULL COMMENT '역 번호 (예: D01)',
    station_name  VARCHAR(80)  NOT NULL COMMENT '역 이름 (예: 대장지구)',
    display_name  VARCHAR(110) NULL COMMENT '표시명 (없으면 "코드 이름")',

    lat           DECIMAL(9,6) NOT NULL,
    lng           DECIMAL(9,6) NOT NULL,

    is_transfer   TINYINT      NOT NULL DEFAULT 0 COMMENT '1=환승역',
    is_future     TINYINT      NOT NULL DEFAULT 0 COMMENT '1=예정역',
    area_desc     VARCHAR(200) NULL COMMENT '위치 설명 (예: 부천시 오정구 대장동)',
    label_offset  VARCHAR(40)  NULL COMMENT '역명 라벨 위치 클래스 (예: left-7 -top-2)',

    sort_order    INT          NOT NULL DEFAULT 0 COMMENT '역 순서 (0부터)',

    PRIMARY KEY (station_id),
    KEY idx_metro_station_line (line_id, sort_order, station_id),
    CONSTRAINT fk_metro_station_line
        FOREIGN KEY (line_id) REFERENCES iw_metro_line (line_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- M3. 환승 정보
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_transfer (
    transfer_id    BIGINT       NOT NULL AUTO_INCREMENT,
    station_id     BIGINT       NOT NULL,

    transfer_name  VARCHAR(80)  NOT NULL COMMENT '예: 5호선 화곡역',
    transfer_color VARCHAR(9)   NULL COMMENT '환승 노선 색',
    sort_order     INT          NOT NULL DEFAULT 0,

    PRIMARY KEY (transfer_id),
    KEY idx_metro_transfer_station (station_id, sort_order, transfer_id),
    CONSTRAINT fk_metro_transfer_station
        FOREIGN KEY (station_id) REFERENCES iw_metro_station (station_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- M4. 구간 곡선 제어점
--   segment_index = i  → i번째 역과 i+1번째 역 사이 구간
--   point_index   = 구간 안에서의 순서
--   좌표는 절대 위경도입니다. (화면에서 상대좌표로 변환해 사용)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_path_point (
    point_id      BIGINT       NOT NULL AUTO_INCREMENT,
    line_id       BIGINT       NOT NULL,

    segment_index INT          NOT NULL DEFAULT 0,
    point_index   INT          NOT NULL DEFAULT 0,

    lat           DECIMAL(9,6) NOT NULL,
    lng           DECIMAL(9,6) NOT NULL,

    PRIMARY KEY (point_id),
    KEY idx_metro_path_line (line_id, segment_index, point_index, point_id),
    CONSTRAINT fk_metro_path_line
        FOREIGN KEY (line_id) REFERENCES iw_metro_line (line_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- M5. 장래 연장 점선 좌표 (기점/종점 기준 상대 오프셋)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_future_point (
    point_id    BIGINT       NOT NULL AUTO_INCREMENT,
    line_id     BIGINT       NOT NULL,

    point_index INT          NOT NULL DEFAULT 0,
    d_lat       DECIMAL(9,6) NOT NULL,
    d_lng       DECIMAL(9,6) NOT NULL,

    PRIMARY KEY (point_id),
    KEY idx_metro_future_line (line_id, point_index, point_id),
    CONSTRAINT fk_metro_future_line
        FOREIGN KEY (line_id) REFERENCES iw_metro_line (line_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
