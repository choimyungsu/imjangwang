package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.Category;
import kr.salzip.imjangwang.model.Content;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * iw_content 접근 객체.
 *
 * <p>공개 조회는 항상 status = 'PUBLISHED' 이고 published_at &lt;= NOW() 인 것만 노출합니다.</p>
 */
public class ContentDao {

    private static final String COLS =
            "c.content_id, c.title, c.summary, c.body, c.content_type, c.thumbnail_path, c.source_name, "
            + "c.source_url, c.status, c.is_featured, c.is_notice, c.is_main, c.view_count, c.author_id, "
            + "c.published_at, c.created_at, c.updated_at";

    private static final String PUBLISHED_COND =
            "c.status = 'PUBLISHED' AND (c.published_at IS NULL OR c.published_at <= NOW())";

    private final Db.RowMapper<Content> MAPPER = new Db.RowMapper<Content>() {
        @Override
        public Content map(ResultSet rs) throws SQLException {
            Content c = new Content();
            c.setContentId(rs.getLong("content_id"));
            c.setTitle(rs.getString("title"));
            c.setSummary(rs.getString("summary"));
            c.setBody(rs.getString("body"));
            c.setContentType(rs.getString("content_type"));
            c.setThumbnailPath(rs.getString("thumbnail_path"));
            c.setSourceName(rs.getString("source_name"));
            c.setSourceUrl(rs.getString("source_url"));
            c.setStatus(rs.getString("status"));
            c.setFeatured(rs.getInt("is_featured") == 1);
            c.setNotice(rs.getInt("is_notice") == 1);
            c.setMain(rs.getInt("is_main") == 1);
            c.setViewCount(rs.getLong("view_count"));
            c.setAuthorId(rs.getLong("author_id"));
            c.setPublishedAt(DaoSupport.dt(rs, "published_at"));
            c.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            c.setUpdatedAt(DaoSupport.dt(rs, "updated_at"));
            return c;
        }
    };

    // =================== 공개 조회 ===================

    /** 메인 헤드라인 1건: featured → 아니면 최신. */
    public Content findHeadline() {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                + " ORDER BY c.is_featured DESC, c.is_notice DESC, c.published_at DESC, c.content_id DESC LIMIT 1";
        Content c = Db.queryOne(sql, MAPPER);
        if (c != null) {
            attachAll(c);
        }
        return c;
    }

    /** 최신 게시 목록 (메인 노출 설정 우선, 없으면 최신). */
    public List<Content> findPublished(int offset, int limit) {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                + " ORDER BY c.is_featured DESC, c.published_at DESC, c.content_id DESC LIMIT ? OFFSET ?";
        return listWithRelations(Db.query(sql, MAPPER, limit, offset));
    }

