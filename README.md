# 임장왕 (salzip.kr)

> 지역 개발 정보 아카이브 — 뉴스가 아니라 **이력**으로 봅니다.
> 철도·도로·개발·부동산 이슈를 지역별·주제별로 축적하는 지역신문형 콘텐츠 CMS.

- **도메인**: salzip.kr
- **호스팅**: Cafe24 Tomcat (WAR 배포)
- **서버 환경 (확정)**: Tomcat **8.5.x** / JSP **2.3** / Servlet **3.0** / JDK **8** / MariaDB **10.1.x** / UTF-8
- **스택**: Java 8 / JSP 2.3 / Servlet 3.0 (javax) / JSTL 1.2 / HikariCP 4.0.3 / MariaDB Connector-J 2.7.x / jBCrypt / jsoup

---

## 1. 현재 완료된 기능

### 공개 화면 (비회원 열람)
| URL | 화면 |
|---|---|
| `/` | 지역신문형 메인 (헤드라인 + 주요 뉴스 + 분야별 + 모니터링 주제 + 영상 + 인기) |
| `/news` | 전체 소식 (유형 필터, 페이지네이션) |
| `/category/{slug}` | 카테고리 (breadcrumb · 하위주제 · 유형필터 · 최신정보 · **과거 히스토리 타임라인**) |
| `/topic/{slug}` | 모니터링 주제 (카테고리와 동일 뷰, 히스토리 강조) |
| `/content/{id}` | 콘텐츠 상세 — 유형별 렌더링 (POST/YOUTUBE/IMAGE/GALLERY/LINK/DOCUMENT) + 관련 콘텐츠 + 이전·다음 + 변경 이력 |
| `/search?q=` | 통합검색 (제목·본문·카테고리명·태그·출처 / 유형별 필터 / 인기 태그) |
| `/apt` | **시세** — 인천광역시 검단구 아파트 목록 (아파트명 / 최근 매매값 / 타입(평형) / 거래일자, **최신 거래순**) + 지역 필터 |
| `/apt/{id}` | **시세 상세** — 최근 매매 요약, 매매·전세 월평균가 추이 차트(24개월), 거래 건수 차트, 12개월 통계, 전세가율, 자동 분석, 평형별 시세, 최근 매매·전세 실거래 |
| `/network` | **전철노선보기** — 카카오 지도 기반 노선 시뮬레이터. 노선은 **DB에서 로드**(`/api/metro/lines`), 하단 칩으로 **전체 보기 / 선택한 노선만 보기** 전환(선택은 브라우저에 저장). 노선 그리기·구간 추가·역 편집·시뮬레이션 유지. 키는 서버 설정 파일(`network.properties`)에서 읽어 주입. **열차 표시 옵션**: 우측 컨트롤의 `열차 숨기기` / `열차 보기` 버튼으로 **열차·주행 궤적**만 켜고 끔 (**기본값 = 열차 다님**, 선택은 브라우저에 저장되고 숨김 상태에서도 시뮬레이션은 계속 진행). **좌측 목록 도구**: 노선명·역명 검색(역 검색 결과는 위쪽에 모여 표시, 누르면 해당 역으로 이동) · `전체/표시중/숨김` 필터 · `표시 N / 전체 M개` 개수 · 60건 초과 시 **더 보기** 페이징 |
| `/road` | **도로보기** — 카카오 지도 기반 공사 도로 화면. 도로 선형(2겹 폴리라인)·사진 지점 마커를 DB에서 로드(`/api/road/roads`). 도로를 고르면 그 도로만 확대, 정보 패널에 **도로명·공사기간·접속도로·시행사** 표시. 사진은 **기간대별 그룹**으로 묶여 썸네일로 보이고, 누르면 **전체 화면 뷰어**(←/→·스와이프·ESC, 모바일 46px 버튼·안전영역). **좌측 목록 도구**: 도로명·접속도로·시행사 검색 · `전체/사진있음/사진없음/공사중` 필터 · `전체 N개` 개수 · 60건 초과 시 **더 보기** 페이징 |
| `/road/{id}` | 특정 도로만 열기 (비공개·없는 도로는 전체 보기로) |
| `/api/road/roads` | **도로 공개 API** (JSON, no-store) — 공개 도로의 선형 좌표·지점·기간대별 사진 |
| `/api/metro/lines?ids=` | **전철노선 공개 API** (JSON, no-store) — 공개 노선·역·환승·구간곡선·장래연장 좌표. `ids=1,3` 로 특정 노선만 조회 가능 |
| `/archive` | **자료** — 좌측 약 20% 폴더 트리 + 우측 80% 자료 본문. 폴더별 공개 자료 목록, `?folder=ID` 로 폴더별 목록, `?doc=ID` 로 자료 본문(HTML) 열람. 관리자 로그인 시 트리 상단에 `자료 관리` 링크 표시 |
| `/sitemap` | **사이트맵 (화면 UI)** — 분야(카테고리) 트리를 들여쓰기 목록으로 펼쳐 보여주는 사람용 사이트맵. 분야별 공개 콘텐츠 수(하위 포함) · 모니터링 뱃지 · 최근 콘텐츠 30건 · 바로가기(홈/전체소식/시세/전철노선보기/도로보기/통합검색) |
| `/sitemap.xml`, `/robots.txt` | SEO (관리자 영역 자동 제외) — XML 사이트맵은 검색 로봇용으로 그대로 유지 |
| `/media/{yyyy}/{MM}/{file}` | 업로드 파일 서빙 (Range 지원, 웹루트 밖 저장) |

### 관리자 (별도 로그인)
| URL | 화면 |
|---|---|
| `/admin/login` | 로그인 (BCrypt, 5회 실패 시 10분 잠금, 세션 고정 방지) |
| `/admin/dashboard` | 대시보드 (전체/이번달/모니터링/임시저장/누적조회 + 최근 업데이트 + 인기 + 작업 로그) |
| `/admin/contents` | 콘텐츠 목록 (상태·유형·카테고리·키워드 필터, 게시/비공개/삭제) |
| `/admin/contents/new`, `/edit?id=` | 콘텐츠 등록·수정 (유형 선택, 복수 카테고리, 태그, 드래그앤드롭 업로드, 유튜브 URL, PDF, 임시저장/게시/비공개, 메인·헤드라인 노출) |
| `/admin/categories` | 카테고리 트리 (3단계, 모니터링·메인·숨김 플래그, 연결 콘텐츠 존재 시 삭제 차단) |
| `/admin/categories/new`, `/edit?id=` | 카테고리 등록·수정 (상위 지정 시 depth 자동 계산, 슬러그 자동 생성) |
| `/admin/metro` | **전철노선 관리** — 등록 노선 목록 (순서 일괄 저장, 공개/비공개 전환, 삭제) |
| `/admin/metro/new`, `/edit?id=` | 전철노선 등록·수정 — 기본정보·색상·방향표기·장래연장 + **역 목록 텍스트(파이프 구분)**, 저장 시 역·환승·구간곡선·연장좌표 함께 교체 |
| `/admin/road` | **도로 관리** — 등록 도로 목록 (지점/사진 수·선형 점수·공개/비공개 전환·삭제, 지도 바로가기) |
| `/admin/road/new`, `/edit?id=` | 도로 등록·수정 — 도로명·짧은이름·도로코드·정렬·대표색/테두리색·**공사기간(날짜 또는 직접표기)**·접속도로·시행사·설명·공개. 수정 화면에는 지점·기간대·사진 수 요약 표시 |
| `/admin/docs` | **자료 관리** — 좌측 폴더 트리(하위 폴더 추가·수정·삭제, 숨김 폴더, 폴더별 자료 수) + 우측 자료 목록(상태·수정일·편집/보기/삭제) |
| `/admin/docs/folder`, `/admin/docs/folder?parentId=` | 폴더 등록·수정 (상위 폴더 지정 시 depth 자동 계산, 공개/숨김) |
| `/admin/docs/new`, `/admin/docs/edit?docId=` | 자료 등록·수정 — HTML 파일 불러오기/드래그앤드롭(브라우저에서 읽어 편집창에 삽입), HTML 원문 편집, **미리보기(Shadow DOM)** · **비주얼 편집(contentEditable)** |
| `/admin/settings` | 사이트 설정 + 비밀번호 변경 |
| `/admin/upload` | 파일 업로드 API (AJAX, JSON 응답) |

