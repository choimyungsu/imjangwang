package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.Tag;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * iw_tag / iw_content_tag 접근 객체.
 */
public class TagDao {

    private final Db.RowMapper<Tag> MAPPER = new Db.RowMapper<Tag>() {
        @Override
        public Tag map(ResultSet rs) throws SQLException {
            Tag t = new Tag();
            t.setTagId(rs.getLong("tag_id"));
            t.setTagName(rs.getString("tag_name"));
            return t;
        }
    };

    public List<Tag> findByContentId(long contentId) {
        String sql = "SELECT t.tag_id, t.tag_name FROM iw_tag t "
                + "JOIN iw_content_tag ct ON ct.tag_id = t.tag_id WHERE ct.content_id = ? ORDER BY t.tag_name ASC";
        return Db.query(sql, MAPPER, contentId);
    }

    public Map<Long, List<Tag>> findByContentIds(List<Long> contentIds) {
        Map<Long, List<Tag>> map = new LinkedHashMap<Long, List<Tag>>();
        if (contentIds == null || contentIds.isEmpty()) {
            return map;
        }
        String sql = "SELECT ct.content_id AS ct_content_id, t.tag_id, t.tag_name FROM iw_tag t "
                + "JOIN iw_content_tag ct ON ct.tag_id = t.tag_id WHERE ct.content_id IN ("
                + DaoSupport.placeholders(contentIds.size()) + ") "
                + "ORDER BY ct.content_id ASC, t.tag_name ASC";
        Db.query(sql, new Db.RowMapper<Tag>() {
            @Override
            public Tag map(ResultSet rs) throws SQLException {
                long cid = rs.getLong("ct_content_id");
                Tag t = new Tag();
                t.setTagId(rs.getLong("tag_id"));
                t.setTagName(rs.getString("tag_name"));
                List<Tag> list = map.get(cid);
                if (list == null) {
                    list = new ArrayList<Tag>();
                    map.put(cid, list);
                }
                list.add(t);
                return t;
            }
        }, contentIds.toArray());
        return map;
    }

    /** 태그명으로 조회, 없으면 생성 후 ID 반환. */
    public long findOrCreate(String tagName) {
        String name = tagName == null ? "" : tagName.trim();
        if (name.isEmpty()) {
            return 0L;
        }
        Long id = Db.queryOne("SELECT tag_id FROM iw_tag WHERE tag_name = ?",
                rs -> rs.getLong("tag_id"), name);
        if (id != null && id > 0) {
            return id;
        }
        Db.update("INSERT IGNORE INTO iw_tag (tag_name) VALUES (?)", name);
        Long created = Db.queryOne("SELECT tag_id FROM iw_tag WHERE tag_name = ?",
                rs -> rs.getLong("tag_id"), name);
        return created == null ? 0L : created;
    }

    public void link(long contentId, long tagId) {
        if (tagId > 0) {
            Db.update("INSERT IGNORE INTO iw_content_tag (content_id, tag_id) VALUES (?,?)", contentId, tagId);
        }
    }

    public void unlinkAll(long contentId) {
        Db.update("DELETE FROM iw_content_tag WHERE content_id = ?", contentId);
    }

    /** 콘텐츠에 "태그1,태그2" 문자열 연결. */
    public void syncTags(long contentId, String tagCsv) {
        unlinkAll(contentId);
        if (tagCsv == null || tagCsv.trim().isEmpty()) {
            return;
        }
        String[] parts = tagCsv.split("[,;]");
        for (String p : parts) {
            String name = p.trim();
            if (!name.isEmpty()) {
                link(contentId, findOrCreate(name));
            }
        }
    }

    /** 인기 태그 (태그 클라우드). */
    public List<Tag> findPopular(int limit) {
        String sql = "SELECT t.tag_id, t.tag_name, COUNT(ct.content_id) AS use_count FROM iw_tag t "
                + "JOIN iw_content_tag ct ON ct.tag_id = t.tag_id "
                + "JOIN iw_content c ON c.content_id = ct.content_id AND c.status = 'PUBLISHED' "
                + "GROUP BY t.tag_id, t.tag_name ORDER BY use_count DESC, t.tag_name ASC LIMIT " + Math.max(1, limit);
        return Db.query(sql, rs -> {
            Tag t = new Tag();
            t.setTagId(rs.getLong("tag_id"));
            t.setTagName(rs.getString("tag_name"));
            t.setUseCount(rs.getInt("use_count"));
            return t;
        });
    }

    public List<Tag> searchNames(String keyword, int limit) {
        String sql = "SELECT tag_id, tag_name FROM iw_tag WHERE tag_name LIKE ? ORDER BY tag_name ASC LIMIT ?";
        return Db.query(sql, MAPPER, "%" + DaoSupport.escapeLike(keyword) + "%", limit);
    }
}