    public long countPublished() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_content c WHERE " + PUBLISHED_COND);
    }

    /** 메인 상단 주요 뉴스: 메인 노출 지정 우선, 부족하면 최신으로 채움. */
    public List<Content> findMainList(int limit) {
        List<Content> out = new ArrayList<Content>();
        String featuredSql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                + " AND c.is_main = 1 ORDER BY c.published_at DESC, c.content_id DESC LIMIT ?";
        out.addAll(Db.query(featuredSql, MAPPER, limit));
        if (out.size() < limit) {
            int need = limit - out.size();
            String fillSql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                    + " AND c.is_main = 0 ORDER BY c.published_at DESC, c.content_id DESC LIMIT ?";
            out.addAll(Db.query(fillSql, MAPPER, need));
        }
        return listWithRelations(out);
    }

    /** 카테고리(하위 포함) 최신 목록. */
    public List<Content> findByCategoryIds(List<Long> categoryIds, String contentType, int offset, int limit) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return new ArrayList<Content>();
        }
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT ").append(COLS).append(" FROM iw_content c ")
           .append("JOIN iw_content_category cc ON cc.content_id = c.content_id ")
           .append("WHERE ").append(PUBLISHED_COND)
           .append(" AND cc.category_id IN (").append(DaoSupport.placeholders(categoryIds.size())).append(") ");
        List<Object> params = new ArrayList<Object>(categoryIds);
        if (contentType != null && !contentType.isEmpty() && !"ALL".equals(contentType)) {
            sql.append(" AND c.content_type = ? ");
            params.add(contentType);
        }
        sql.append(" GROUP BY c.content_id ")
           .append(" ORDER BY c.is_featured DESC, c.published_at DESC, c.content_id DESC ")
           .append(" LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);
        return listWithRelations(Db.query(sql.toString(), MAPPER, params.toArray()));
    }

    public long countByCategoryIds(List<Long> categoryIds, String contentType) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return 0L;
        }
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT COUNT(DISTINCT c.content_id) FROM iw_content c ")
           .append("JOIN iw_content_category cc ON cc.content_id = c.content_id ")
           .append("WHERE ").append(PUBLISHED_COND)
           .append(" AND cc.category_id IN (").append(DaoSupport.placeholders(categoryIds.size())).append(") ");
        List<Object> params = new ArrayList<Object>(categoryIds);
        if (contentType != null && !contentType.isEmpty() && !"ALL".equals(contentType)) {
            sql.append(" AND c.content_type = ? ");
            params.add(contentType);
        }
        return Db.queryLong(sql.toString(), params.toArray());
    }

    /**
     * 분야별 공개 콘텐츠 수 (그 분야에 <b>직접</b> 연결된 것만, 하위 분야 제외).
     * 사이트맵 화면의 들여쓰기 목록에서 사용합니다.
     */
    public java.util.Map<Long, Integer> countPublishedByCategory() {
        java.util.Map<Long, Integer> map = new java.util.LinkedHashMap<Long, Integer>();
        String sql = "SELECT cc.category_id AS cid, COUNT(DISTINCT c.content_id) AS cnt "
                + "FROM iw_content_category cc "
                + "JOIN iw_content c ON c.content_id = cc.content_id "
                + "WHERE " + PUBLISHED_COND + " GROUP BY cc.category_id";
        Db.query(sql, new Db.RowMapper<Object>() {
            @Override
            public Object map(ResultSet rs) throws SQLException {
                map.put(rs.getLong("cid"), rs.getInt("cnt"));
                return null;
            }
        });
        return map;
    }

    /** 카테고리 내 유형별 건수 (필터 뱃지). */
    public java.util.Map<String, Integer> countByTypeInCategory(List<Long> categoryIds) {
        java.util.Map<String, Integer> map = new java.util.LinkedHashMap<String, Integer>();
        if (categoryIds == null || categoryIds.isEmpty()) {
            return map;
        }
        String sql = "SELECT c.content_type, COUNT(DISTINCT c.content_id) cnt FROM iw_content c "
                + "JOIN iw_content_category cc ON cc.content_id = c.content_id "
                + "WHERE " + PUBLISHED_COND + " AND cc.category_id IN ("
                + DaoSupport.placeholders(categoryIds.size()) + ") GROUP BY c.content_type";
        Db.query(sql, rs -> {
            map.put(rs.getString("content_type"), rs.getInt("cnt"));
            return null;
        }, categoryIds.toArray());
        return map;
    }

    /** 상세: 모든 상태 허용 여부 지정. */
    public Content findById(long id, boolean publishedOnly) {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE c.content_id = ? AND c.status <> 'DELETED'"
                + (publishedOnly ? " AND " + PUBLISHED_COND.replace("c.", "c.") : "");
        Content c = Db.queryOne(sql, MAPPER, id);
        if (c != null) {
            attachAll(c);
        }
        return c;
    }

    /** 관련 콘텐츠: 같은 카테고리의 최신 다른 글. */
    public List<Content> findRelated(long contentId, int limit) {
        String sql = "SELECT " + COLS + " FROM iw_content c "
                + "WHERE " + PUBLISHED_COND + " AND c.content_id <> ? "
                + "AND c.content_id IN (SELECT cc2.content_id FROM iw_content_category cc1 "
                + "  JOIN iw_content_category cc2 ON cc1.category_id = cc2.category_id "
                + "  WHERE cc1.content_id = ?) "
                + "ORDER BY c.published_at DESC LIMIT ?";
        return listWithRelations(Db.query(sql, MAPPER, contentId, contentId, limit));
    }

    /** 이전/다음 글 (같은 카테고리 기준). */
    public Content findPrev(long contentId, String publishedAt) {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                + " AND c.published_at < ? ORDER BY c.published_at DESC LIMIT 1";
        return Db.queryOne(sql, MAPPER, publishedAt);
    }

    public Content findNext(long contentId, String publishedAt) {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                + " AND c.published_at > ? ORDER BY c.published_at ASC LIMIT 1";
        return Db.queryOne(sql, MAPPER, publishedAt);
    }

    public List<Content> findPopular(int limit) {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE " + PUBLISHED_COND
                + " ORDER BY c.view_count DESC, c.published_at DESC LIMIT ?";
        return listWithRelations(Db.query(sql, MAPPER, limit));
    }

    /** 카테고리별 최신 1건 (메인 분야별 블록). */
    public Content findLatestInCategory(List<Long> categoryIds) {
        List<Content> list = findByCategoryIds(categoryIds, null, 0, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    // =================== 통합 검색 ===================

    /**
     * 통합 검색: 제목 / 본문 / 카테고리명 / 태그 / 출처명.
     */
    public List<Content> search(String keyword, String contentType, int offset, int limit) {
        SearchParts sp = buildSearch(keyword, contentType);
        String sql = "SELECT DISTINCT " + COLS + " FROM iw_content c "
                + "LEFT JOIN iw_content_category cc ON cc.content_id = c.content_id "
                + "LEFT JOIN iw_category cat ON cat.category_id = cc.category_id "
                + "LEFT JOIN iw_content_tag ct ON ct.content_id = c.content_id "
                + "LEFT JOIN iw_tag t ON t.tag_id = ct.tag_id "
                + "WHERE " + PUBLISHED_COND + sp.where
                + " ORDER BY c.published_at DESC, c.content_id DESC LIMIT ? OFFSET ?";
        List<Object> params = new ArrayList<Object>(sp.params);
        params.add(limit);
        params.add(offset);
        return listWithRelations(Db.query(sql, MAPPER, params.toArray()));
    }

    public long countSearch(String keyword, String contentType) {
        SearchParts sp = buildSearch(keyword, contentType);
        String sql = "SELECT COUNT(DISTINCT c.content_id) FROM iw_content c "
                + "LEFT JOIN iw_content_category cc ON cc.content_id = c.content_id "
                + "LEFT JOIN iw_category cat ON cat.category_id = cc.category_id "
                + "LEFT JOIN iw_content_tag ct ON ct.content_id = c.content_id "
                + "LEFT JOIN iw_tag t ON t.tag_id = ct.tag_id "
                + "WHERE " + PUBLISHED_COND + sp.where;
        return Db.queryLong(sql, sp.params.toArray());
    }

    private static class SearchParts {
        String where = "";
        List<Object> params = new ArrayList<Object>();
    }

    private SearchParts buildSearch(String keyword, String contentType) {
        SearchParts sp = new SearchParts();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + DaoSupport.escapeLike(keyword.trim()) + "%";
            sp.where += " AND (c.title LIKE ? OR c.summary LIKE ? OR c.body LIKE ? "
                    + "OR c.source_name LIKE ? OR cat.category_name LIKE ? OR t.tag_name LIKE ?) ";
            for (int i = 0; i < 6; i++) {
                sp.params.add(like);
            }
        }
        if (contentType != null && !contentType.isEmpty() && !"ALL".equals(contentType)) {
            sp.where += " AND c.content_type = ? ";
            sp.params.add(contentType);
        }
        return sp;
    }

    // =================== 관리자 ===================

    /** 관리자 목록: 상태/유형/키워드 필터. */
    public List<Content> adminList(String status, String contentType, String keyword, Long categoryId,
                                   int offset, int limit) {
        StringBuilder sql = new StringBuilder("SELECT " + COLS + " FROM iw_content c WHERE c.status <> 'DELETED' ");
        List<Object> params = new ArrayList<Object>();
        if (status != null && !status.isEmpty() && !"ALL".equals(status)) {
            sql.append(" AND c.status = ? ");
            params.add(status);
        }
        if (contentType != null && !contentType.isEmpty() && !"ALL".equals(contentType)) {
            sql.append(" AND c.content_type = ? ");
            params.add(contentType);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (c.title LIKE ? OR c.summary LIKE ?) ");
            String like = "%" + DaoSupport.escapeLike(keyword.trim()) + "%";
            params.add(like);
            params.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND c.content_id IN (SELECT content_id FROM iw_content_category WHERE category_id = ?) ");
            params.add(categoryId);
        }
        sql.append(" ORDER BY c.content_id DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);
        return listWithRelations(Db.query(sql.toString(), MAPPER, params.toArray()));
    }

    public long adminCount(String status, String contentType, String keyword, Long categoryId) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM iw_content c WHERE c.status <> 'DELETED' ");
        List<Object> params = new ArrayList<Object>();
        if (status != null && !status.isEmpty() && !"ALL".equals(status)) {
            sql.append(" AND c.status = ? ");
            params.add(status);
        }
        if (contentType != null && !contentType.isEmpty() && !"ALL".equals(contentType)) {
            sql.append(" AND c.content_type = ? ");
            params.add(contentType);
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (c.title LIKE ? OR c.summary LIKE ?) ");
            String like = "%" + DaoSupport.escapeLike(keyword.trim()) + "%";
            params.add(like);
            params.add(like);
        }
        if (categoryId != null && categoryId > 0) {
            sql.append(" AND c.content_id IN (SELECT content_id FROM iw_content_category WHERE category_id = ?) ");
            params.add(categoryId);
        }
        return Db.queryLong(sql.toString(), params.toArray());
    }

    public long insert(Content c) {
        String sql = "INSERT INTO iw_content (title, summary, body, content_type, thumbnail_path, source_name, "
                + "source_url, status, is_featured, is_notice, is_main, author_id, published_at) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
        Object publishedAt = ("PUBLISHED".equals(c.getStatus()) && c.getPublishedAt() == null)
                ? new java.sql.Timestamp(System.currentTimeMillis())
                : (c.getPublishedAt() == null ? null : java.sql.Timestamp.valueOf(c.getPublishedAt()));
        return Db.insert(sql, c.getTitle(), c.getSummary(), c.getBody(), c.getContentType(),
                c.getThumbnailPath(), c.getSourceName(), c.getSourceUrl(), c.getStatus(),
                c.isFeatured() ? 1 : 0, c.isNotice() ? 1 : 0, c.isMain() ? 1 : 0,
                c.getAuthorId(), publishedAt);
    }

    public void update(Content c) {
        String sql = "UPDATE iw_content SET title=?, summary=?, body=?, content_type=?, thumbnail_path=?, "
                + "source_name=?, source_url=?, status=?, is_featured=?, is_notice=?, is_main=?, "
                + "published_at=? WHERE content_id=?";
        Object publishedAt = c.getPublishedAt() == null ? null : java.sql.Timestamp.valueOf(c.getPublishedAt());
        if ("PUBLISHED".equals(c.getStatus()) && publishedAt == null) {
            publishedAt = new java.sql.Timestamp(System.currentTimeMillis());
        }
        Db.update(sql, c.getTitle(), c.getSummary(), c.getBody(), c.getContentType(), c.getThumbnailPath(),
                c.getSourceName(), c.getSourceUrl(), c.getStatus(), c.isFeatured() ? 1 : 0,
                c.isNotice() ? 1 : 0, c.isMain() ? 1 : 0, publishedAt, c.getContentId());
    }

    public void updateStatus(long id, String status) {
        if ("PUBLISHED".equals(status)) {
            Db.update("UPDATE iw_content SET status=?, published_at=COALESCE(published_at, NOW()) WHERE content_id=?",
                    status, id);
        } else {
            Db.update("UPDATE iw_content SET status=? WHERE content_id=?", status, id);
        }
    }

    /** 소프트 삭제. */
    public void softDelete(long id) {
        Db.update("UPDATE iw_content SET status='DELETED' WHERE content_id=?", id);
    }

    /** 조회수 증가 (중복 방지 테이블과 함께 서비스에서 호출). */
    public void increaseView(long id) {
        Db.update("UPDATE iw_content SET view_count = view_count + 1 WHERE content_id = ?", id);
    }

    /** 중복 조회 기록 시도. 이미 있으면 false. */
    public boolean tryRecordView(long contentId, String viewerKey) {
        try {
            int n = Db.update("INSERT IGNORE INTO iw_content_view (content_id, viewer_key) VALUES (?,?)",
                    contentId, viewerKey);
            return n > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    // =================== 대시보드 집계 ===================

    public long countAll() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_content WHERE status <> 'DELETED'");
    }

    public long countThisMonth() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_content WHERE status <> 'DELETED' "
                + "AND created_at >= DATE_FORMAT(NOW(), '%Y-%m-01')");
    }

    public long countDraft() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_content WHERE status = 'DRAFT'");
    }

    public long countPublishedAll() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_content WHERE status = 'PUBLISHED'");
    }

    public long totalViews() {
        return Db.queryLong("SELECT COALESCE(SUM(view_count),0) FROM iw_content WHERE status <> 'DELETED'");
    }

    /** 최근 등록 (관리자 대시보드). */
    public List<Content> findRecent(int limit) {
        String sql = "SELECT " + COLS + " FROM iw_content c WHERE c.status <> 'DELETED' "
                + "ORDER BY c.content_id DESC LIMIT ?";
        return Db.query(sql, MAPPER, limit);
    }

    // =================== 관계 로딩 ===================

    private List<Content> listWithRelations(List<Content> list) {
        if (list == null || list.isEmpty()) {
            return list;
        }
        ContentDao.attachRelations(list);
        return list;
    }

    private void attachAll(Content c) {
        List<Content> one = new ArrayList<Content>();
        one.add(c);
        attachRelations(one);
    }

    /** 목록 일괄 관계 로딩 (N+1 방지). */
    private static void attachRelations(List<Content> list) {
        List<Long> ids = new ArrayList<Long>();
        for (Content c : list) {
            ids.add(c.getContentId());
        }
        CategoryDao catDao = new CategoryDao();
        java.util.Map<Long, List<Category>> catMap = catDao.findCategoriesForContents(ids);
        java.util.Map<Long, List<kr.salzip.imjangwang.model.ContentFile>> fileMap =
                new kr.salzip.imjangwang.dao.ContentFileDao().findByContentIds(ids);
        java.util.Map<Long, List<kr.salzip.imjangwang.model.ContentLink>> linkMap =
                new kr.salzip.imjangwang.dao.ContentLinkDao().findByContentIds(ids);
        java.util.Map<Long, List<kr.salzip.imjangwang.model.Tag>> tagMap =
                new kr.salzip.imjangwang.dao.TagDao().findByContentIds(ids);

        for (Content c : list) {
            List<Category> cats = catMap.get(c.getContentId());
            if (cats != null) {
                c.setCategories(cats);
                for (Category cat : cats) {
                    if (cat.getContentCount() == 1 || c.getPrimarySlug() == null) {
                        // is_primary 는 DAO 에서 정렬로 첫 번째에 오게 함
                    }
                }
                if (!cats.isEmpty()) {
                    c.setPrimarySlug(cats.get(0).getCategorySlug());
                    c.setPrimaryName(cats.get(0).getCategoryName());
                }
            }
            List<kr.salzip.imjangwang.model.ContentFile> files = fileMap.get(c.getContentId());
            if (files != null) {
                c.setFiles(files);
            }
            List<kr.salzip.imjangwang.model.ContentLink> links = linkMap.get(c.getContentId());
            if (links != null) {
                c.setLinks(links);
            }
            List<kr.salzip.imjangwang.model.Tag> tags = tagMap.get(c.getContentId());
            if (tags != null) {
                c.setTags(tags);
            }
        }
    }
}
