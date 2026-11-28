# 배포 가이드 (Cafe24 Tomcat)

## 0. 대상 서버 환경 (확정)

이 프로젝트는 아래 Cafe24 환경에 맞춰 빌드·검증되었습니다.

| 항목 | 확정값 | 코드 반영 |
|---|---|---|
| WAS | **Tomcat 8.5.x** | `web.xml` → `version="3.0"` (4.0 은 Tomcat 9+ 전용, 8.5 에서 기동 실패) |
| Servlet | **3.0** | `javax.servlet-api:3.0.1` (provided) |
| JSP | **2.3** | `javax.servlet.jsp-api:2.3.3` (provided) |
| JDK | **8** | `maven.compiler.source/target = 1.8` |
| DB | **MariaDB 10.1.x** | `org.mariadb.jdbc:mariadb-java-client:2.7.12` / `jdbc:mariadb://` |
| 문자셋 | **UTF-8 / utf8mb4** | DB·테이블·커넥션·JSP·필터 4중 고정 |

### Servlet 3.0 제약으로 제거한 API

Tomcat 8.5 는 내부적으로 Servlet 3.1 을 구현하지만, 3.0 API 로 컴파일해 3.1 전용 API 사용을 원천 차단했습니다.

| 제거한 API | 대체 구현 |
|---|---|
| `Part.getSubmittedFileName()` (3.1) | `util/MultipartUtil` — `Content-Disposition` 직접 파싱 (RFC 5987 `filename*=UTF-8''` 지원, 한글 파일명 보존) |
| `HttpServletResponse.setContentLengthLong(long)` (3.1) | `MediaServlet.setLength()` — `setContentLength(int)`, 2GB 초과 시 헤더 생략 |

### 타임존 주의 (필수)

DB 세션 타임존과 JVM 타임존이 다르면 **발행한 콘텐츠가 즉시 404** 가 됩니다
(`published_at` 이 미래로 기록되어 `published_at <= NOW()` 조건이 항상 거짓).
`AppConfig` 가 커넥션 생성 시 `SET time_zone = '+09:00'` 을 실행해 자동으로 맞춥니다.
서버가 UTC 라면 `db.session.timezone` 설정으로 조정하세요.

| 항목 | 확인 위치 | 비고 |
|---|---|---|
| DB 호스트/DB명/계정 | DB 관리 | `db.properties` |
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

> **★ WAR 안에는 DB 접속 정보가 들어가지 않습니다.**
> `pom.xml` 이 `WEB-INF/classes/db.properties` 를 패키징에서 제외합니다(`packagingExcludes`).
> 개발 PC 의 비밀번호가 운영 서버로 배포되어 500 이 나는 사고를 막기 위한 것입니다.
> 따라서 **운영 서버에서 설정을 직접 넣어 주어야 합니다.**

**방법 A — 톰캣 conf 폴더 (권장)**
```bash
cp db.properties.example $CATALINA_BASE/conf/db.properties
vi $CATALINA_BASE/conf/db.properties     # db.url / db.user / db.password 수정
# Tomcat 재시작. WAR 는 그대로 두어도 됩니다.
```
WAR 를 다시 올려도 설정이 유지됩니다.

**방법 B — 환경변수 / 시스템 프로퍼티**
`DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_DRIVER`, `UPLOAD_BASE_DIR`

```bash
# Tomcat setenv.sh 예시
export CATALINA_OPTS="$CATALINA_OPTS \
  -DDB_URL='jdbc:mariadb://localhost:3306/DBNAME?useUnicode=true&characterEncoding=UTF-8' \
  -DDB_USER=USER -DDB_PASSWORD=PASS \
  -DUPLOAD_BASE_DIR=/home/hosting_users/ACCOUNT/www/upload"
```

**방법 C — 임의 경로의 파일 지정**
```bash
export CATALINA_OPTS="$CATALINA_OPTS -Dimjangwang.config=/home/hosting_users/ACCOUNT/db.properties"
```

