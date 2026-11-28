-- =====================================================================
--  임장왕 (salzip.kr) — 02. 초기 데이터
--  실행 : mysql -u USER -p DBNAME < 02_initial_data.sql
--
--  ▸ 카테고리 ID 는 고정하지 않고 슬러그로 다시 조회해 사용합니다.
--  ▸ 관리자 계정의 비밀번호는 BCrypt 해시입니다.
--      초기 비밀번호 : Imjangwang!2026  (최초 로그인 후 즉시 변경하세요)
--      해시 변경 방법 : tools/ResetAdminPassword.java 참고
--  ▸ 썸네일은 /assets/images/ 아래의 자체 제작 SVG 를 사용합니다.
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 0. 기존 데이터 정리 (재실행 대비)
-- ---------------------------------------------------------------------
DELETE FROM iw_content_tag;
DELETE FROM iw_content_link;
DELETE FROM iw_content_file;
DELETE FROM iw_content_history;
DELETE FROM iw_content_category;
DELETE FROM iw_content;
DELETE FROM iw_tag;
DELETE FROM iw_category;
DELETE FROM iw_admin_log;
DELETE FROM iw_admin;
DELETE FROM iw_site_config;

ALTER TABLE iw_category AUTO_INCREMENT = 1;
ALTER TABLE iw_content AUTO_INCREMENT = 1;
ALTER TABLE iw_tag AUTO_INCREMENT = 1;

-- ---------------------------------------------------------------------
-- 1. 카테고리 (3단계)
-- ---------------------------------------------------------------------
INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order,
                         is_active, is_monitoring, is_main, thumbnail_path)
VALUES (NULL, '철도', 'rail', '광역철도·도시철도 노선과 역세권 계획을 추적합니다.', 1, 1, 1, 1, 1, '/assets/images/cat-rail.svg');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order,
                         is_active, is_monitoring, is_main, thumbnail_path)
VALUES (NULL, '도로', 'road', '간선도로·교차로·지하차도 등 도로 인프라 이슈를 정리합니다.', 1, 2, 1, 1, 1, '/assets/images/cat-road.svg');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order,
                         is_active, is_monitoring, is_main, thumbnail_path)
VALUES (NULL, '개발', 'development', '신도시·택지지구·도시개발사업 진행 상황을 기록합니다.', 1, 3, 1, 1, 1, '/assets/images/cat-dev.svg');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order,
                         is_active, is_monitoring, is_main, thumbnail_path)
VALUES (NULL, '부동산', 'realestate', '분양가·실거래·입주 물량 등 시장 지표를 축적합니다.', 1, 4, 1, 1, 1, '/assets/images/cat-estate.svg');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order,
                         is_active, is_monitoring, is_main, thumbnail_path)
VALUES (NULL, '교통정책', 'policy', '요금·환승·운행 계획 등 정책 변화를 정리합니다.', 1, 5, 1, 0, 1, '/assets/images/cat-policy.svg');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order,
                         is_active, is_monitoring, is_main, thumbnail_path)
VALUES (NULL, '임장노트', 'fieldnote', '직접 발로 뛴 임장 기록과 판단 근거를 남깁니다.', 1, 6, 1, 0, 0, '/assets/images/cat-note.svg');

-- 2단계
SET @rail   = (SELECT category_id FROM iw_category WHERE category_slug = 'rail');
SET @road   = (SELECT category_id FROM iw_category WHERE category_slug = 'road');
SET @dev    = (SELECT category_id FROM iw_category WHERE category_slug = 'development');
SET @estate = (SELECT category_id FROM iw_category WHERE category_slug = 'realestate');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order, is_active, is_monitoring, is_main)
VALUES (@rail, '광역철도', 'metro-rail', 'GTX·서해선 등 광역급행철도 노선.', 2, 1, 1, 1, 0),
       (@rail, '도시철도', 'urban-rail', '인천 도시철도 및 연장 계획.', 2, 2, 1, 1, 0),
       (@road, '검단 도로', 'geomdan-road', '인천 검단 지역 도로망.', 2, 1, 1, 1, 0),
       (@road, '청라 도로', 'cheongna-road', '인천 청라 지역 도로망.', 2, 2, 1, 0, 0),
       (@dev, '검단신도시', 'geomdan-newtown', '검단신도시 개발 현황.', 2, 1, 1, 1, 0),
       (@dev, '청라국제도시', 'cheongna-city', '청라국제도시 개발 현황.', 2, 2, 1, 1, 0),
       (@dev, '김포한강신도시', 'gimpo-hangang', '김포 한강신도시 개발 현황.', 2, 3, 1, 0, 0),
       (@estate, '검단 부동산', 'geomdan-realestate', '검단 지역 분양·실거래.', 2, 1, 1, 0, 0),
       (@estate, '청라 부동산', 'cheongna-realestate', '청라 지역 분양·실거래.', 2, 2, 1, 0, 0);