### 보안
- **SQL Injection**: 모든 SQL을 DAO 내 `PreparedStatement` 로만 실행 (동적 IN 절은 플레이스홀더 생성)
- **XSS**: 출력은 `<c:out>` / 입력 본문은 `HtmlSanitizer`(jsoup Safelist)로 저장 시 살균 — `script`, `iframe`, `on*`, `javascript:` 제거
- **CSRF**: 세션 토큰 + `CsrfFilter`(관리자 상태변경 요청 검증), JS 업로드는 `X-CSRF-Token` 헤더
- **파일 업로드**: 확장자 화이트리스트(jpg/jpeg/png/gif/webp/pdf), UUID 파일명, 경로 traversal 차단, 웹루트 밖 저장
- **세션**: HttpOnly 쿠키, 로그인 시 세션 재발급(고정 공격 방지), 30분 타임아웃
- **헤더**: CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy, 관리자 `X-Robots-Tag: noindex`

### 검증 완료 (E2E, **Tomcat 8.5.100 + JDK 8.0_514** 실측)
- 공개 라우트 9종 200 OK, 카테고리·주제 12종 200 OK, 관리자 라우트 8종 200 OK
- 미인증 접근 → 302 `/admin/login?required=1`
- 오답 비밀번호 401 / 정답 302 → 대시보드
- CSRF 누락·위조 → 403
- 콘텐츠 등록 → DB 반영 + 복수 카테고리(`is_primary`) + 태그 + 이력 + XSS 살균 확인
- `.jsp` 업로드 시도 → 400 차단
- **반응형 실측**: 360 / 390 / 768 / 1280px 에서 `scrollWidth == clientWidth` (가로 스크롤 0), 콘솔 에러 0

### 파비콘 / 브라우저 아이콘
**왕관 + 지면(현장)** 모티프 — "현장 답사(임장)의 왕"을 형상화한 적색 그라디언트 라운드 사각형.

| 파일 | 용도 |
|---|---|
| `assets/icons/favicon.svg` | 원본 벡터 (64×64) |
| `assets/icons/favicon.ico` | 레거시 브라우저 (16+32 멀티사이즈) |
| `assets/icons/favicon-16/32/48.png` | 브라우저 탭 / 북마크 |
| `assets/icons/favicon-180.png` | iOS 홈 화면 (apple-touch-icon) |
| `assets/icons/favicon-192/512.png` | Android / PWA |
| `assets/icons/site.webmanifest` | PWA 매니페스트 (`theme_color: #b3121b`) |

`common/header.jsp`와 `admin/layout-head.jsp` 양쪽 `<head>`에 연결되어 있으며, `web.xml`에 `webmanifest` / `ico` / `svg` MIME 매핑을 추가해 Tomcat 8.5에서도 올바른 Content-Type으로 내려갑니다.

### 사이트 로고 (헤더 타이틀)
헤더의 "임장왕" 텍스트 자리를 로고 이미지로 대체했습니다.

| 항목 | 값 |
|---|---|
| 파일 | `assets/images/logo-imjangwang.png` (480×223 RGBA) |
| 설정 키 | `iw_site_config['site.logo']` |
| 값 | `/assets/images/logo-imjangwang.png` |
| 비우면 | 기존 세리프 텍스트 로고로 자동 복귀 |

- 로고는 원본에서 배경(회색 띠 + 하단 스카이라인)을 알파 제거한 PNG라, 흰 헤더 배경에서 사각 테두리 없이 얹힙니다.
- 텍스트 로고 전용 장식(적색 밑줄 `border-bottom`, 아래 여백)은 `.brand-logo.has-img` 규칙이 제거합니다.
- 크기는 데스크톱 46px / 모바일(720px 이하) 38px. `header.jsp`가 `width="480" height="223"`를 지정해 레이아웃 시프트가 없습니다.
- 원본 좌측 끝의 섬처럼 떨어진 회색 조각과 우측 끝 스카이라인 잔여물(저채도 회색 픽셀)은 제거하고, 파란 붓 획·LIVE 배지·왕관은 그대로 두었습니다(2.15:1 비율).
- 설정은 관리자 `설정` 화면의 **사이트 로고** 입력란에서도 변경할 수 있습니다(비우면 텍스트 로고).

### 관리자 상단 편집 바
관리자로 로그인한 상태에서 기사(`/content/{id}`)를 열면 본문 최상단에 편집 바가 나타납니다.

- 표시 내용: `관리자 모드 · {관리자명}`, **이 기사 수정** / 기사 목록 / 대시보드
- `이 기사 수정` → `/admin/contents/edit?id={contentId}`
- 구현: `BaseServlet.injectCommon()`이 공개 요청에도 세션의 `loginAdmin`을 요청 속성으로 노출합니다. `AdminAuthFilter`는 `/admin/*`에만 매핑되어 있어 공개 화면에는 이 속성이 없었기 때문입니다. 이는 **표시 여부 판단 전용**이며, 실제 수정 화면 접근 권한은 `AdminAuthFilter`가 다시 검증합니다.
- 로그아웃 상태에서는 JSP `c:if`로 DOM 자체가 렌더링되지 않아 일반 독자 화면에는 아무 영향이 없습니다.
- 모바일(390px)에서 버튼이 1/3 폭씩 3열로 정렬되며 가로 스크롤이 생기지 않습니다.

---

## 2. 데이터 구조

**25개 테이블** (`iw_` 접두사, utf8mb4) — 기존 11개 + 시세 2개 + 전철노선 8개 + 도로 4개

| 테이블 | 역할 |
|---|---|
| `iw_category` | 계층형 카테고리 (자기참조, depth, `is_monitoring`, `is_main`, 소프트 삭제) |
| `iw_content` | 모든 유형 통합 콘텐츠 (POST/YOUTUBE/IMAGE/GALLERY/LINK/DOCUMENT, DRAFT/PUBLISHED/PRIVATE/DELETED) |
| `iw_content_category` | 콘텐츠 ↔ 카테고리 N:M (`is_primary`) |
| `iw_content_file` | 사진·PDF (content_id NULL = 임시 업로드) |
| `iw_content_link` | 유튜브(video_id) · 외부 링크 |
| `iw_tag`, `iw_content_tag` | 태그 |
| `iw_admin` | 관리자 (BCrypt, fail_count, locked_until) |
| `iw_admin_log` | 관리자 작업 로그 |
| `iw_content_history` | 콘텐츠 변경 이력 (타임라인) |
| `iw_site_config` | 사이트 설정 |
| `iw_content_view` | 조회수 중복 방지 (content_id + viewer_key UNIQUE) |
| `iw_apt_complex` | **시세** — 아파트 단지 (지역 시도/시군구/동, 준공연도·세대수·층수·시공사, slug, 소프트 삭제) |
| `iw_apt_trade` | **시세** — 실거래 1건 (TRADE/JEONSE/MONTHLY, 거래일·금액·전용면적·층, 금액은 **만원 단위**, FK CASCADE) |
| `iw_metro_line` | **전철노선** — 노선 마스터 (코드(UK)·명칭·배지·색상·방향표기·장래연장 라벨/anchor·정렬·공개/삭제 플래그) |
| `iw_metro_station` | **전철노선** — 역 (소속 노선 FK CASCADE, 역코드·역명·위경도·환승/장래 플래그·라벨오프셋·정렬) |
| `iw_metro_transfer` | **전철노선** — 역 환승 정보 (환승명·환승색, FK CASCADE) |
| `iw_metro_path_point` | **전철노선** — 구간 곡선 제어점 (구간 index + 점 순서, 위경도, FK CASCADE) |
| `iw_metro_future_point` | **전철노선** — 장래 연장 좌표 (기준역 대비 위·경도 오프셋) |
| `iw_metro_route` | **전철노선** — 운행 계통(분기). Y자 노선의 갈래 1개 (코드·이름·배지·대표여부) |
| `iw_metro_route_station` | **전철노선** — 계통이 지나는 역 순서 (역은 중복 저장하지 않고 순서만) |
| `iw_metro_route_path` | **전철노선** — 계통 구간 곡선 제어점 (선택. 없으면 역 좌표로 곡선 생성) |
| `iw_road` | **도로** — 도로 마스터 (코드(UK)·도로명·짧은이름·대표색/테두리색·공사시작/종료일·공사기간 표기·접속도로·시행사·정렬·공개/삭제) |
| `iw_road_point` | **도로** — 지도에 그린 선형 좌표 (점 순서·위경도, FK CASCADE) |
| `iw_road_site` | **도로** — 사진 매핑 지점 (지점코드 P01…·이름·위경도·주소·접속도로·정렬, FK CASCADE) |
| `iw_road_photo` | **도로** — 현장 사진 (지점·도로 FK CASCADE, **기간대 `period_label`**·촬영일·설명·파일경로·원본명·MIME·용량·정렬) |