**읽는 순서 (앞이 우선)**
1. 시스템 프로퍼티 `-DDB_URL=...`
2. 환경변수 `DB_URL=...`
3. `-Dimjangwang.config` → `$CATALINA_BASE/conf/db.properties` → `$CATALINA_BASE/conf/imjangwang.properties`
4. classpath `db.properties` (로컬 개발 전용, WAR 미포함)

### Access denied (에러 1045) 가 날 때

```
(conn=...) Access denied for user 'salzip'@'183.111.199.216' (using password: YES)
```

**네트워크는 정상이고 MariaDB 인증 단계에서 거부된 것**입니다. 500 이 아니라 접속 실패이므로 코드 문제가 아닙니다.
서버에서 한 번에 확인하세요:

```bash
bash tools/check-db.sh                                    # $CATALINA_BASE/conf/db.properties 사용
bash tools/check-db.sh /경로/db.properties                  # 특정 파일 지정
```

| 확인 항목 | 조치 |
|---|---|
| `'user'@'IP'` 의 IP 가 낯설다 | 웹서버와 DB 가 **같은 서버**인데 `db.url` 에 외부 도메인/IP 를 적은 경우. `localhost` 로 변경 |
| 비밀번호 불일치 | 호스팅 DB 관리 화면에서 비밀번호 재설정 → 복사-붙여넣기 (앞뒤 공백 주의) |
| 비밀번호에 한글/특수문자 | `db.password.charset=UTF-8` 추가 |
| `1044` | 계정은 있으나 DB 권한 없음 → 호스팅 화면에서 권한 부여 |
| `1130` | 이 호스트에서 접속 불가 → 접속 허용 IP 추가 |

실패 상세는 톰캣 로그(`logs/catalina.out`)에도 남습니다:
```
SEVERE [imjangwang] DB 접속 실패
SEVERE [imjangwang]   설정 파일 : /.../conf/db.properties
SEVERE [imjangwang]   사용자    : salzip
SEVERE [imjangwang]   비밀번호  : 설정됨 (길이 9)
SEVERE [imjangwang]   에러코드  : 1045 / SQLSTATE 28000
```
(비밀번호 값 자체는 로그에도 남기지 않습니다)

### 설정이 없을 때는 500 이 아니라 503 안내 페이지

`SetupGuardFilter` 가 가장 먼저 실행되어, 설정 누락·DB 접속 실패 시
**HTTP 503 + "서버 설정이 필요합니다"** 페이지를 보여줍니다.
원인 메시지, **에러코드별 진단**, 읽은 설정 파일 경로, 해결 방법 3가지가 함께 표시되므로
`net::ERR_HTTP_RESPONSE_CODE_FAILURE 500` 처럼 원인을 알 수 없는 상황이 생기지 않습니다.

- 응답 헤더: `X-Imjangwang-Setup: required`, `Retry-After: 60`
- 정적 자원(`/assets/*`, `/media/*`, `/robots.txt`)은 DB 와 무관하므로 그대로 통과
- 설정을 넣고 재시작하면 안내 페이지는 자동으로 사라집니다

## 3. 빌드

```bash
mvn clean package               # Cafe24 배포용 → target/ROOT.war
mvn clean package -Pstrict8     # JDK 8 API 엄격 검증 (JDK 9+ 로컬에서만)
mvn clean package -Pmysql       # MySQL Connector/J 로 교체 빌드
```

산출물: `target/ROOT.war` — **파일명을 직접 바꾸지 마세요.** `ROOT.war` 이므로
업로드만 하면 `https://salzip.kr/` 로 바로 서비스됩니다.
다른 경로가 필요할 때만 `mvn clean package -Dwar.name=salzip` 으로 빌드합니다.

## 4. 업로드

1. FTP/SFTP 로 Cafe24 Tomcat `webapps/` 에 업로드
2. Tomcat 재시작 (호스팅 관리 화면 또는 `shutdown.sh` / `startup.sh`)
3. 로그 확인: `logs/catalina.out` 에 `[imjangwang] 커넥션 풀 초기화 완료`

### WAR 파일 이름 = 접속 경로

Tomcat 은 WAR 파일명을 **컨텍스트 경로(context path)** 로 사용합니다. 원하는 주소에 따라 이름을 정하세요.