-- 3단계 (모니터링 주제)
SET @metro = (SELECT category_id FROM iw_category WHERE category_slug = 'metro-rail');
SET @urban = (SELECT category_id FROM iw_category WHERE category_slug = 'urban-rail');
SET @groad = (SELECT category_id FROM iw_category WHERE category_slug = 'geomdan-road');
SET @gnew  = (SELECT category_id FROM iw_category WHERE category_slug = 'geomdan-newtown');
SET @ccity = (SELECT category_id FROM iw_category WHERE category_slug = 'cheongna-city');

INSERT INTO iw_category (parent_id, category_name, category_slug, description, depth, sort_order, is_active, is_monitoring, is_main)
VALUES (@metro, 'GTX-B', 'gtx-b', 'GTX-B 노선(송도~마석) 인천 구간 진행 상황을 계속 추적합니다.', 3, 1, 1, 1, 0),
       (@metro, '서해선', 'seohae-line', '서해선 복선전철 및 원시~소사 구간.', 3, 2, 1, 1, 0),
       (@urban, '인천1호선 검단연장', 'incheon-line1-geomdan', '인천도시철도 1호선 검단 연장 구간.', 3, 1, 1, 1, 0),
       (@groad, '검단-경명로', 'geomdan-gyeongmyeong', '검단 경명로 일대 도로 확장 및 지하차도.', 3, 1, 1, 1, 0),
       (@groad, '원당-당하 연결도로', 'wondang-dangha', '원당~당하 연결도로 개설 공정.', 3, 2, 1, 0, 0),
       (@gnew, '검단 AA13-2 블록', 'geomdan-aa13-2', '검단신도시 AA13-2 블록 공동주택 진행 상황.', 3, 1, 1, 1, 0),
       (@ccity, '청라 시티타워', 'cheongna-citytower', '청라 시티타워 및 주변 상업용지 계획.', 3, 1, 1, 1, 0);

-- ---------------------------------------------------------------------
-- 2. 관리자 (BCrypt) — 최초 비밀번호: Imjangwang!2026
-- ---------------------------------------------------------------------
INSERT INTO iw_admin (login_id, password_hash, admin_name, role)
VALUES ('admin', '$2a$10$eCQA1SAjwH8IV7PL0JI96.YlT4k7G.ygo8H/1X2GPJo/VKqCgJDCC', '임장왕 관리자', 'ADMIN');

-- ---------------------------------------------------------------------
-- 3. 사이트 설정
-- ---------------------------------------------------------------------
INSERT INTO iw_site_config (config_key, config_value) VALUES
 ('site.name', '임장왕'),
 ('site.tagline', '지역 개발 정보 아카이브'),
 ('site.description', '철도·도로·개발·부동산 이슈를 지역별로 축적하는 임장 정보 아카이브. 뉴스가 아니라 이력으로 봅니다.'),
 ('site.logo', '/assets/images/logo-imjangwang.png'),
 ('main.headline.count', '1'),
 ('main.news.count', '6'),
 ('site.youtube.channel', 'https://www.youtube.com/'),
 ('site.cafe.url', ''),
 ('site.footer.text', '임장왕은 지역 개발 이슈를 기록하는 정보 아카이브입니다. 모든 콘텐츠의 판단 근거와 출처를 함께 남깁니다.');

-- ---------------------------------------------------------------------
-- 4. 태그
-- ---------------------------------------------------------------------
INSERT INTO iw_tag (tag_name) VALUES
 ('검단'), ('청라'), ('김포'), ('GTX-B'), ('서해선'), ('인천1호선'),
 ('분양가'), ('실거래'), ('입주물량'), ('지하차도'), ('광역버스'), ('역세권');