**업로드 파일**: DB에는 상대경로만 저장. 실제 파일은 `upload.base.dir` (권장: 웹루트 밖) → 재배포 시에도 보존.

### ⚠ 인덱스 키 길이 (1071 / 1709 오류 예방)

Cafe24 MariaDB 10.1 은 InnoDB `ROW_FORMAT=COMPACT` + `large_prefix OFF` 인 경우가 많아 **인덱스 키 최대 길이가 767바이트**입니다.
utf8mb4 는 문자당 4바이트이므로 **인덱스에 넣는 컬럼은 `VARCHAR(190)` 이하**여야 합니다.

- `1071 Specified key was too long; max key length is 767 bytes` / `1709 Index column size too large`
- 카페24에서 `04_apt_schema.sql` 실행 시 이 오류가 나면 위 규칙을 적용한 최신 버전을 사용하세요.
  (`complex_name VARCHAR(180)`=720B, `complex_slug VARCHAR(160)`=640B 로 조정되어 있습니다.)
- 새 테이블·새 인덱스를 추가할 때도 같은 기준을 지켜 주세요.

### 🚇 전철노선 등록 (관리자)

`/admin/metro/new` 의 **역 목록** 입력란은 한 줄에 한 역씩, `|` 로 항목을 구분합니다.

```
역코드|역명|위도|경도|환승여부|환승정보|지역설명|라벨위치
```

| 항목 | 설명 |
|---|---|
| 역코드 | `D01` 등. 비우면 `S1`, `S2`… 자동 부여 |
| 역명 | 필수 |
| 위도 / 경도 | 필수 (예: `37.5452`, `126.7848`) |
| 환승여부 | `1`/`0` (생략 가능) |
| 환승정보 | `환승명#색상` 을 `;` 로 구분 (예: `5호선 화곡역#996CAC`) |
| 지역설명 | 역 주변 설명 (선택) |
| 라벨위치 | Tailwind 클래스 (비우면 자동 교대 배치) |

- 구간 곡선은 역 사이를 잇는 제어점으로, `iw_metro_path_point` 에 저장되면 화면이 자동으로 부드러운 곡선을 만듭니다. 저장된 값이 없으면 직선으로 표시됩니다.
- 저장 시 역·환승·구간곡선·장래연장 좌표가 **한 트랜잭션에서 함께 교체**됩니다.
- 삭제는 소프트 삭제(`is_deleted=1`, `is_active=0`)이며 공개 API 에서 즉시 제외됩니다.

**노선이 10~100개로 늘어나도** 화면은 `/api/metro/lines` 한 번으로 전부 받아오고, 하단 칩에서 노선별로 켜고 끌 수 있습니다(선택 상태는 브라우저에 저장).

### 🚇 Y자(분기) 노선 — 운행 계통

GTX-D 처럼 **시작점이 두 곳이고 중간에 다시 갈라지는** 노선은 하나의 역 목록으로 표현할 수 없습니다.
그래서 `iw_metro_route`(운행 계통)를 두고, 계통마다 지나는 역 순서만 따로 저장합니다.

```
인천공항 ─┐
          ├─ 김포공항 ─ 부천종합운동장 ─ 여의도 ─ 용산 ─ 삼성 ─┬─ 잠실
(김포발) ─┘                                                    └─ 수서
```

관리자 화면(`/admin/metro/new`)의 **운행 계통(분기)** 입력란:

```
계통코드|계통이름|역코드,역코드,...|배지(선택)
a|인천공항~잠실|G01,G02,G03,G04,G05,G06,G07|A
b|김포~수서|G02,G03,G04,G05,G06,G08|B
```

- **비우면 기존과 동일한 단일 직선 노선**으로 그려집니다(하위 호환).
- 역은 위 *역 목록*에 적은 **역코드**로 지정합니다. 같은 역을 여러 계통에 적으면 그 역에서 갈래가 합쳐집니다(예: 김포공항).
- 화면은 계통마다 선로·열차·전광판을 따로 만들고, **공유역 마커는 한 번만** 그립니다.
- 하단 노선 칩은 계통이 여러 개여도 **노선 1개**로 묶여 표시되고(`분기 2개` 표시), 켜고 끄면 계통이 함께 전환됩니다.
- 공개 API `/api/metro/lines` 는 노선마다 `routes` 배열을 내려줍니다. 각 계통은 `stations`(노선 전체 역 목록의 **인덱스**)와 `mids`(구간 제어점)를 가집니다. 계통이 없으면 `routes: null`.

예시 데이터: `database/09_metro_gtxd_demo.sql` (인천공항·김포 합류 → 삼성 분기 → 잠실/수서)

### 🔑 카카오 지도 키 — `/admin/metro` 한 화면에서 관리

지도 API 키는 **`/admin/metro` (전철노선 관리) 화면의 "카카오 지도 API 키" 패널**에서 등록·변경·삭제합니다.
`/admin/settings` 는 `전철노선 관리` 화면으로 안내하는 링크만 둡니다.

- 저장 즉시 반영됩니다(서버 재시작 불필요).
- 값은 DB `iw_site_config` 의 `network.kakao.javascript.key` 에만 저장되고, **소스·WAR 파일에는 남지 않습니다.**
- 읽기 우선순위: `-DKAKAO_JS_KEY` / 환경변수 `KAKAO_JS_KEY` → **관리자 화면 저장값(DB)** → `$CATALINA_BASE/conf/network.properties` → classpath
- 카카오 콘솔 → **플랫폼 → Web → 사이트 도메인**에 운영 도메인(`https://salzip.kr`)이 등록되어 있어야 지도가 뜹니다.

### 🗺️ 지도 편집 — 관리자로 로그인한 사람만

`/network` 화면의 편집 도구는 **관리자 세션이 있을 때만** 화면에 나타납니다.
권한이 없으면 **편집 아이콘 자체가 렌더링되지 않고**(`html.iw-guest` 로 초기 차단), 편집 함수 진입도 막힙니다.
비로그인 방문자는 기존과 똑같이 읽기 전용입니다.

| 기능 | 조작 |
|---|---|
| **신규 노선 그리기 → DB 저장** | [역 찍기] → 지도 클릭으로 역 추가 → 이름 입력 → **[노선 완성]** → 서버(DB)에 즉시 저장 후 새로고침 |
| 역 위치 변경 | 역 클릭 → [위치 편집 (끌기 · 더블클릭)] → 마커 끌기 / 지도 더블클릭 / 좌표 입력 → [저장] |
| 역 이름 변경 | 역 클릭 → [위치 편집] → 이름 입력 → [변경] |
| 역 신규 생성 | 역 클릭 → [이 역 뒤에 역 추가] → 지도 클릭 → 이름 입력 |
| 역 삭제 | 역 클릭 → [이 역을 서버에서 삭제] (역 2개 미만이면 차단) |
| 분기(합쳐짐) 역 지정 | 역 클릭 → 계통 체크박스에서 2개 이상 체크 (즉시 저장) |
| 분기 계통 새로 만들기 | 역 클릭 → [↓ 뒤로 분기] / [↑ 앞으로 분기] |
| 카카오 지도 Key 등록 | `/admin/metro` → **카카오 지도 API 키** 패널 → [키 저장] / [키 삭제] |

