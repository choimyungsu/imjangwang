-- =====================================================================
--  임장왕 (salzip.kr) — 11. 도로에 속하지 않는 "독립 지점" 허용
--  DBMS : MySQL 5.7+ / MySQL 8.x / MariaDB 10.x
--  실행 : mysql -u USER -p DBNAME < 11_road_standalone_site.sql
--
--  ※ 10_road_schema.sql 을 먼저 실행한 뒤에 실행하세요.
--    (운영 중인 DB 에 그대로 적용해도 안전합니다 — 데이터는 그대로 남습니다)
--
--  [왜 필요한가]
--    지금까지 사진 지점(iw_road_site)은 반드시 도로 1개에 속해야 했습니다.
--      iw_road_site.road_id  → NOT NULL + FK(iw_road)
--      iw_road_photo.road_id → NOT NULL + FK(iw_road)
--    그래서 "도로와 연관이 없는 지점"은 저장 자체가 불가능했습니다.
--
--    이제 road_id 를 NULL 허용으로 바꿔,
--    도로에 붙지 않은 지점(독립 지점)을 저장하고
--    그 지점에도 도로 지점과 똑같이 사진을 올릴 수 있게 합니다.
--
--  [동작 규칙]
--    · road_id 가 값이 있으면  → 기존과 동일 (그 도로의 사진 지점)
--    · road_id 가 NULL 이면    → 독립 지점 (어느 도로에도 속하지 않음)
--    · 기존 데이터는 전혀 바뀌지 않습니다 (NOT NULL → NULL 은 제약 완화)
--    · FK(fk_road_site_road / fk_road_photo_road) 는 그대로 두어도 무방합니다.
--      (NULL 은 FK 검사 대상이 아니므로 CASCADE 도 영향 없음)
-- =====================================================================

SET NAMES utf8mb4;

-- S1. 사진 지점 — 도로에 속하지 않을 수 있게 (road_id NULL 허용)
ALTER TABLE iw_road_site MODIFY COLUMN road_id BIGINT NULL;

-- S2. 사진 — 독립 지점의 사진도 road_id NULL 로 저장
ALTER TABLE iw_road_photo MODIFY COLUMN road_id BIGINT NULL;