-- ---------------------------------------------------------------------
-- 5. 콘텐츠
-- ---------------------------------------------------------------------
SET @admin = (SELECT admin_id FROM iw_admin WHERE login_id = 'admin');

-- 5-1. 헤드라인 (featured + main)
INSERT INTO iw_content
 (title, summary, body, content_type, thumbnail_path, source_name, source_url,
  status, is_featured, is_notice, is_main, author_id, published_at)
VALUES
 ('검단 경명로 지하차도, 12월 말 개통 확정…출퇴근 12분 단축',
  '인천 검단신도시 경명로 구간 지하차도가 12월 말 개통을 확정했습니다. 서구청은 마무리 포장과 안전시설 점검 일정을 공개했습니다.',
  '<p>인천 검단신도시 <strong>경명로 구간 지하차도</strong>가 오는 12월 말 개통을 확정했습니다. 서구청은 11월 마지막 주부터 마무리 포장과 배수·조명 안전시설 점검에 들어간다고 밝혔습니다.</p>
   <h2>구간과 통행 변화</h2>
   <p>개통 구간은 경명로 왕복 6차로 가운데 지하차도 2개소입니다. 지상 구간은 신호 대기가 남지만, 지하차도 통과 차량은 신호 없이 원당 방면으로 직진할 수 있습니다.</p>
   <ul>
     <li>지하차도 1개소: 검단사거리 → 원당 방면</li>
     <li>지하차도 2개소: 당하동 → 검단신도시 방면</li>
   </ul>
   <h2>임장 관점 체크</h2>
   <p>개통 이후 1~2개월은 실제 통행 패턴이 안정화되는 기간입니다. 지하차도 진입 대기 행렬이 지상 교차로로 넘어오는지, 아파트 단지 진출입 차량과 충돌하지 않는지를 개통 후 최소 4주 지켜볼 필요가 있습니다.</p>
   <p>관련 이슈는 <a href="/topic/geomdan-gyeongmyeong">검단-경명로 모니터링</a>에서 계속 기록합니다.</p>',
  'POST', '/assets/images/thumb-road.svg', '인천 서구청', 'https://www.seo.incheon.kr/',
  'PUBLISHED', 1, 1, 1, @admin, DATE_SUB(NOW(), INTERVAL 1 DAY)),

