package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.ContentHistory;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * iw_content_history 접근 객체 (타임라인).
 */
public class ContentHistoryDao {

    private final Db.RowMapper<ContentHistory> MAPPER = new Db.RowMapper<ContentHistory>() {
        @Override
        public ContentHistory map(ResultSet rs) throws SQLException {
            ContentHistory h = new ContentHistory();
            h.setHistoryId(rs.getLong("history_id"));
            h.setContentId(rs.getLong("content_id"));
            h.setAdminId(rs.getLong("admin_id"));
            try {
                h.setAdminName(rs.getString("admin_name"));
            } catch (SQLException ignore) {
                // admin_name 미포함 쿼리
            }
            h.setChangeType(rs.getString("change_type"));
            h.setOldTitle(rs.getString("old_title"));
            h.setNewTitle(rs.getString("new_title"));
            h.setOldBody(rs.getString("old_body"));
            h.setNewBody(rs.getString("new_body"));
            h.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            return h;
        }
    };

    public void insert(long contentId, long adminId, String changeType,
                       String oldTitle, String newTitle, String oldBody, String newBody) {
        String sql = "INSERT INTO iw_content_history "
                + "(content_id, admin_id, change_type, old_title, new_title, old_body, new_body) "
                + "VALUES (?,?,?,?,?,?,?)";
        Db.update(sql, contentId, adminId, changeType, trim(oldTitle), trim(newTitle),
                trimBody(oldBody), trimBody(newBody));
    }

    private static String trim(String s) {
        return s == null ? null : (s.length() > 300 ? s.substring(0, 300) : s);
    }

    private static String trimBody(String s) {
        return s == null ? null : (s.length() > 20000 ? s.substring(0, 20000) : s);
    }

    /** 콘텐츠 이력 (최신순). */
    public List<ContentHistory> findByContentId(long contentId, int limit) {
        String sql = "SELECT h.*, a.admin_name FROM iw_content_history h "
                + "LEFT JOIN iw_admin a ON a.admin_id = h.admin_id "
                + "WHERE h.content_id = ? ORDER BY h.created_at DESC, h.history_id DESC LIMIT ?";
        return Db.query(sql, MAPPER, contentId, limit);
    }

    /** 카테고리 타임라인: 해당 카테고리 콘텐츠들의 이력 통합. */
    public List<ContentHistory> findByCategoryIds(List<Long> categoryIds, int limit) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        String sql = "SELECT h.*, a.admin_name, c.title AS live_title FROM iw_content_history h "
                + "JOIN iw_content c ON c.content_id = h.content_id AND c.status = 'PUBLISHED' "
                + "LEFT JOIN iw_admin a ON a.admin_id = h.admin_id "
                + "WHERE h.content_id IN (SELECT content_id FROM iw_content_category WHERE category_id IN ("
                + DaoSupport.placeholders(categoryIds.size()) + ")) "
                + "ORDER BY h.created_at DESC, h.history_id DESC LIMIT ?";
        java.util.List<Object> params = new java.util.ArrayList<Object>(categoryIds);
        params.add(limit);
        return Db.query(sql, MAPPER, params.toArray());
    }

    public long countByContentId(long contentId) {
        return Db.queryLong("SELECT COUNT(*) FROM iw_content_history WHERE content_id = ?", contentId);
    }
}
