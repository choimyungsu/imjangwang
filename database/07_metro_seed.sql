-- =====================================================================
--  임장왕 (salzip.kr) — 07. 전철노선 시드 데이터
--  실행 : mysql -u USER -p DBNAME < 07_metro_seed.sql
--
--  1호선급 데이터: 대장홍대선 (D01~D08, 8개 역)
--  기존 화면(홈/뉴스/시세)은 건드리지 않습니다.
--  재실행해도 안전하도록 line_code 기준으로 먼저 삭제 후 입력합니다.
-- =====================================================================

SET NAMES utf8mb4;

-- 기존 대장홍대선이 있으면 하위 데이터까지 함께 삭제 (FK CASCADE)
DELETE FROM iw_metro_line WHERE line_code = 'daegang-hongdae';

-- ---------------------------------------------------------------------
-- 노선
-- ---------------------------------------------------------------------
INSERT INTO iw_metro_line
  (line_code, line_name, short_name, badge, color, color_dark, description,
   stub_d_lat, stub_d_lng, dir_label_forward, dir_label_backward,
   future_label, future_anchor, sort_order, is_active)
VALUES
  ('daegang-hongdae', '대장홍대선 (대장지구~홍대입구)', '대장홍대선', '대', '#0E7490', '#0b5563',
   '부천 대장지구에서 서울 홍대입구를 잇는 노선. 5·9호선 및 2호선·공항철도·경의중앙선과 환승.',
   -0.004200, -0.003800, '하행 · 홍대입구행', '상행 · 대장지구행',
   '대장지구 북측 · 장래연장', 'first', 10, 1);

SET @line_id = LAST_INSERT_ID();

-- ---------------------------------------------------------------------
-- 역 (sort_order 순서대로)
-- ---------------------------------------------------------------------
INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D01', '대장지구', 'D01 대장지구', 37.545200, 126.784800, 0, 0, '부천시 오정구 대장동 · 대장지구 중심(사업지구 시점)', '-left-18 top-1', 0);
SET @st_D01 = LAST_INSERT_ID();
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D01, '부천 대장지구(택지지구)', '#0E7490', 0);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D02', '오정', 'D02 오정', 37.533000, 126.796500, 0, 0, '부천시 오정구 오정동 · 오정구청 인근', '-left-14 -top-2', 1);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D03', '신월', 'D03 신월', 37.533800, 126.834200, 0, 0, '서울 양천구 신월동 · 신월사거리 일대', '-left-14 -top-2', 2);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D04', '화곡', 'D04 화곡', 37.541600, 126.840300, 1, 0, '서울 강서구 화곡동 · 5호선 화곡역 환승', 'left-7 -top-2', 3);
SET @st_D04 = LAST_INSERT_ID();
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D04, '5호선 화곡역', '#996CAC', 0);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D05', '등촌', 'D05 등촌', 37.550800, 126.863800, 1, 0, '서울 강서구 등촌동 · 9호선 등촌역 환승', 'left-7 top-2', 4);
SET @st_D05 = LAST_INSERT_ID();
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D05, '9호선 등촌역', '#B8860B', 0);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D06', '염창', 'D06 염창', 37.547000, 126.874800, 1, 0, '서울 강서구 염창동 · 9호선 염창역 환승', 'left-7 top-2', 5);
SET @st_D06 = LAST_INSERT_ID();
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D06, '9호선 염창역', '#B8860B', 0);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D07', '당산', 'D07 당산', 37.534400, 126.902500, 1, 0, '서울 영등포구 당산동 · 2·9호선 당산역 환승', '-left-16 top-2', 6);
SET @st_D07 = LAST_INSERT_ID();
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D07, '2·9호선 당산역', '#2b7a3d', 0);

INSERT INTO iw_metro_station
  (line_id, station_code, station_name, display_name, lat, lng,
   is_transfer, is_future, area_desc, label_offset, sort_order)
VALUES (@line_id, 'D08', '홍대입구', 'D08 홍대입구', 37.557200, 126.925000, 1, 0, '서울 마포구 동교동 · 홍대입구역(2호선·공항철도·경의중앙선) 종점', 'left-7 -top-2', 7);
SET @st_D08 = LAST_INSERT_ID();
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D08, '2호선·공항철도·경의중앙선', '#2b7a3d', 0);
INSERT INTO iw_metro_transfer (station_id, transfer_name, transfer_color, sort_order)
VALUES (@st_D08, '종점', '#0E7490', 1);

-- ---------------------------------------------------------------------
-- 구간 곡선 제어점 (segment_index = 앞 역의 sort_order)
-- ---------------------------------------------------------------------
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 0, 0, 37.539100, 126.790600);
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 1, 0, 37.533400, 126.815400);
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 2, 0, 37.537700, 126.837300);
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 3, 0, 37.546200, 126.852100);
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 4, 0, 37.548900, 126.869300);
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 5, 0, 37.540700, 126.888700);
INSERT INTO iw_metro_path_point (line_id, segment_index, point_index, lat, lng)
VALUES (@line_id, 6, 0, 37.545800, 126.913800);

-- ---------------------------------------------------------------------
-- 장래 연장 점선 (기점 기준 상대 오프셋)
-- ---------------------------------------------------------------------
INSERT INTO iw_metro_future_point (line_id, point_index, d_lat, d_lng)
VALUES (@line_id, 0, 0.000000, 0.000000);
INSERT INTO iw_metro_future_point (line_id, point_index, d_lat, d_lng)
VALUES (@line_id, 1, 0.007500, 0.001200);
INSERT INTO iw_metro_future_point (line_id, point_index, d_lat, d_lng)
VALUES (@line_id, 2, 0.014800, 0.003000);

-- 확인
-- SELECT l.line_name, COUNT(DISTINCT s.station_id) AS stations
--   FROM iw_metro_line l LEFT JOIN iw_metro_station s ON s.line_id = l.line_id
--  WHERE l.is_deleted = 0 GROUP BY l.line_id;