> 지도 위의 **[지도 관리자] 플로팅 버튼은 제거**되었습니다. 관리자 도구는 역 카드 안에서만 동작합니다.

**API** (모두 `/admin/metro/map/*` — AdminAuthFilter + CsrfFilter 자동 적용)

| Method | Path | 설명 |
|---|---|---|
| GET | `/admin/metro/map/lines` | 관리자용 노선 JSON (역 `sid`·계통 `rid`·`routeIds` 포함) |
| POST | `/admin/metro/map/line/create` | **신규 노선 생성** `{name, color, colorDark, stations:"이름@위도@경도;…"}` |
| POST | `/admin/metro/map/station/move` | `{stationId, lat, lng}` |
| POST | `/admin/metro/map/station/rename` | `{stationId, name}` |
| POST | `/admin/metro/map/station/create` | `{lineId, afterStationId, lat, lng, name}` |
| POST | `/admin/metro/map/station/delete` | `{stationId}` |
| POST | `/admin/metro/map/station/routes` | `{stationId, routeIds:"1,2"}` |
| POST | `/admin/metro/map/segment/points` | **선로 조정** `{lineId, segmentIndex, points:"위도,경도;…"}` (빈 값이면 직선 복원) |
| POST | `/admin/metro/map/branch` | `{lineId, stationId, side:"tail"\|"head"}` |
| POST | `/admin/metro/map/kakao` | `{key}` 또는 `{mode:"clear"}` |

### 🛣️ 도로 지도 편집 — 관리자만 (전철노선과 동일한 권한 조건)

`/road` 화면의 도로 편집 도구도 `/network` 와 **똑같은 관리자 조건**(세션 `loginAdmin` → `IS_ADMIN`)에서만 열립니다.
비로그인 방문자는 `html.iw-guest` 로 편집 버튼(`도로 그리기` · `사진 지점` · `독립 지점`)이 처음부터 숨겨지고,
쓰기 API(`/admin/road/map/*`, `/admin/road/photo/upload`)는 `AdminAuthFilter` + `CsrfFilter` 가 302(로그인) / 403 으로 막습니다.

| 기능 | 조작 |
|---|---|
| **도로 정보 수정** | 지도에서 도로 클릭 → [정보 수정] → 도로명·공사기간·접속도로·시행사·설명 저장 |
| **등록된 도로 선형 변경** | 도로 클릭 → [선형 다시 그리기] → 기존 선형이 점으로 미리 채워짐 → 점 추가(클릭)·[되돌리기] → [저장] (저장 시 기존 선형 교체) |
| **사진 지점(도로 소속)** | [사진 지점] → 도로 선택 후 지도 클릭 → 지점 생성 → 지점 패널에서 사진 업로드 |
| **독립 지점(도로 무관)** | **[독립 지점]** → 도로 선택 없이 지도 클릭 → 지점 생성(`roadId 0` → DB `road_id NULL`) → 동일한 지점 패널에서 사진 업로드·수정·삭제 |
| 지점 위치 이동 | 관리자면 마커를 끌어 이동(드래그 종료 시 자동 저장) |
| 사진 보기 | 마커/목록 클릭 → 기간대별 썸네일 → 전체 화면 뷰어 |

- 독립 지점은 `database/11_road_standalone_site.sql` (`iw_road_site.road_id`, `iw_road_photo.road_id` → **NULL 허용**) 적용 후 사용할 수 있습니다.
- JSON 응답에 **최상위 `sites` 배열**(도로에 속하지 않는 독립 지점)이 추가되고, 지점 코드는 독립 지점 범위에서 `P01…` 로 따로 매겨집니다.
- 공개 API `/api/road/roads` · 관리자 API `/admin/road/map/roads` 모두 `sites` 를 포함하며, 독립 지점의 사진도 `/admin/road/photo/upload` (`siteId`) 로 동일하게 업로드됩니다.

### 🛣️ 도로 지도 편집 API (`/admin/road/map/*`, 관리자 전용)

| METHOD | 경로 | 설명 |
|---|---|---|
| GET | `/admin/road/map/roads` | 관리자용 도로 JSON (roadId·siteId·photoId 포함) |
| GET | `/admin/road/map/site/photos?siteId=` | 한 지점의 사진 JSON |
| POST | `/admin/road/map/road/create` | **지도에서 도로 생성** `{name, color, workPeriod, connectRoad, points:"위도,경도;…"}` |
| POST | `/admin/road/map/road/meta` | 도로 정보 수정 `{roadId, name, shortName, workPeriod, connectRoad, contractor, description, workStart, workEnd}` |
| POST | `/admin/road/map/road/points` | **선형 다시 그리기** `{roadId, points:"위도,경도;…"}` |
| POST | `/admin/road/map/road/delete` | 도로 삭제(소프트) `{roadId}` |
| POST | `/admin/road/map/site/create` | 사진 지점 추가 `{roadId, name, lat, lng, address, connectRoad}` (코드 P01… 자동). **`roadId:0` = 도로 무관 독립 지점** (응답에 `standalone:true`) |
| POST | `/admin/road/map/site/update` | 지점 수정 `{siteId, name, lat, lng, address, connectRoad}` |
| POST | `/admin/road/map/site/move` | **마커 드래그** `{siteId, lat, lng}` |
| POST | `/admin/road/map/site/delete` | 지점 삭제 `{siteId}` (사진 파일도 물리 삭제) |
| POST | `/admin/road/map/photo/update` | 사진 기간대·촬영일·설명 수정 `{photoId, period, takenAt, caption}` |
| POST | `/admin/road/map/photo/delete` | 사진 삭제 `{photoId}` (파일도 삭제) |
| POST | `/admin/road/photo/upload` | **사진 여러 장 업로드** (multipart) — `siteId`, `period`(기간대), `takenAt`, `caption`, `files`(복수) |

도로 사진은 `iw_content_file` 을 쓰지 않고 **전용 `iw_road_photo`** 에 저장합니다(콘텐츠 첨부와 섞이지 않고, 지점 삭제 시 DB CASCADE + 파일 물리 삭제).
업로드 파일은 `road/yyyy/MM/uuid.ext` 로 저장되고 `/media/...` 로 서빙됩니다.

지도 편집은 노선 전체를 다시 쓰지 않고 **역 1줄만 갱신**하므로 역 ID 가 유지되고
계통(분기) 정의가 CASCADE 로 지워지지 않습니다.

**서버 이중 방어** — `/admin/metro/map/*` 는 `AdminAuthFilter`(관리자 세션) + `CsrfFilter` 가
먼저 막고, 서블릿에서도 `adminId(req) <= 0` 이면 `401` 을 돌려줍니다.
화면에서는 `applyStationCoords()` / `appendStationToUserLine()` / `enterEditMode()` /
`enterDrawMode()` 모두 `IS_ADMIN` 가드로 진입 자체를 막습니다.

### 🗺️ 사이트맵 화면 (`/sitemap`) — XML 이 아닌 화면 UI

검색 로봇용 `/sitemap.xml`(XML) 은 **그대로 두고**, 사람이 보는 **사이트맵 지면**을 `/sitemap` 으로 따로 제공합니다.
푸터의 `사이트맵` 링크는 화면(`/sitemap`)으로 연결되고, 헤더의 `<link rel="alternate" type="application/xml">` 은 기존 `/sitemap.xml` 을 유지합니다.

| 영역 | 내용 |
|---|---|
| 분야별 지면 | 활성 카테고리 트리를 **전개 순서(루트 → 하위 → 하위의 하위)** 로 펼친 들여쓰기 목록. 각 줄에 분야명 · 공개 콘텐츠 수(하위 포함 합계) · 모니터링 주제는 🔴 뱃지와 `모니터링` 태그. 링크는 모니터링 주제 → `/topic/{slug}`, 일반 분야 → `/category/{slug}` |
| 최근 콘텐츠 | 최신 공개 콘텐츠 30건 (유형 태그 · 제목 · 게시일) + `전체 소식 더 보기` |
| 사이드바 | 바로가기(홈/전체 소식/시세/전철노선보기/도로보기/통합검색) · 검색엔진용 `/sitemap.xml` 안내 링크 |