| WAR 파일명 | 접속 주소 | 컨텍스트 |
|---|---|---|
| `ROOT.war` | `https://salzip.kr/` | `""` (빈 값) |
| `salzip.war` | `https://salzip.kr/salzip/` | `/salzip` |
| `imjangwang.war` | `https://salzip.kr/imjangwang/` | `/imjangwang` |

**어느 이름으로 올려도 동작합니다.** 코드가 컨텍스트 경로를 자동으로 반영하기 때문입니다.

| 항목 | 처리 방식 |
|---|---|
| CSS/JS/이미지 (JSP) | `WEB-INF/tags/media.tag` 가 `contextPath` 를 붙여 출력 |
| 업로드 파일 (`/media/...`) | `UploadServlet` 응답 JSON 의 `url` 에 컨텍스트 포함 |
| 리다이렉트 | `getContextPath()` 사용 |
| `robots.txt` | `Disallow`/`Sitemap` 에 컨텍스트 반영 |
| `sitemap.xml` | `site.base.url` + 컨텍스트 |
| `canonical` / `og:url` | forward 이전 요청 URI 사용 (JSP 경로 노출 방지) |

> **권장: `ROOT.war`** — 주소에 `/salzip` 이 붙지 않아 짧고, SEO 상 중복 URL 이 생기지 않습니다.
> `salzip.war` 로 올리면 `https://salzip.kr/salzip/...` 가 정식 주소가 되므로
> `site.base.url` 은 `https://salzip.kr` 그대로 두어도 되지만(코드가 컨텍스트를 더함),
> 도메인 루트(`https://salzip.kr/`)로 리다이렉트를 걸어두는 편이 좋습니다.

⚠️ **같은 WAR 을 두 이름으로 동시에 올리지 마세요.** `ROOT.war` 와 `salzip.war` 가 함께 있으면
같은 콘텐츠가 두 URL 로 노출되어 검색엔진 중복 색인과 조회수 중복 집계가 발생합니다.


## 5. 업로드 디렉터리 (중요)

WAR 내부 `upload/` 에 저장하면 **재배포 시 파일이 사라집니다.** 반드시 외부 경로를 지정하세요.

### 권장: 비워 두기

```properties
# db.properties
upload.base.dir=
```

비우면 `$CATALINA_BASE/imjangwang-upload` 를 **자동 생성**해 사용합니다.
WAR 를 재배포해도 유지되고, 경로를 잘못 적어 실패할 일이 없습니다.

### 직접 지정할 때

```properties
upload.base.dir=/home/hosting_users/ACCOUNT/www/upload
```

⚠️ **"업로드 디렉터리를 만들 수 없습니다: /home/계정/public_html/upload"** 가 나오는 경우

이 예시 경로는 **설명용 가짜 경로**입니다. 서버마다 실제 경로가 다르므로 그대로 쓰면 실패합니다.
확인할 것:

| 원인 | 메시지에 나오는 단서 | 조치 |
|---|---|---|
| 상위 폴더 없음 | `상위 폴더가 없습니다: /home/계정` | 실제 존재하는 경로로 수정하거나 비우기 |
| 쓰기 권한 없음 | `쓰기 권한 없음` | 톰캣 실행 계정에 권한 부여 (`chmod 755`) |
| 경로가 파일임 | `폴더가 아니라 파일입니다` | 오타 확인 |
| 상대경로 | — | 절대경로(`/...`)로 수정 |

**경로가 잘못되어도 사이트는 정상 동작합니다** — 업로드만 실패하고, 실패 시 화면에 위 원인이 표시됩니다.

현재 적용된 경로와 사용 가능 여부는 **`/admin/settings` → 운영 정보 → 업로드 경로** 에서 확인할 수 있습니다.

백업 대상: **DB 덤프 + 이 디렉터리**.

> **우선순위 주의**: `-DUPLOAD_BASE_DIR` 시스템 프로퍼티(또는 `UPLOAD_BASE_DIR` 환경변수)가
> `db.properties` 의 `upload.base.dir` 보다 **우선**합니다.
> `setenv.sh` 에 `-DUPLOAD_BASE_DIR` 가 남아 있으면 conf 파일을 고쳐도 반영되지 않습니다.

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
