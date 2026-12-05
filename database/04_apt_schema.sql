-- =====================================================================
--  임장왕 (salzip.kr) — 04. 아파트 시세 모니터링 스키마
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  테이블 접두사 : iw_apt_
--  실행 : mysql -u USER -p DBNAME < 04_apt_schema.sql
--
--  ※ 기존 12개 테이블(iw_category 등)은 건드리지 않고 테이블만 추가합니다.
--    시세 메뉴는 기존 콘텐츠(/news, /category, /content)와 완전히 분리된
--    별도 영역으로 동작하므로 기존 화면에는 영향이 없습니다.
--
--  [인덱스 길이 주의]
--    Cafe24 MariaDB 10.1 은 InnoDB ROW_FORMAT=COMPACT / large_prefix OFF 인
--    경우가 많아 인덱스 키 최대 길이가 767 바이트입니다.
--    utf8mb4 는 문자당 4 바이트이므로 767 / 4 = 191 문자까지 인덱스에 사용할 수 있습니다.
--    (1017/1071/1709 "Specified key was too long" 오류의 원인)
--    → 인덱스에 들어가는 컬럼은 VARCHAR(190) 이하로 유지하세요.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- A1. 아파트 단지
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_apt_complex (
    complex_id     BIGINT       NOT NULL AUTO_INCREMENT,

    -- 인덱스 키 767B 제한(utf8mb4 4B/문자) → 190자 이하 유지
    --   complex_name 180자 = 720B (단독 인덱스) / complex_slug 160자 = 640B (유니크)
    complex_name   VARCHAR(180) NOT NULL COMMENT '단지명',
    complex_slug   VARCHAR(160) NOT NULL COMMENT 'URL 식별자',

    region_sido    VARCHAR(50)  NOT NULL DEFAULT '인천광역시',
    region_sigungu VARCHAR(50)  NOT NULL DEFAULT '검단구',
    dong           VARCHAR(60)  NULL COMMENT '법정동',
    address        VARCHAR(250) NULL COMMENT '도로명 주소',

    built_year     INT          NULL COMMENT '사용승인 연도',
    households     INT          NULL COMMENT '총 세대수',
    building_count INT          NULL COMMENT '동 수',
    max_floor      INT          NULL COMMENT '최고 층수',
    builder        VARCHAR(100) NULL COMMENT '시공사',

    lat            DECIMAL(10,7) NULL,
    lng            DECIMAL(10,7) NULL,

    is_active      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=노출, 0=숨김',
    is_deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '소프트 삭제',

    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (complex_id),
    UNIQUE KEY uk_apt_complex_slug (complex_slug),
    KEY idx_apt_complex_region (region_sigungu, is_active, is_deleted),
    KEY idx_apt_complex_name (complex_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------
-- A2. 실거래 (매매 / 전세 / 월세를 한 테이블에서 구분)
--     trade_type : TRADE(매매) | JEONSE(전세) | MONTHLY(월세)
--     price      : 매매가 / 전세 보증금 / 월세 보증금 (단위: 만원)
--     monthly_fee: 월세 (단위: 만원, 매매·전세는 0)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iw_apt_trade (
    trade_id    BIGINT       NOT NULL AUTO_INCREMENT,
    complex_id  BIGINT       NOT NULL,

    trade_type  VARCHAR(10)  NOT NULL DEFAULT 'TRADE',
    deal_date   DATE         NOT NULL COMMENT '계약일',
    deal_year   INT          NOT NULL,
    deal_month  INT          NOT NULL,

    price       INT          NOT NULL DEFAULT 0 COMMENT '만원 단위',
    monthly_fee INT          NOT NULL DEFAULT 0 COMMENT '만원 단위 (월세)',

    area_m2     DECIMAL(7,2) NOT NULL COMMENT '전용면적 ㎡',
    floor       INT          NULL COMMENT '층',

    is_canceled TINYINT      NOT NULL DEFAULT 0 COMMENT '1=해제된 거래',
    source      VARCHAR(80)  NULL COMMENT '출처 표기',

    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (trade_id),
    KEY idx_apt_trade_complex (complex_id, trade_type, deal_date),
    KEY idx_apt_trade_month (complex_id, trade_type, deal_year, deal_month),
    KEY idx_apt_trade_recent (trade_type, deal_date, is_canceled),
    CONSTRAINT fk_apt_trade_complex
        FOREIGN KEY (complex_id) REFERENCES iw_apt_complex (complex_id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
