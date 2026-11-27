# 아키텍처 (imjangwang)

## 1. 계층 구조

```
브라우저 (PC / 모바일 / 태블릿)
        │  HTTPS
        ▼
┌─────────────────────────────────────────────────┐
│ Tomcat (Cafe24)                                  │
│  Filter Chain                                    │
│   EncodingFilter      모든 요청/응답 UTF-8        │
│   SecurityHeaderFilter CSP·nosniff·noindex        │
│   AdminAuthFilter      /admin/* 세션 검사         │
│   CsrfFilter           /admin/* POST 토큰 검증     │
│                                                  │
│  Servlet (Controller)                            │
│   HomeServlet / NewsServlet / CategoryServlet    │
│   ContentServlet / SearchServlet                 │
│   SitemapServlet / RobotsServlet / MediaServlet   │
│   admin/{Login,Dashboard,CategoryManage,          │
│          ContentManage,Upload,Settings}          │
│                        │ 요청 파싱·검증·뷰 결정    │
│                        ▼                         │
│  Service (업무 로직)                              │
│   ContentService     저장 트랜잭션·이력·조회수     │
│   CategoryService    트리·depth·삭제 제약         │
│   AuthService        BCrypt·실패 잠금             │
│   FileStorageService 업로드·경로 해석              │
│                        │                         │
│                        ▼                         │
│  DAO (JDBC / PreparedStatement)                  │
│   CategoryDao ContentDao ContentFileDao           │
│   ContentLinkDao TagDao AdminDao                  │
│   AdminLogDao ContentHistoryDao SiteConfigDao     │
│                        │ HikariCP                 │
└────────────────────────┼─────────────────────────┘
                         ▼
              MySQL (utf8mb4)  iw_* 12 테이블
                         │
        ┌────────────────┴─────────────────┐
        ▼                                  ▼
  파일 저장소                       YouTube (임베드)
  upload.base.dir                    youtube-nocookie
  (웹루트 밖 권장)
```

## 2. 설계 원칙

| 원칙 | 구현 |
|---|---|
| SQL 은 DAO 에만 | 컨트롤러·서비스에 SQL 문자열 없음 |
| 화면과 로직 분리 | JSP 는 `request` 속성만 소비, 계산은 서비스에서 완료 |
| 단일 콘텐츠 테이블 | 6개 유형을 `iw_content.content_type` 으로 구분, 뷰는 유형별 분기 |
| 다대다 카테고리 | `iw_content_category` (하나의 글을 여러 주제에 노출, `is_primary` 로 대표 지정) |
| 이력 우선 | 등록/수정/상태변경 시 `iw_content_history` 기록 → `/topic/*` 타임라인 |
| 소프트 삭제 | `status='DELETED'`, `iw_category.is_deleted` — 복구·감사 가능 |
| 웹루트 밖 업로드 | DB 에는 상대경로, 서빙은 `MediaServlet` 이 담당 |

## 3. 주요 흐름

### 콘텐츠 등록
1. `/admin/upload` 로 파일 업로드 → `iw_content_file` 에 `content_id = NULL` (임시)
2. 폼 제출 → `ContentManageServlet` → `ContentService.save()`
3. `HtmlSanitizer` 로 본문 살균
4. 트랜잭션: `iw_content` INSERT → `iw_content_category` 재작성 → `iw_content_link` 재작성 → 임시 파일에 `content_id` 연결 → 대표 썸네일 자동 지정
5. 태그 동기화, `iw_content_history` 기록
6. 공개 화면은 `status='PUBLISHED' AND published_at <= NOW()` 조건으로 즉시 노출

### 조회수 중복 방지
`iw_content_view (content_id, viewer_key)` PRIMARY KEY + `INSERT IGNORE`.
viewer_key = SHA-256(IP + User-Agent) 앞 12바이트. 신규일 때만 `view_count` 증가.

### 인증
- 비밀번호: BCrypt cost 10 (`$2a$`). `$2b$`/`$2y$` 해시는 salt revision 만 다르므로 `$2a$` 로 정규화 후 검증.
- 5회 실패 → `locked_until = NOW() + 10분`
- 로그인 성공 시 세션 무효화 후 재발급(세션 고정 방지), HttpOnly 쿠키, 30분 타임아웃

## 4. Tomcat 버전 대응

`pom.xml` 기본값은 **javax (Tomcat 8.5/9)**. Tomcat 10+ 는 `-Pjakarta` 프로파일 + `tools/migrate-jakarta.sh` 로 소스 네임스페이스 교체 후 빌드합니다.
JDK 8 바이트코드는 `maven.compiler.release=8` 로 유지되어 구형 Cafe24 JDK 에서도 구동됩니다.
