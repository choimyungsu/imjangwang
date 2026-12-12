-- =====================================================================
--  임장왕 (salzip.kr) — 09. GTX-D Y자 분기 노선 예시 데이터
--  실행 : mysql -u USER -p DBNAME < 09_metro_gtxd_demo.sql
--
--  ※ 06(기본) → 08(분기) 스키마를 먼저 실행해야 합니다.
--
--  [구조]
--    인천공항 ─┐
--              ├─ 김포공항 ─ 부천종합운동장 ─ 여의도 ─ 용산 ─ 삼성 ─┬─ 잠실
--    (김포발) ─┘                                                    └─ 수서
--
--  계통 a : 인천공항 → 잠실
--  계통 b : 김포공항 → 수서   (김포공항에서 합류, 삼성에서 분기)
-- =====================================================================

SET NAMES utf8mb4;

DELETE FROM iw_metro_line WHERE line_code = 'gtx-d';

INSERT INTO iw_metro_line
  (line_code, line_name, short_name, badge, color, color_dark, description,
   stub_d_lat, stub_d_lng, dir_label_forward, dir_label_backward,
   future_label, future_anchor, sort_order, is_active)
VALUES
  ('gtx-d', 'GTX-D (인천공항·김포~삼성 분기)', 'GTX-D', 'D', '#1E3A8A', '#172554',
   '인천공항과 김포공항에서 출발해 김포공항에서 합류하고, 삼성역에서 잠실·수서 방향으로 다시 갈라지는 Y자 노선 예시.',
   0, 0, '하행 · 잠실/수서 방향', '상행 · 인천공항/김포 방향',
   NULL, 'last', 20, 1);
SET @line_id = LAST_INSERT_ID();

-- 역 (순서 = sort_order). 계통은 아래 역코드로 연결합니다.
INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng, is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES
  (@line_id, 'G01', '인천공항', 'G01 인천공항', 37.447500, 126.452300, 1, 0, '인천 중구 · 공항철도·인천공항 자기부상철도', '-left-16 -top-2', 0),
  (@line_id, 'G02', '김포공항', 'G02 김포공항', 37.558600, 126.794400, 1, 0, '서울 강서구 · 5·9호선·공항철도·김포골드라인 (합류)', 'left-7 -top-2', 1),
  (@line_id, 'G03', '부천종합운동장', 'G03 부천종합운동장', 37.505700, 126.782000, 1, 0, '경기 부천시 · 7호선 환승', '-left-16 top-2', 2),
  (@line_id, 'G04', '여의도', 'G04 여의도', 37.521500, 126.924500, 1, 0, '서울 영등포구 · 5·9호선 환승', 'left-7 -top-2', 3),
  (@line_id, 'G05', '용산', 'G05 용산', 37.529900, 126.964700, 1, 0, '서울 용산구 · 1호선·경의중앙선 환승', 'left-7 top-2', 4),
  (@line_id, 'G06', '삼성', 'G06 삼성', 37.508800, 127.063100, 1, 0, '서울 강남구 · 2호선 환승 (분기점)', '-left-16 -top-2', 5),
  (@line_id, 'G07', '잠실', 'G07 잠실', 37.513300, 127.100100, 1, 0, '서울 송파구 · 2·8호선 환승', 'left-7 -top-2', 6),
  (@line_id, 'G08', '수서', 'G08 수서', 37.487400, 127.101200, 1, 0, '서울 강남구 · 3호선·수인분당선·SRT', 'left-7 top-2', 7);

-- 환승 정보
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '공항철도', '#0090D2', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G01';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '5호선', '#996CAC', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G02';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '9호선', '#B8860B', 1 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G02';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '7호선', '#747F00', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G03';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '5호선', '#996CAC', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G04';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '2호선', '#2b7a3d', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G06';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '2호선', '#2b7a3d', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G07';
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
SELECT station_id, '3호선', '#EF7C1C', 0 FROM iw_metro_station WHERE line_id = @line_id AND station_code = 'G08';

-- ---------------------------------------------------------------
-- 운행 계통 (분기)
-- ---------------------------------------------------------------
INSERT INTO iw_metro_route (line_id, route_code, route_name, badge, sort_order, is_primary)
VALUES (@line_id, 'a', '인천공항~잠실', 'A', 0, 1);
SET @route_a = LAST_INSERT_ID();

INSERT INTO iw_metro_route (line_id, route_code, route_name, badge, sort_order, is_primary)
VALUES (@line_id, 'b', '김포~수서', 'B', 1, 0);
SET @route_b = LAST_INSERT_ID();

-- 계통 a : 인천공항 → 김포공항 → 부천종합운동장 → 여의도 → 용산 → 삼성 → 잠실
INSERT INTO iw_metro_route_station (route_id, station_id, sort_order)
SELECT @route_a, station_id,
       CASE station_code
         WHEN 'G01' THEN 0 WHEN 'G02' THEN 1 WHEN 'G03' THEN 2 WHEN 'G04' THEN 3
         WHEN 'G05' THEN 4 WHEN 'G06' THEN 5 WHEN 'G07' THEN 6
       END
FROM iw_metro_station
WHERE line_id = @line_id AND station_code IN ('G01','G02','G03','G04','G05','G06','G07');

-- 계통 b : 김포공항 → 부천종합운동장 → 여의도 → 용산 → 삼성 → 수서
INSERT INTO iw_metro_route_station (route_id, station_id, sort_order)
SELECT @route_b, station_id,
       CASE station_code
         WHEN 'G02' THEN 0 WHEN 'G03' THEN 1 WHEN 'G04' THEN 2
         WHEN 'G05' THEN 3 WHEN 'G06' THEN 4 WHEN 'G08' THEN 5
       END
FROM iw_metro_station
WHERE line_id = @line_id AND station_code IN ('G02','G03','G04','G05','G06','G08');