**구현**
- `SitemapPageServlet` (`/sitemap`) → `BaseServlet.render(... "sitemap/index")` (공개, 비회원 열람)
- `CategoryService.sitemapTree()` → `SitemapCategory` 평면 목록(`level`, `ownCount`, `totalCount`, `monitoring`, `url`)
  - 직접 연결된 공개 콘텐츠 수는 `ContentDao.countPublishedByCategory()` 한 번의 GROUP BY 쿼리로 집계 (N+1 없음)
  - `totalCount` 는 하위 분야 합계를 재귀로 누적
- 뷰: `WEB-INF/views/sitemap/index.jsp`, 스타일: `style.css` 의 `.sitemap-tree` / `.sitemap-node` / `.sitemap-lv0~2` / `.sitemap-latest`

### 👁️ 노선 표시/숨김 — 잔상 없이

하단 칩에서 노선을 끄면 그 노선의 **모든 레이어**가 지도에서 내려갑니다.

- 본선·글로우·점선(`glow`/`main`/`dash`) → `setMap(null)`
- **주행 궤적(`trail`)** → 경로를 `[]` 로 비우고 `setMap(null)` (애니메이션 프레임이 다시 그리지 못하도록 `setTrail()` 에서도 차단)
- **장래 연장 점선** → `buildVectorBaseMap()` 에서 숨긴 노선은 건너뜀
- 역 마커·열차 마커 → `setVisible(false)` / `setMap(null)`

즉 **활성화된 노선만** 지도에 남습니다.

### 🔎 목록이 100건 이상이어도 빠르게 찾기 (전철 · 도로 공통)

노선/도로가 계속 늘어나면 지도 화면의 좌측 목록에서 원하는 항목을 찾기 어려워집니다.
두 지도 화면 모두 **좌측 패널 상단에 검색·필터 도구**를 두어 이 문제를 해결했습니다.
(기존 선택·그리기·사진 기능은 그대로이며, 순수 UI 개선입니다.)

**전철노선보기 (`/network`)**

| 요소 | 동작 |
|---|---|
| 검색창 | 노선명·짧은이름·배지·계통코드·**역명·역코드**를 공백 구분 AND 로 검색 |
| 역 검색 결과 | 검색어가 역명과 맞으면 목록 위에 최대 6건을 모아 표시, 누르면 그 역으로 이동(`focusStation`) |
| 필터 칩 | `전체` / `표시중` / `숨김` — 기존 `hiddenLineIds`(지도 표시/숨김) 상태를 그대로 사용 |
| **좌측 카드 표시/숨김** | 카드마다 `●`/`○` 토글 — 그 자리에서 노선을 지도에 켜고 끔(`setLineVisible`) |
| 개수 | `전체 N개` 또는 `검색 N / 전체 M개` (계통 단위 집계) |
| 더 보기 | 60건 초과 시 20건씩 추가 표시 |
| 초기화 | 검색어·필터·페이징을 한 번에 되돌림 |
| **하단 [전체 노선] 패널** | 하단 독의 `전체 노선 N` 버튼 → **모든 노선**을 2열 목록으로 표시. 노선별 `●`/`○` 표시/숨김, 노선 선택(누르면 지도 이동), `모두 표시` / `모두 숨김`, 노선명·역명 검색, `ESC` 닫기 |

**하단 탭(`#line-tabs`)은 검색·페이징의 영향을 받지 않습니다** — 항상 전 노선이 가로 스크롤로 남아 있어,
노선이 100건 이상이어도 하단에서도 표시/숨김·선택이 가능합니다.
(상단 좌측 카드만 검색·필터·더보기가 적용됩니다.)

#### 🚆 열차 표시/숨김 (기본값: 열차 다님)

우측 컨트롤 패널의 **`열차 숨기기`** 버튼으로 열차만 끄고 켤 수 있습니다.

| 상태 | 버튼 표시 | 지도 |
|---|---|---|
| **기본 (열차 다님)** | `열차 숨기기` (흰색) | 노선·역·**열차**·주행 궤적(초록) 모두 표시 |
| 열차 숨김 | `열차 보기` (회색, `is-off`) | 노선·역은 그대로, **열차와 주행 궤적만** 숨김 |

- 선택은 `localStorage` (`iw_metro_trains_v1`)에 저장되어 새로고침해도 유지됩니다. 저장값이 없으면 **열차 다님**이 기본입니다.
- 열차를 숨겨도 시뮬레이션은 계속 돌아가며, 다시 켜면 현재 위치부터 이어서 달립니다.
- 열차를 숨기면 **추적 모드가 자동 해제**됩니다(보이지 않는 열차를 따라다니지 않도록).
- 이 옵션은 **노선 표시/숨김과 독립**입니다 — 노선을 켜 둔 채로 열차만 숨길 수 있습니다.

**도로보기 (`/road`)**

| 요소 | 동작 |
|---|---|
| 검색창 | 노선명·짧은이름·배지·계통코드·**역명·역코드**를 공백 구분 AND 로 검색 |
| 역 검색 결과 | 검색어가 역명과 맞으면 목록 위에 최대 6건을 모아 표시, 누르면 그 역으로 이동(`focusStation`) |
| 필터 칩 | `전체` / `표시중` / `숨김` — 기존 `hiddenLineIds`(지도 표시/숨김) 상태를 그대로 사용 |
| 개수 | `전체 N개` 또는 `검색 N / 전체 M개` (계통 단위 집계) |
| 더 보기 | 60건 초과 시 20건씩 추가 표시 |
| 초기화 | 검색어·필터·페이징을 한 번에 되돌림 |

**도로보기 (`/road`)**

| 요소 | 동작 |
|---|---|
| 검색창 | 도로명·짧은이름·도로코드·접속도로·시행사·설명·공사기간을 공백 구분 AND 로 검색 |
| 필터 칩 | `전체` / `사진있음` / `사진없음` / `공사중`(오늘 날짜가 공사기간 안에 있음) |
| 개수 | `전체 N개` 또는 `검색 N / 전체 M개` |
| 더 보기 | 60건 초과 시 20건씩 추가 표시 |
| 초기화 | 검색어·필터·페이징을 한 번에 되돌림 |

- 필터링은 카드를 **새로 만들지 않고 `display` 만 바꾸므로** 선택·전광판·타임라인 등 기존 동작이 변하지 않습니다.
- 60건 이하일 때는 끊지 않고 **전부 표시**해, 기존 화면과 동일하게 보입니다.

### 📱 모바일에서 지도 넓게 보기

상단 컨트롤의 **[⛶ 지도만 보기]** 버튼을 누르면 상단 전광판·하단 탭·편집 패널이 모두 숨고
지도가 전체 화면으로 넓어집니다. 오른쪽 아래 **[패널 보기]** 로 되돌립니다.
선택 상태는 `localStorage`(`iw_metro_maponly_v1`)에 기억되며, 전환 시 `map.relayout()` 으로
지도 크기를 다시 계산합니다. 모바일에서는 전광판 높이도 `22vh` 로 줄여 지도 영역을 확보합니다.

**도로 보기(`/road`) — "지도만 보기"에서 사진 지점 팝업만 단독 표시**

모바일 세로 화면에서는 패널과 사진 지점이 서로 가려지므로, "지도만 보기" 상태에서
지도 위의 **사진 지점을 누르면 그 지점의 사진 지점 팝업(`#site-panel`)만 단독으로** 열립니다.

| 상태 | 화면 |
|---|---|
| `html.iw-maponly` (팝업 닫힘) | 상단 전광판·하단 탭·도로 정보 패널·편집 바 모두 숨김, `#site-panel` 도 숨김 → 지도 전체 화면 |
| `html.iw-maponly.iw-site-open` (지점 선택) | `#site-panel` 만 표시, `[패널 보기]` 버튼은 팝업을 가리지 않도록 숨김 |
| 팝업 닫기(✕ / ESC / 지도 클릭) | `iw-site-open` 제거 → 다시 지도만 보기 상태 |

- 구현: `openSitePanel()` 이 `<html>` 에 `iw-site-open` 클래스를 추가하고, `closeSitePanel()` 이 제거합니다.
  CSS 는 `html.iw-maponly:not(.iw-site-open) #site-panel { display: none !important; }` 로 팝업만 조건부로 엽니다.