-- 5-2. 주요 뉴스
 ('GTX-B 검단 구간, 터널 굴착 62%…2028년 개통 목표 유지',
  'GTX-B 인천 구간 터널 굴착 공정률이 62%를 기록했습니다. 사업 시행자는 2028년 개통 일정에 변동이 없다고 밝혔습니다.',
  '<p>GTX-B 인천 구간 <strong>터널 굴착 공정률 62%</strong>를 기록했습니다. 사업 시행자는 2028년 개통 일정을 유지한다고 밝혔습니다.</p>
   <h2>공정 현황</h2>
   <p>검단 구간은 3개 공구로 나뉘어 굴착이 진행 중입니다. 2공구가 가장 빠르며, 3공구는 환기구 이설 협의로 1~2개월 지연이 발생한 상태입니다.</p>
   <h2>주거지 선택에 미치는 영향</h2>
   <p>역 승강장 위치와 출입구 개수는 아파트 단지별 도보 거리를 바꿉니다. 노선도만 보고 판단하지 말고, 출입구 위치가 확정 고시되는 시점을 기준으로 다시 계산해야 합니다.</p>
   <p>누적 기록은 <a href="/topic/gtx-b">GTX-B 모니터링</a>에서 확인할 수 있습니다.</p>',
  'POST', '/assets/images/thumb-rail.svg', '국가철도공단', 'https://www.kr.or.kr/',
  'PUBLISHED', 0, 0, 1, @admin, DATE_SUB(NOW(), INTERVAL 3 DAY)),

 ('인천1호선 검단연장, 시운전 구간 시설물 점검 착수',
  '인천도시철도 1호선 검단 연장 구간이 시운전 단계에 들어갔습니다. 열차 운행 시험과 함께 역사 설비 점검이 병행됩니다.',
  '<p>인천도시철도 1호선 <strong>검단 연장 구간</strong>이 시운전 단계에 들어갔습니다. 열차 운행 시험과 역사 설비 점검이 함께 진행됩니다.</p>
   <h2>무엇이 달라지나</h2>
   <p>기존 종점에서 검단신도시 방면으로 연장되면서, 버스 환승 없이 서울 방면 접근이 가능해집니다. 다만 환승 횟수와 소요 시간은 출발 단지에 따라 차이가 큽니다.</p>
   <h2>기록할 지표</h2>
   <ul>
     <li>역별 출입구 수와 위치</li>
     <li>첫차·막차 시각</li>
     <li>급행·일반 운행 비율</li>
   </ul>',
  'POST', '/assets/images/thumb-subway.svg', '인천교통공사', 'https://www.ictr.or.kr/',
  'PUBLISHED', 0, 0, 1, @admin, DATE_SUB(NOW(), INTERVAL 5 DAY)),

 ('검단신도시 AA13-2 블록, 분양가 상한제 적용 여부 검토',
  '검단신도시 AA13-2 블록의 분양가 상한제 적용 여부를 두고 검토가 진행 중입니다. 주변 시세와 토지비를 함께 봐야 합니다.',
  '<p>검단신도시 <strong>AA13-2 블록</strong>의 분양가 상한제 적용 여부가 검토 중입니다. 인근 블록 분양가와 토지비를 함께 비교해야 합니다.</p>
   <h2>비교 기준</h2>
   <p>최근 3년간 검단신도시 평균 분양가는 3.3㎡당 꾸준히 상승했습니다. 다만 상한제 적용 시 분양가가 낮아지는 대신, 옵션·발코니 확장 비용이 별도로 붙는 구조를 확인해야 실질 비용이 보입니다.</p>
   <h2>임장 체크리스트</h2>
   <ul>
     <li>분양가에 포함된 옵션 범위</li>
     <li>발코니 확장비 별도 여부</li>
     <li>입주 시점 주변 도로 개통 여부</li>
   </ul>',
  'POST', '/assets/images/thumb-dev.svg', '인천도시공사', 'https://www.iuc.or.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 8 DAY)),

 ('청라 시티타워, 인허가 절차 재개…상업용지 계획 윤곽',
  '청라 시티타워 인허가 절차가 재개되면서 주변 상업용지 계획도 구체화되고 있습니다.',
  '<p><strong>청라 시티타워</strong> 인허가 절차가 재개되었습니다. 주변 상업용지 계획도 구체화되는 단계입니다.</p>
   <h2>진행 상황</h2>
   <p>건축 심의와 교통영향평가가 순차적으로 진행 중입니다. 착공 시점은 인허가 완료 이후로 예상되며, 확정된 일정은 아직 공표되지 않았습니다.</p>
   <h2>주의할 점</h2>
   <p>랜드마크 계획은 발표와 실제 착공 사이 간격이 긴 경우가 많습니다. 발표 시점이 아니라 <em>인허가 완료 고시</em>를 기준으로 일정을 기록하는 것이 안전합니다.</p>',
  'POST', '/assets/images/thumb-city.svg', '인천경제자유구역청', 'https://www.ifez.go.kr/',
  'PUBLISHED', 0, 0, 1, @admin, DATE_SUB(NOW(), INTERVAL 12 DAY)),

 ('서해선 원시~소사 구간, 환경영향평가 보완 요청',
  '서해선 원시~소사 구간 사업이 환경영향평가 보완 요청을 받았습니다. 소음·진동 저감 대책이 주요 쟁점입니다.',
  '<p>서해선 <strong>원시~소사 구간</strong> 사업이 환경영향평가 보완 요청을 받았습니다. 소음·진동 저감 대책이 핵심 쟁점입니다.</p>
   <h2>쟁점</h2>
   <p>주거 밀집 구간 통과로 방음벽 설치 범위와 심야 운행 소음 기준이 주요 검토 대상입니다. 보완 이후 재협의 절차가 남아 있습니다.</p>',
  'POST', '/assets/images/thumb-rail.svg', '국가철도공단', 'https://www.kr.or.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 15 DAY)),

 ('검단 원당~당하 연결도로, 보상 협의 80% 진행',
  '원당~당하 연결도로 개설 사업의 보상 협의가 80% 진행되었습니다. 잔여 구간 협의가 공정을 좌우합니다.',
  '<p><strong>원당~당하 연결도로</strong> 개설 사업의 보상 협의가 80% 진행되었습니다.</p>
   <h2>공정</h2>
   <p>잔여 20% 구간은 토지 소유자 수가 적지만 지장물 이설이 필요한 곳입니다. 이 구간 협의가 완료되어야 착공이 가능합니다.</p>',
  'POST', '/assets/images/thumb-road.svg', '인천 서구청', 'https://www.seo.incheon.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 18 DAY)),

 ('청라~검단 광역버스 노선 신설, 하루 24회 운행',
  '청라와 검단을 잇는 광역버스 노선이 신설되어 하루 24회 운행합니다. 출퇴근 시간대 배차가 관건입니다.',
  '<p>청라와 검단을 잇는 <strong>광역버스 노선</strong>이 신설되어 하루 24회 운행합니다.</p>
   <h2>배차</h2>
   <p>출퇴근 시간대 15분, 평시 30분 간격입니다. 실제 대기 시간은 도로 정체에 따라 달라지므로 첫 달 운행 기록을 지켜볼 필요가 있습니다.</p>',
  'POST', '/assets/images/thumb-bus.svg', '인천광역시', 'https://www.incheon.go.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 22 DAY)),

 ('김포한강신도시 2차 입주 물량, 내년 상반기 4,200세대',
  '김포한강신도시 2차 입주 물량이 내년 상반기 4,200세대로 집계되었습니다. 전세 시장에직접 영향을 줄 수 있습니다.',
  '<p>김포한강신도시 2차 <strong>입주 물량</strong>이 내년 상반기 4,200세대로 집계되었습니다.</p>
   <h2>시장 영향</h2>
   <p>단기 전세 물량 증가는 신규 입주 단지 주변에 먼저 나타납니다. 기존 단지의 공실과 전세가 흐름을 3개월 단위로 기록하는 것이 좋습니다.</p>',
  'POST', '/assets/images/thumb-dev.svg', '김포시', 'https://www.gimpo.go.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 26 DAY)),

 ('검단 실거래가 3개월 흐름, 84㎡ 기준 보합',
  '검단 지역 84㎡ 실거래가가 3개월간 보합세를 보였습니다. 거래량은 소폭 감소했습니다.',
  '<p>검단 지역 <strong>84㎡ 실거래가</strong>가 3개월간 보합세를 보였습니다. 거래량은 소폭 감소했습니다.</p>
   <h2>데이터 읽기</h2>
   <p>보합세는 거래량이 줄어든 상태의 가격이라 해석에 주의해야 합니다. 표본이 적은 달은 평균보다 중위값을 보는 편이 안전합니다.</p>',
  'POST', '/assets/images/thumb-estate.svg', '국토교통부 실거래가', 'https://rt.molit.go.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 30 DAY)),

 ('청라 도로 정비 구간, 야간 포장 공사 2주간 시행',
  '청라 도로 정비 구간에서 야간 포장 공사가 2주간 시행됩니다. 우회 경로를 미리 확인하세요.',
  '<p>청라 도로 정비 구간에서 <strong>야간 포장 공사</strong>가 2주간 시행됩니다.</p>
   <h2>통행 안내</h2>
   <p>22시부터 05시까지 1~2개 차로가 통제됩니다. 우회 경로를 미리 확인하는 것이 좋습니다.</p>',
  'POST', '/assets/images/thumb-road.svg', '인천 서구청', 'https://www.seo.incheon.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 34 DAY)),

 ('GTX-B 요금 체계 논의, 환승 할인 적용 범위 쟁점',
  'GTX-B 요금 체계 논의에서 환승 할인 적용 범위가 쟁점으로 떠올랐습니다.',
  '<p><strong>GTX-B 요금 체계</strong> 논의에서 환승 할인 적용 범위가 쟁점입니다.</p>
   <h2>쟁점</h2>
   <p>기존 수도권 통합환승 적용 여부, 거리비례제 도입 여부가 핵심입니다. 확정 전까지는 요금 가정을 보수적으로 잡아야 합니다.</p>',
  'POST', '/assets/images/thumb-policy.svg', '경기도', 'https://www.gg.go.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 38 DAY)),

 ('검단신도시 근린공원 3호 조성 완료, 산책로 개방',
  '검단신도시 근린공원 3호 조성이 완료되어 산책로가 개방되었습니다.',
  '<p>검단신도시 <strong>근린공원 3호</strong> 조성이 완료되어 산책로가 개방되었습니다.</p>
   <h2>주거 환경</h2>
   <p>공원 접근성은 단지별 도보 거리로 다시 계산해야 합니다. 지도상 직선거리와 실제 진입로가 다른 경우가 많습니다.</p>',
  'POST', '/assets/images/thumb-park.svg', '인천도시공사', 'https://www.iuc.or.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 42 DAY)),

 ('유튜브 | 검단 경명로 지하차도 개통 전 현장 답사',
  '개통을 앞둔 경명로 지하차도 현장을 직접 걸어보고 진입로 경사와 표지판 위치를 확인했습니다.',
  '<p>개통을 앞둔 <strong>경명로 지하차도</strong> 현장을 직접 걸어보고 진입로 경사와 표지판 위치를 확인했습니다.</p>
   <p>영상에서 확인한 주요 지점은 아래와 같습니다.</p>
   <ul>
     <li>진입로 경사 구간 길이</li>
     <li>지상 교차로와의 합류 지점</li>
     <li>보행자 통행로 단절 여부</li>
   </ul>',
  'YOUTUBE', '/assets/images/thumb-video.svg', '임장왕 유튜브', 'https://www.youtube.com/',
  'PUBLISHED', 0, 0, 1, @admin, DATE_SUB(NOW(), INTERVAL 2 DAY)),

 ('사진 | 검단신도시 11월 현장 기록',
  '검단신도시 주요 블록의 11월 공정 상태를 사진으로 기록했습니다.',
  '<p>검단신도시 주요 블록의 <strong>11월 공정 상태</strong>를 사진으로 기록했습니다.</p>
   <p>같은 위치에서 매달 촬영하면 공정 변화가 눈에 보입니다.</p>',
  'GALLERY', '/assets/images/thumb-photo.svg', '임장왕', NULL,
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 6 DAY)),

 ('문서 | 검단신도시 교통개선 대책 요약 PDF',
  '검단신도시 교통개선 대책 원문을 요약 정리한 PDF를 첨부했습니다.',
  '<p>검단신도시 <strong>교통개선 대책</strong> 원문을 요약 정리했습니다.</p>
   <p>원문 전체는 첨부된 PDF를 참고하세요.</p>',
  'DOCUMENT', '/assets/images/thumb-doc.svg', '인천광역시', 'https://www.incheon.go.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 9 DAY)),

 ('외부자료 | 인천시 도시철도 기본계획 고시',
  '인천시 도시철도 기본계획 고시 원문 링크를 정리했습니다.',
  '<p>인천시 <strong>도시철도 기본계획</strong> 고시 원문 링크입니다.</p>
   <p>노선별 계획은 고시 이후에도 변경될 수 있으므로 고시일을 함께 기록합니다.</p>',
  'LINK', '/assets/images/thumb-link.svg', '인천광역시', 'https://www.incheon.go.kr/',
  'PUBLISHED', 0, 0, 0, @admin, DATE_SUB(NOW(), INTERVAL 20 DAY)),

 ('임시저장 | 검단 상업용지 공급 계획 정리중',
  '검단 상업용지 공급 계획 초안. 발표 자료 확인 후 게시 예정.',
  '<p>검단 상업용지 공급 계획 정리 초안입니다.</p>',
  'POST', NULL, '인천도시공사', NULL,
  'DRAFT', 0, 0, 0, @admin, NULL);

-- ---------------------------------------------------------------------
-- 6. 콘텐츠 ↔ 카테고리 연결
-- ---------------------------------------------------------------------
SET @c_gyeong  = (SELECT category_id FROM iw_category WHERE category_slug = 'geomdan-gyeongmyeong');
SET @c_gtxb    = (SELECT category_id FROM iw_category WHERE category_slug = 'gtx-b');
SET @c_line1   = (SELECT category_id FROM iw_category WHERE category_slug = 'incheon-line1-geomdan');
SET @c_aa13    = (SELECT category_id FROM iw_category WHERE category_slug = 'geomdan-aa13-2');
SET @c_tower   = (SELECT category_id FROM iw_category WHERE category_slug = 'cheongna-citytower');
SET @c_seohae  = (SELECT category_id FROM iw_category WHERE category_slug = 'seohae-line');
SET @c_wondang = (SELECT category_id FROM iw_category WHERE category_slug = 'wondang-dangha');
SET @c_groad   = (SELECT category_id FROM iw_category WHERE category_slug = 'geomdan-road');
SET @c_croad   = (SELECT category_id FROM iw_category WHERE category_slug = 'cheongna-road');
SET @c_gimpo   = (SELECT category_id FROM iw_category WHERE category_slug = 'gimpo-hangang');
SET @c_greal   = (SELECT category_id FROM iw_category WHERE category_slug = 'geomdan-realestate');
SET @c_creal   = (SELECT category_id FROM iw_category WHERE category_slug = 'cheongna-realestate');
SET @c_policy  = (SELECT category_id FROM iw_category WHERE category_slug = 'policy');
SET @c_note    = (SELECT category_id FROM iw_category WHERE category_slug = 'fieldnote');
SET @c_gtxroot = (SELECT category_id FROM iw_category WHERE category_slug = 'metro-rail');

-- 제목 기준으로 content_id 조회해 연결
INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_gyeong, 1 FROM iw_content c WHERE c.title LIKE '검단 경명로 지하차도%' LIMIT 1;
INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_groad, 0 FROM iw_content c WHERE c.title LIKE '검단 경명로 지하차도%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_gtxb, 1 FROM iw_content c WHERE c.title LIKE 'GTX-B 검단 구간%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_line1, 1 FROM iw_content c WHERE c.title LIKE '인천1호선 검단연장%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_aa13, 1 FROM iw_content c WHERE c.title LIKE '검단신도시 AA13-2%' LIMIT 1;
INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_greal, 0 FROM iw_content c WHERE c.title LIKE '검단신도시 AA13-2%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_tower, 1 FROM iw_content c WHERE c.title LIKE '청라 시티타워%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_seohae, 1 FROM iw_content c WHERE c.title LIKE '서해선 원시~소사%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_wondang, 1 FROM iw_content c WHERE c.title LIKE '검단 원당~당하%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_policy, 1 FROM iw_content c WHERE c.title LIKE '청라~검단 광역버스%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_gimpo, 1 FROM iw_content c WHERE c.title LIKE '김포한강신도시 2차%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_greal, 1 FROM iw_content c WHERE c.title LIKE '검단 실거래가%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_croad, 1 FROM iw_content c WHERE c.title LIKE '청라 도로 정비%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_policy, 1 FROM iw_content c WHERE c.title LIKE 'GTX-B 요금 체계%' LIMIT 1;
INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_gtxroot, 0 FROM iw_content c WHERE c.title LIKE 'GTX-B 요금 체계%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_note, 1 FROM iw_content c WHERE c.title LIKE '검단신도시 근린공원%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_gyeong, 1 FROM iw_content c WHERE c.title LIKE '유튜브 | 검단 경명로%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_note, 1 FROM iw_content c WHERE c.title LIKE '사진 | 검단신도시%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_groad, 1 FROM iw_content c WHERE c.title LIKE '문서 | 검단신도시 교통개선%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_policy, 1 FROM iw_content c WHERE c.title LIKE '외부자료 | 인천시 도시철도%' LIMIT 1;

INSERT INTO iw_content_category (content_id, category_id, is_primary)
SELECT c.content_id, @c_aa13, 1 FROM iw_content c WHERE c.title LIKE '임시저장 | 검단 상업용지%' LIMIT 1;

-- ---------------------------------------------------------------------
-- 7. 유튜브 링크 (임베드 테스트용 공개 영상 ID)
-- ---------------------------------------------------------------------
INSERT INTO iw_content_link (content_id, link_type, link_url, video_id, link_title)
SELECT c.content_id, 'YOUTUBE', 'https://www.youtube.com/watch?v=aqz-KE-bpKQ', 'aqz-KE-bpKQ',
       '검단 경명로 지하차도 개통 전 현장 답사'
FROM iw_content c WHERE c.title LIKE '유튜브 | 검단 경명로%' LIMIT 1;

-- 외부 링크
INSERT INTO iw_content_link (content_id, link_type, link_url, video_id, link_title)
SELECT c.content_id, 'EXTERNAL', 'https://www.incheon.go.kr/', NULL, '인천광역시 도시철도 기본계획 고시'
FROM iw_content c WHERE c.title LIKE '외부자료 | 인천시 도시철도%' LIMIT 1;

-- ---------------------------------------------------------------------
-- 8. 태그 연결
-- ---------------------------------------------------------------------
INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '검단 경명로 지하차도%' AND t.tag_name IN ('검단', '지하차도');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE 'GTX-B 검단 구간%' AND t.tag_name IN ('검단', 'GTX-B', '역세권');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '인천1호선 검단연장%' AND t.tag_name IN ('검단', '인천1호선');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '검단신도시 AA13-2%' AND t.tag_name IN ('검단', '분양가', '입주물량');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '청라 시티타워%' AND t.tag_name IN ('청라');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '서해선 원시~소사%' AND t.tag_name IN ('서해선', '김포');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '검단 실거래가%' AND t.tag_name IN ('검단', '실거래');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '청라~검단 광역버스%' AND t.tag_name IN ('청라', '검단', '광역버스');

INSERT INTO iw_content_tag (content_id, tag_id)
SELECT c.content_id, t.tag_id FROM iw_content c, iw_tag t
WHERE c.title LIKE '김포한강신도시 2차%' AND t.tag_name IN ('김포', '입주물량');

-- ---------------------------------------------------------------------
-- 9. 변경 이력 (타임라인)
-- ---------------------------------------------------------------------
INSERT INTO iw_content_history (content_id, admin_id, change_type, old_title, new_title, old_body, new_body, created_at)
SELECT c.content_id, @admin, 'CREATE', NULL, c.title, NULL, LEFT(c.body, 3000), DATE_SUB(c.published_at, INTERVAL 3 HOUR)
FROM iw_content c WHERE c.status = 'PUBLISHED';

INSERT INTO iw_content_history (content_id, admin_id, change_type, old_title, new_title, created_at)
SELECT c.content_id, @admin, 'UPDATE', c.title, c.title, DATE_SUB(c.published_at, INTERVAL 1 HOUR)
FROM iw_content c WHERE c.status = 'PUBLISHED' AND c.content_type = 'POST' LIMIT 4;

INSERT INTO iw_content_history (content_id, admin_id, change_type, old_title, new_title, created_at)
SELECT c.content_id, @admin, 'STATUS', 'DRAFT', 'PUBLISHED', DATE_SUB(c.published_at, INTERVAL 30 MINUTE)
FROM iw_content c WHERE c.status = 'PUBLISHED' LIMIT 5;

-- ---------------------------------------------------------------------
-- 10. 조회수 (인기 콘텐츠 시드)
-- ---------------------------------------------------------------------
UPDATE iw_content SET view_count = 1840 WHERE title LIKE '검단 경명로 지하차도%';
UPDATE iw_content SET view_count = 1420 WHERE title LIKE 'GTX-B 검단 구간%';
UPDATE iw_content SET view_count = 980  WHERE title LIKE '검단신도시 AA13-2%';
UPDATE iw_content SET view_count = 760  WHERE title LIKE '인천1호선 검단연장%';
UPDATE iw_content SET view_count = 640  WHERE title LIKE '청라 시티타워%';
UPDATE iw_content SET view_count = 520  WHERE title LIKE '검단 실거래가%';
UPDATE iw_content SET view_count = 310  WHERE title LIKE '유튜브 | 검단 경명로%';
UPDATE iw_content SET view_count = 240  WHERE title LIKE '김포한강신도시 2차%';

-- ---------------------------------------------------------------------
-- 11. 관리자 로그 시드
-- ---------------------------------------------------------------------
INSERT INTO iw_admin_log (admin_id, action_type, target_type, target_id, description, ip_address, created_at)
VALUES (@admin, 'CREATE', 'CATEGORY', NULL, '카테고리 초기 구성', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 3 DAY)),
       (@admin, 'CREATE', 'CONTENT', 1, '콘텐츠 초기 등록', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 2 DAY)),
       (@admin, 'LOGIN', 'ADMIN', @admin, '로그인 성공: admin', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 1 DAY));
