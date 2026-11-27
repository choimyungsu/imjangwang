# 배포 가이드 (Cafe24 Tomcat)

## 0. 사전 확인 (개발 착수 전 필수)

Cafe24 관리자에서 아래 값을 확인해야 `pom.xml`·JDBC 드라이버·URL Rewrite 전략을 확정할 수 있습니다.

| 항목 | 확인 위치 | 영향 |
|---|---|---|
| Tomcat 버전 | 호스팅 관리 > 서버 정보 | 9 이하 → `javax` / 10 이상 → `jakarta` |
| JDK 버전 | 동일 | 8 / 11 / 17 — `maven.compiler.release` |
| MySQL 버전 | DB 관리 | 드라이버·문법 |
| DB 호스트/DB명/계정 | DB 관리 | `db.properties` |
| DB 접근 IP | DB 관리 | 외부 접속 시 허용 IP 등록 |
| WAR 배포 방식 | 호스팅 관리 | FTP 업로드 / 자동 배포 |
| 업로드 가능 경로 | 호스팅 관리 | `upload.base.dir` 절대경로 |
| 도메인·SSL | 도메인 관리 | `site.base.url`, HTTPS 리다이렉트 |

## 1. DB 준비

```bash
mysql -h <HOST> -u <USER> -p <DBNAME> < database/01_schema.sql
mysql -h <HOST> -u <USER> -p <DBNAME> < database/02_initial_data.sql
mysql -h <HOST> -u <USER> -p <DBNAME> < database/03_indexes.sql
```

확인:
```sql
SHOW TABLES;                          -- 12개 (iw_*)
SELECT COUNT(*) FROM iw_category;     -- 22
SELECT COUNT(*) FROM iw_content;      -- 18
```

## 2. 접속 정보 설정

**방법 A — 파일 (간단)**
```bash
cp src/main/resources/db.properties.example src/main/resources/db.properties
# db.url / db.user / db.password 수정
```
`db.properties` 는 `.gitignore` 에 포함되어 커밋되지 않습니다.

**방법 B — 환경변수 (권장)**
`DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_DRIVER`, `UPLOAD_BASE_DIR`
→ `AppConfig` 가 환경변수를 파일보다 우선 적용합니다.

```bash
# Tomcat setenv.sh 예시
export CATALINA_OPTS="$CATALINA_OPTS \
  -DDB_URL='jdbc:mysql://localhost:3306/DBNAME?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Seoul' \
  -DDB_USER=USER -DDB_PASSWORD=PASS \
  -DUPLOAD_BASE_DIR=/home/hosting_users/ACCOUNT/www/upload"
```

## 3. 빌드

```bash
mvn clean package                     # javax (Tomcat 8.5/9)
# Tomcat 10+ :
bash tools/migrate-jakarta.sh && mvn clean package -Pjakarta
# JDK 17 :
mvn clean package -Dmaven.compiler.release=17
```

산출물: `target/imjangwang.war`

## 4. 업로드

1. FTP/SFTP 로 Cafe24 Tomcat `webapps/` 에 업로드
   - 컨텍스트 루트(`https://salzip.kr/`)로 서비스하려면 **`ROOT.war`** 로 이름 변경
   - 하위 경로(`https://salzip.kr/imjangwang/`)라면 `imjangwang.war` 유지
2. Tomcat 재시작 (호스팅 관리 화면 또는 `shutdown.sh` / `startup.sh`)
3. 로그 확인: `logs/catalina.out` 에 `[imjangwang] 커넥션 풀 초기화 완료`

## 5. 업로드 디렉터리 (중요)

WAR 내부 `upload/` 에 저장하면 **재배포 시 파일이 사라집니다.** 반드시 외부 경로를 지정하세요.

```properties
# db.properties
upload.base.dir=/home/hosting_users/ACCOUNT/www/upload
```

미지정 시 `$CATALINA_BASE/imjangwang-upload` 를 사용합니다.
백업 대상: **DB 덤프 + 이 디렉터리**.

## 6. 최초 로그인 / 보안 조치

- 계정: `admin` / `Imjangwang!2026`
- 로그인 직후 **`/admin/settings` → 비밀번호 변경** 필수
- `database/02_initial_data.sql` 을 운영 DB 에 그대로 실행하면 예시 콘텐츠가 함께 들어갑니다. 운영에서는 `iw_admin` INSERT 와 `iw_site_config` 만 사용하고 콘텐츠 부분은 제외하세요.

## 7. 도메인 / SSL

- 도메인 `salzip.kr` 을 Cafe24 호스팅에 연결 (A 레코드 또는 Cafe24 네임서버)
- SSL 인증서 적용 후 80 → 443 리다이렉트
- `site.base.url=https://salzip.kr` 로 설정 (sitemap·OG 태그에 사용)
- 검색엔진 등록: `https://salzip.kr/sitemap.xml`, `https://salzip.kr/robots.txt`

## 8. 배포 후 체크리스트

| 항목 | 기대 결과 |
|---|---|
| `/` | 헤드라인 노출, 이미지 표시 |
| `/news`, `/category/road`, `/topic/gtx-b`, `/content/1` | 200 |
| `/search?q=검단` | 결과 목록 |
| `/admin/login` | 로그인 폼, `X-Robots-Tag: noindex` 헤더 |
| 미인증 `/admin/dashboard` | 302 → 로그인 |
| 콘텐츠 등록 + 이미지 업로드 | 공개 화면 즉시 반영 |
| 재배포 후 | DB 데이터·업로드 파일 유지 |
| 모바일(360px) | 카드형 레이아웃, 가로 스크롤 없음 |

## 9. URL Rewrite

현재 URL 은 Servlet 매핑(`/category/*`, `/topic/*`, `/content/*`, `/search`)만으로 동작하므로 **Rewrite 없이도 정상 동작**합니다.
`.html` 확장자나 완전한 pretty URL 이 필요할 때만 `WEB-INF/web.xml` 대신 `WEB-INF/urlrewrite.xml`(Tuckey) 을 추가하세요.