- "지도만 보기"로 **들어갈 때**(`setMapOnly(true)`)는 열려 있던 팝업(`iw-site-open`)을 닫아 순수 지도만 보기로 시작합니다.
- 선택 상태는 `localStorage`(`iw_road_maponly_v1`)에 기억되며, 전환 시 `map.relayout()` 으로 지도 크기를 다시 계산합니다.
- 위 동작은 `지도만 보기` 상태에서만 적용되며, 일반(패널 표시) 상태의 기존 화면·동작은 그대로입니다.

### 🔑 전철노선보기 카카오 키 (별도 파일)

`/network` 화면은 카카오 지도 SDK 를 쓰므로 **JavaScript 키**가 필요합니다.
키는 소스·WAR 에 넣지 않고 **서버의 별도 설정 파일**에서 읽어 화면에 주입합니다.

**읽는 순서 (위가 우선)**

| 순위 | 위치 |
|---|---|
| 1 | JVM 옵션 `-DKAKAO_JS_KEY=발급받은키` |
| 2 | 환경변수 `KAKAO_JS_KEY` |
| 3 | JVM 옵션 `-Dimjangwang.network.config=/경로/network.properties` |
| 4 | **`$CATALINA_BASE/conf/network.properties`** ← 권장 |
| 5 | `$CATALINA_BASE/conf/imjangwang.properties` (같은 파일에 넣어도 됨) |
| 6 | `classpath:network.properties` (로컬 개발 전용, **WAR 에는 미포함**) |

**Cafe24 적용**

```properties
# 웹루트가 아닌 conf 폴더에 만듭니다. 예) /home/hosting_users/아이디/tomcat/conf/network.properties
kakao.javascript.key=발급받은_JavaScript_키
```

- 파일을 고치면 **톰캣 재시작 없이 최대 60초 안에** 반영됩니다.
- 실제 키가 든 `network.properties` 는 `.gitignore` 에 등록되어 있어 커밋되지 않습니다.
  (예시 파일은 `src/main/resources/network.properties.example`)
- WAR 빌드 시 `packagingExcludes` 로 `WEB-INF/classes/network.properties` 를 제외합니다.

**카카오 개발자 콘솔 설정 (필수)**

- [내 애플리케이션] > [앱] > [플랫폼 키] > **JavaScript SDK 도메인**에 사이트 도메인(경로 제외)을 등록
  - 예) `https://salzip.kr`, `http://localhost:3000`
- 등록하지 않으면 SDK 가 400 을 반환하고 화면에 키 입력 안내(게이트)가 표시됩니다.
- 키가 없어도 화면 자체는 뜨며, 게이트에서 키를 입력해 지도를 사용할 수 있습니다.

---

## 3. 빌드 & 배포

### 로컬 빌드 (내 PC에서 WAR 만들기)

**준비물은 JDK 8 하나뿐입니다.** Maven 은 저장소에 포함된 `mvnw`(Maven Wrapper)가 자동으로 내려받으므로 설치할 필요가 없습니다.

```bash
git clone https://github.com/choimyungsu/imjangwang.git
cd imjangwang

# Linux / macOS
./mvnw clean package

# Windows (cmd / PowerShell)
mvnw.cmd clean package
```

→ 결과물: `target/ROOT.war` (약 1.8MB)
**파일명을 직접 바꾸지 마세요.** 처음부터 `ROOT.war` 로 만들어지므로 그대로 올리면 `https://salzip.kr/` 로 바로 서비스됩니다.

