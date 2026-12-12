-- =====================================================================
--  임장왕 (salzip.kr) — 08. 전철노선 분기(운행 계통) 스키마
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  실행 : mysql -u USER -p DBNAME < 08_metro_branch.sql
--
--  ※ 06_metro_schema.sql 을 먼저 실행한 뒤에 실행하세요.
--    기존 테이블은 ALTER 하지 않고 아래 3개 테이블만 "추가"합니다.
--    (운영 중인 DB 에 그대로 적용해도 안전합니다)
--
--  [왜 필요한가]
--    GTX-D 처럼  Y자  노선은 역 목록이 하나의 직선이 아닙니다.
--      인천공항 ─┐
--                ├─ (공통 구간) ─ 삼성 ─┐
--      김포      ─┘                      ├─ (분기 A)
--                                        └─ (분기 B)
--    그래서 "노선 1개" 안에 여러 개의 "운행 계통(route)" 을 둡니다.
--    역(iw_metro_station)은 노선에 한 번만 등록하고,
--    계통마다 어떤 역을 어떤 순서로 지나는지만 따로 저장합니다.
--
--  [설계 요약]
--    iw_metro_route         운행 계통 1개 (노선 안의 갈래)
--    iw_metro_route_station 계통이 지나는 역 순서 (역은 중복 저장하지 않음)
--    iw_metro_route_path    계통의 구간 곡선 제어점 (선택)
--
--  [하위 호환]
--    계통을 하나도 등록하지 않으면 지금까지처럼
--    iw_metro_station 의 sort_order 순서 = 단일 직선 노선으로 그립니다.
--    즉 08 스키마를 실행해도 기존 대장홍대선 화면은 그대로 동작합니다.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- B1. 운행 계통 (분기)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_route (
    route_id      BIGINT       NOT NULL AUTO_INCREMENT,
    line_id       BIGINT       NOT NULL,

    -- 관리자 화면에서 쓰는 짧은 식별자 (예: gtxd-a, gtxd-b)
    route_code    VARCHAR(40)  NOT NULL,
    -- 탭·전광판에 보이는 이름 (예: 인천공항~분기A)
    route_name    VARCHAR(120) NOT NULL,

    -- 계통별 배지를 따로 쓰고 싶을 때 (비우면 노선 배지 사용)
    badge         VARCHAR(4)   NULL,

    sort_order    INT          NOT NULL DEFAULT 0,
    is_primary    TINYINT      NOT NULL DEFAULT 0 COMMENT '1=대표 계통(탭 기본 선택)',

    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (route_id),
    UNIQUE KEY uk_metro_route_code (line_id, route_code),
    KEY idx_metro_route_line (line_id, sort_order, route_id),
    CONSTRAINT fk_metro_route_line
        FOREIGN KEY (line_id) REFERENCES iw_metro_line (line_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- B2. 계통이 지나는 역 순서
--   같은 역을 여러 계통이 지날 수 있습니다 (분기 합류역).
--   sort_order 가 곧 그 계통 안에서의 역 순서입니다.
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_route_station (
    route_station_id BIGINT NOT NULL AUTO_INCREMENT,
    route_id         BIGINT NOT NULL,
    station_id       BIGINT NOT NULL,

    sort_order       INT    NOT NULL DEFAULT 0 COMMENT '계통 안에서의 역 순서 (0부터)',

    PRIMARY KEY (route_station_id),
    KEY idx_metro_rs_order (route_id, sort_order, route_station_id),
    KEY idx_metro_rs_station (station_id),
    CONSTRAINT fk_metro_rs_route
        FOREIGN KEY (route_id) REFERENCES iw_metro_route (route_id)
        ON DELETE CASCADE,
    CONSTRAINT fk_metro_rs_station
        FOREIGN KEY (station_id) REFERENCES iw_metro_station (station_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- B3. 계통 구간 곡선 제어점 (선택)
--   등록하지 않으면 역 좌표만으로 부드러운 곡선을 만듭니다.
--   segment_index = 그 계통의 i번째 역 ~ i+1번째 역 구간
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_metro_route_path (
    point_id      BIGINT       NOT NULL AUTO_INCREMENT,
    route_id      BIGINT       NOT NULL,

    segment_index INT          NOT NULL DEFAULT 0,
    point_index   INT          NOT NULL DEFAULT 0,

    lat           DECIMAL(9,6) NOT NULL,
    lng           DECIMAL(9,6) NOT NULL,

    PRIMARY KEY (point_id),
    KEY idx_metro_rp_order (route_id, segment_index, point_index, point_id),
    CONSTRAINT fk_metro_rp_route
        FOREIGN KEY (route_id) REFERENCES iw_metro_route (route_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