| OS | JDK 8 설치 |
|---|---|
| Windows | [Adoptium Temurin 8](https://adoptium.net/temurin/releases/?version=8) 설치 후 `JAVA_HOME` 설정 |
| macOS | `brew install --cask temurin@8` |
| Ubuntu/Debian | `sudo apt install openjdk-8-jdk` |

`JAVA_HOME` 이 잡혀 있는지 확인:
```bash
java -version     # openjdk version "1.8.0_xxx" 가 나와야 함
```

> **JDK 8 대신 상위 버전만 있다면?** `source/target 1.8` 로 컴파일하므로 JDK 11/17/21 에서도 그대로 빌드됩니다.
> 단 이때는 `./mvnw clean package -Pstrict8` 을 쓰세요. `--release 8` 로 컴파일해 JDK 8 에 없는 API 사용을 컴파일 단계에서 잡아줍니다.

### 상황별 빌드 명령

| 상황 | 명령 |
|---|---|
| **Cafe24 배포용 (기본값)** | `./mvnw clean package` — Servlet 3.0 / source·target 1.8 |
| JDK 8 API 엄격 검증 (JDK 9+ 로컬) | `./mvnw clean package -Pstrict8` |
| MySQL 드라이버로 빌드 | `./mvnw clean package -Pmysql` |
| Tomcat 10 / 11 (jakarta) | `bash tools/migrate-jakarta.sh && ./mvnw clean package -Pjakarta` |

> Windows 에서는 `./mvnw` 대신 `mvnw.cmd` 를 쓰세요.

**Cafe24 배포**
1. DB 생성 후 `database/01_schema.sql` → `02_initial_data.sql` → `03_indexes.sql` 순서로 실행
2. **접속 정보는 서버에 직접 넣습니다** — WAR 안에는 들어가지 않습니다(개발 PC 비밀번호 유출 방지).
   `db.properties.example` 을 톰캣의 `$CATALINA_BASE/conf/db.properties` 로 복사한 뒤 값 수정 (또는 `DB_URL`/`DB_USER`/`DB_PASSWORD` 환경변수)
3. `target/ROOT.war` 를 Cafe24 Tomcat `webapps/` 에 업로드 → `https://salzip.kr/` 로 바로 서비스
4. **최초 로그인 후 즉시 비밀번호 변경**: `admin` / `Imjangwang!2026`

> **설정을 넣지 않으면 500 이 아니라 503 안내 페이지**가 뜹니다 ("서버 설정이 필요합니다").
> 원인 메시지와 해결 방법 3가지, 읽은 설정 파일 경로가 함께 표시됩니다.
> 설정을 넣고 톰캣만 재시작하면 안내 페이지는 사라집니다.

자세한 절차는 `docs/deployment.md` 참고.

---

## 4. 미구현 / 다음 단계

- 한글 FULLTEXT(ngram) 검색 전환 — 현재는 `LIKE` + 인덱스 (`database/03_indexes.sql` 주석 참고)
- 관리자 2단계 인증(OTP), 관리자 계정 추가 UI
- 이미지 리사이즈/썸네일 자동 생성 (현재 원본 서빙)
- 콘텐츠 예약 발행 UI (스키마·쿼리는 `published_at <= NOW()` 로 이미 지원)
- RSS 피드, 카테고리별 알림
- 통계 대시보드(일별 조회 추이)

---

## 5. 프로젝트 구조

```
imjangwang/
├── pom.xml                            # javax 기본 + -Pjakarta 프로파일
├── database/                          # 01_schema / 02_initial_data / 03_indexes
├── docs/                              # architecture / screen_spec / deployment
├── tools/
│   ├── make_thumbnails.py             # 자체 제작 SVG 썸네일 생성
│   └── migrate-jakarta.sh             # Tomcat 10+ 전환
└── src/main/
    ├── java/kr/salzip/imjangwang/
    │   ├── controller/                # Home·News·Category·Content·Search·Sitemap·Robots·Media·Apt·Network
    │   │   └── admin/                 # Login·Dashboard·CategoryManage·ContentManage·Upload·Settings
    │   ├── service/                   # Content·Category·Auth·FileStorage·Apt
    │   ├── dao/                       # SQL 은 여기에만 존재
    │   ├── model/                     # Category·Content·ContentFile·ContentLink·Tag·Admin·History·AptComplex·AptTrade
    │   ├── filter/                    # Encoding·SecurityHeader·AdminAuth·Csrf·SetupGuard
    │   └── util/                      # AppConfig·Db·WebUtil·Pager·CsrfUtil·YoutubeUtil·HtmlSanitizer·NetworkConfig
    └── webapp/
        ├── index.jsp                  # → /home 포워딩
        ├── assets/{css,js,images}
        └── WEB-INF/views/{common,home,category,content,search,apt,admin,error}
            ├── network/network-kakao.html   # 전철노선보기 원본 (서블릿이 키 주입 후 서빙)
            └── network/road-kakao.html      # 도로보기 원본 (서블릿이 키·관리자 정보 주입 후 서빙)
```

---

## 자료 메뉴 (`/archive`, 관리자 `/admin/docs`)

지역 개발 관련 문서·지침·고시 같은 **HTML 형태 자료를 폴더 트리로 정리해 열람하는 아카이브**입니다.

- **화면 구성**: 좌측 약 20% (`aside.docs-tree`, sticky 트리) · 우측 약 80% (`section.docs-main`, 자료 본문/목록). 900px 이하에서는 1단으로 접힘.
- **폴더 트리**: `iw_doc_folder` 자기참조(N단계). 관리자만 CRUD 가능 (`/admin/docs`) — 하위 폴더 추가, 이름·설명·정렬·공개/숨김, 삭제 시 **하위 트리까지 soft delete**. `depth` 는 저장 시 자동 계산.
- **자료**: `iw_doc.folder_id` (폴더 삭제 시 소프트 삭제된 폴더는 공개 트리에서 제외). 상태 `PUBLISHED` / `DRAFT` / `PRIVATE`, 공개 화면은 `PUBLISHED` 만 노출.
- **HTML 업로드/편집**: 서버 업로드 없이 브라우저 `FileReader` 로 `.html` 파일을 읽어 편집창(textarea)에 삽입하고, 제목이 비어 있으면 `<title>` 에서 자동 채움. 이후 자유롭게 편집.
- **미리보기 / 비주얼 편집**: `Shadow DOM` 으로 사이트 CSS 간섭 없이 미리보기, `contentEditable` 로 직접 편집하면 textarea 로 되돌려 반영.
- **저장 시 정규화 (문서형)**: `HtmlSanitizer.cleanDoc()` — 업로드한 HTML 문서의 **`<style>` · `class` · `id` · 인라인 `style` 을 유지**(디자인 보존)하되 `script`/`iframe`/`on*`/`javascript:`/CSS `expression()`/`@import` 는 제거하고 **하나의 완결된 HTML 문서**(`<!DOCTYPE html>…<head><style>…</style></head><body>…</body></html>`)로 정리합니다. (기사형 본문은 기존 `clean()` 그대로)
- **본문 렌더링은 iframe 격리**: 문서의 `<style>` 이 사이트 CSS 와 섞이지 않도록 공개 화면은 `<iframe class="doc-frame" src="/archive/frame?doc=ID">` 로 본문을 띄웁니다(`DocsServlet` 에 `/archive/frame` 추가, CSP `frame-src 'self'` 허용). `docs-tree.js` 가 같은 출처 iframe 의 `scrollHeight` 로 높이를 자동 맞춥니다. 과거 저장분(문서형이 아닌 조각)은 기본 타이포그래피로 감싸 표시합니다.
- **편집 미리보기**: `<style>` 내용을 Shadow DOM 안으로 옮겨 `html/body/:root` 선택자를 `#doc-preview-root` 로 치환해 실제 문서 디자인 그대로 미리보기. 비주얼 편집은 문서형이면 `<body>…</body>` 안쪽만 되돌려 써서 `<head>` 의 `<style>` 을 잃지 않습니다.
- **공개 URL 은 `/archive`** — `/docs` 는 Tomcat 기본 문서 웹앱(`webapps/docs`)과 겹쳐 302 로 튕기므로 이름을 바꿨습니다. 관리자 URL 은 `/admin/docs` 그대로입니다.
- 관련 파일: `database/12_docs_schema.sql`, `controller/DocsServlet.java`, `controller/admin/AdminDocsServlet.java`, `service/DocsService.java`, `dao/DocFolderDao.java`, `dao/DocDao.java`, `model/DocFolder.java`, `model/Doc.java`,
  뷰 `WEB-INF/views/docs/index.jsp` · `views/admin/docs-list.jsp` · `docs-form.jsp` · `docs-folder-form.jsp`, 스타일 `style.css` 의 `.docs-*` / `.doc-*` / `.iwtree*` 블록, 스크립트 `assets/js/docs-tree.js`.

### 폴더 트리 UI (`.iwtree` 컴포넌트 — `assets/js/docs-tree.js`)
- 평면 데이터(`ul.iwtree-src > li[data-id][data-parent][data-name][data-count][data-active]`)를 읽어 **중첩 트리**로 렌더 — 폴더 아이콘(SVG) · 점선 연결선(`.iwt-children` + `::before` 가지) · ▶/▼ 접기 화살표(`.iwt-toggle`).
- **관리자 툴바**: `+`(추가, 선택 폴더 있으면 그 하위로) · 연필(수정) · 휴지통(삭제, 하위 포함 확인창 → 토큰 POST) · 모두 펼치기 · 모두 접기 + `폴더 검색`.
- **선택/검색**: 라벨 클릭 = 선택(파란 강조) → 오른쪽 자료 목록을 선택 폴더(하위 포함)로 JS 필터(`tr[data-doc-folder]`), 상단에 「…만 표시 / 전체 보기」 안내바.
- **공개 화면**: 라벨 클릭 = `/archive?folder=ID` 이동, 검색창은 「폴더 검색」 (`iwtree-toolbar-plain`).

---

## 6. 사용 가이드 (관리자)

1. `/admin/login` → 로그인
2. **카테고리 관리**: 분야(1단계) → 지역/노선(2단계) → 모니터링 주제(3단계). 주제에는 "모니터링" 체크
3. **콘텐츠 관리 → 새 콘텐츠**:
   - 유형 선택 → 제목/요약/본문 입력
   - 카테고리 **복수 선택** (첫 번째가 대표)
   - 파일 드래그앤드롭 업로드 → 자동 저장 후 연결
   - 유튜브 URL 입력 시 영상 ID 자동 추출
   - 상태를 `게시` 로 저장 → 공개 화면 즉시 반영
4. 모든 등록·수정은 **변경 이력**으로 남아 `/topic/...` 하단 타임라인에 표시됩니다.

---

## 7. 라이선스 / 자산

- 썸네일 19종은 `tools/make_thumbnails.py` 로 생성한 자체 제작 SVG (외부 스톡 이미지 미사용)
- 콘텐츠 본문의 예시 데이터는 개발용 시드이며 실제 운영 시 교체 필요

### 폴더 트리 — jsTree 로 전환 (요청 #32)
- 좌측 폴더 트리를 **jsTree 3.3.16** (jQuery 3.7.1) 로 렌더합니다. CSP(`script-src 'self'`) 때문에 CDN 이 막히므로 **로컬 벤더링**했습니다:
  - `assets/vendor/jquery-3.7.1.min.js`, `assets/vendor/jstree/jstree.min.js`, `assets/vendor/jstree/themes/default/style.min.css` (+ `32px.png`, `40px.png`, `throbber.gif`)
  - 두 레이아웃(`common/header.jsp`, `admin/layout-head.jsp`)에서 `${not empty docsTreeJson}` 일 때만 로드합니다.
- **JSON API** (`DocsApiServlet`): `GET /api/docs/tree?mode=public|admin` (jsTree 중첩 노드: `id, text, state, a_attr[data-count,title], children`), `GET /api/docs/list?mode=public|admin&folder={id}`. `mode=admin` 은 관리자 세션(`loginAdmin`) 필수(없으면 403 JSON).
- **공개 화면(/archive)**: 노드를 선택하면 오른쪽 `#docsListBody` 를 AJAX 로 다시 그립니다(폴더명·건수·설명·`.doc-list`). `history.pushState` 로 `?folder=ID` 동기화, `popstate` 처리. 자료 1건 보기(`?doc=`)와 iframe 본문은 그대로.
- **관리자 화면(/admin/docs)**: 노드 선택 시 `tr[data-doc-folder]` 행을 하위 폴더 포함으로 필터(기존 툴바 추가·수정·삭제·펼침·접힘 연동), 검색은 jsTree search 플러그인(`show_only_matches`).
- `#docsJstree` 컨테이너 집합 JS: `assets/js/docs-jstree.js` (CSP 때문에 jsTree `worker:false`, iframe 높이 자동 맞춤 포함). `assets/js/docs-tree.js`(이전 `.iwtree` 컴포넌트)는 더 이상 페이지에서 로드하지 않습니다.

### 폴더 트리 — 아이콘 축소 + 20/80 가로 배치 유지 (요청 #33)
- **아이콘 아주 작게**: jsTree 기본 24px 스프라이트를 쓰지 않고 `#docsJstree` 전용 CSS 로 다시 정의했습니다.
  - 노드 한 줄 `min-height:21px / line-height:21px`, 들여쓰기 14px
  - 접기 화살표 `.jstree-ocl` 14px — 스프라이트 대신 CSS 삼각형(`::before`, 펼침 시 90° 회전)
  - 폴더 아이콘 `.jstree-themeicon` 13×10px — 인라인 SVG(데이터 URI) 폴더, `background-image:none`
  - 점선 연결선은 `32px.png` 스프라이트 대신 `.jstree-node::before/::after` 의 `1px dotted #c3c7ce` 로 그림(마지막 자식은 `bottom:50%` 로 ㄴ자)
  - 자료 수 배지 `10px` (`a_attr[data-count]` → `::after`)
- **좁은 화면에서도 트리 20% / 목록 80%**: `@media (max-width: 900px)` 에서 기존에는 `.docs-layout` 이 1단(`minmax(0,1fr)`)으로 접혀 목록이 트리 **아래**로 내려갔으나, 이제 `.docs-layout`·`.docs-admin-grid` 모두 `minmax(120px, 20%) minmax(0, 1fr)` / `gap:14px` 를 유지해 **한 화면 영역 안에서 좌우 배치**됩니다. (`.docs-tree` 는 `position:static`, 트리 높이는 `max-height: calc(100vh - 260px)` 로 제한)

### 자료 화면 3단 구성 — 트리 / 목록 / 본문을 한 화면에 (요청 #34)
- **좌→우**: ① 폴더 트리(약 20%) ② 선택한 폴더의 자료 목록 ③ 자료 본문. ②③ 은 오른쪽 `.docs-list-pane` / `.docs-viewer` 로 **같은 화면 영역 안에서 나란히** 놓이며, 각각 좁게(목록) · 넓게(본문) 로 분할됩니다.
- **목록을 누르면 바로 본문**: 목록의 `a[data-doc-link]` 클릭을 가로채(새로고침 없이) `GET /api/docs/doc?id={id}` 로 메타(제목·폴더·수정일·조회수·출처)를 받고, 본문 iframe(`/archive/frame?doc=ID`) 소스만 바꿔 같은 화면에 표시합니다. `history.pushState('?doc=ID')` 로 주소만 동기화하고 `popstate` 도 처리합니다.
  - `DocsService.docJson(docId)` — 공개 자료 1건 메타 JSON(없거나 비공개면 `null` → **404**). 이 호출에서 `increaseView` 로 조회수가 1 증가한 값이 응답에 담깁니다.
  - `DocsApiServlet` 에 `/api/docs/doc` 추가(같은 서블릿, `docs-mode` 인증 규칙 동일).
  - 본문 패널은 `<div class="docs-viewer" id="docsViewer" hidden>` 이며, `.docs-split.is-open` 일 때만 목록(30%) + 본문(70%) 2열이 됩니다. 자료 목록만 볼 때는 `.docs-split` 이 1열(전체 폭)입니다.
  - `docs/index.jsp` 는 자료 1건 보기(`?doc=`)에서도 서버에서 같은 폴더의 목록을 함께 렌더하고, 활성 항목에 `.is-active` 를 답니다. `?doc=` 없이 열면 본문 패널은 숨김 상태입니다.
  - 목록 제목(`a`)은 `href="/archive?doc=ID"` 를 유지해 JS 가 없어도 동작합니다(새 창/새 탭 열기는 그대로).
- `DocsServlet` 의 `?doc=` 분기에도 `docs`(같은 폴더의 공개 자료 목록) attribute 를 설정합니다.

### 읽기 모드 — 목록을 접고 본문을 넓게 (요청 #35)
- 3단(트리 20% | 목록 30% | 본문 70%) 이라 본문이 좁다는 요청에 따라, 자료를 **클릭하면 목록 패널을 접고** 본문이 오른쪽 영역 전체(약 80%)를 쓰도록 바꿨습니다. 이제 화면은 **트리 20% | 본문 80%** 2단입니다.
  - CSS: `.docs-split.is-open > .docs-list-pane { display: none; }` — `.docs-split.is-open` 은 본문만 남아 1열 전체 폭.
  - 본문 상단 **`doc-view-bar`**: `≡ 목록`(목록으로) · `← 이전` / `다음 →` · `↔ 넓게 보기`.
- **이전 / 다음**: 목록 DOM(`#docsListBody .doc-list-item[data-doc-id]`)의 순서를 이용해 `syncNav(docId)` 가 이전·다음 링크(`/archive?doc=ID`)를 채웁니다. 클릭하면 `openDoc()` 으로 AJAX 전환(페이지 이동 없음).
- **넓게 보기(집중 모드)**: `#docViewFocus` 토글 → `#docsLayout.is-focus` (`.docs-layout.is-focus > .docs-tree { display:none }`) 로 **폴더 트리까지 접어** 본문이 화면 전체 폭을 씁니다. `aria-pressed`·버튼 라벨(`↔ 보통 보기`)도 동기화. 목록으로 돌아가면 자동 해제.
- `?doc=ID` 로 바로 들어와도 같은 읽기 모드(목록 접힘 + 이전/다음)로 열립니다.

### 자료(iw_doc) 노출 옵션 — 메인 노출 / 헤드라인 / 공지 (요청 #37)
콘텐츠(`iw_content`)에만 있던 노출 옵션 3종을 **자료(iw_doc)에도** 추가했습니다.

- **DB**: `database/13_docs_exposure.sql` — `iw_doc` 에 `is_featured`(헤드라인), `is_notice`(공지), `is_main`(메인 노출) `TINYINT NOT NULL DEFAULT 0` 컬럼과 `idx_doc_exposure` 인덱스 추가. 기본값 0 이므로 기존 자료·기존 동작은 그대로입니다.
- **모델/DAO**: `Doc` 에 `featured/notice/main` 필드, `DocDao` 의 COLS/LIST_COLS·매퍼·insert/update 에 반영.
  - 공개 목록 정렬: `is_featured DESC, is_notice DESC, is_main DESC, sort_order ASC, doc_id DESC` (헤드라인 → 공지 → 메인 노출 우선).
  - 노출 조회용: `findHeadlineDoc()`, `findNoticeDocs(limit)`, `findMainDocs(limit)` — 공개(PUBLISHED)·미삭제 자료만.
- **서비스**: `DocsService.headlineDoc()` / `noticeDocs(limit)` / `mainDocs(limit)` / `homeDocs(limit)` (헤드라인 → 공지 → 메인 노출 순, 중복 제거).
- **관리자 화면**
  - `/admin/docs/new`·`/admin/docs/edit` — "기본 정보" 패널에 **노출 옵션** 체크박스(메인 노출 `isMain` / 헤드라인 `isFeatured` / 공지 `isNotice`) 추가. 파라미터 이름은 콘텐츠 화면과 동일합니다.
  - `/admin/docs` 목록 제목 옆에 `헤드라인` · `공지` · `메인` 배지 표시.
  - `AdminDocsServlet.saveDoc` 에서 `bool(req,"isMain"/"isFeatured"/"isNotice")` 를 읽어 저장합니다.
- **공개 화면**
  - 메인(`/home`)에 **자료 영역**(`#home-docs`) 추가 — 노출 옵션이 하나라도 지정된 공개 자료만 최대 6건 표시(배지 + 제목 + 요약 + 폴더·수정일). 지정된 자료가 없으면 이 영역은 나타나지 않아 기존 메인 디자인은 그대로입니다.
  - `/archive` 목록(`docs/index.jsp`·`docs-jstree.js`)에도 같은 배지를 표시하고, JSON(`/api/docs/list`, `/api/docs/doc`)에 `featured`/`notice`/`main` 필드를 포함했습니다.
