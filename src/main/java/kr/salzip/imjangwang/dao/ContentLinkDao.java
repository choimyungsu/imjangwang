package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.ContentLink;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * iw_content_link 접근 객체 (유튜브 / 외부 링크).
 */
public class ContentLinkDao {

    private static final String COLS =
            "l.link_id, l.content_id, l.link_type, l.link_url, l.video_id, l.link_title, l.created_at";

    private final Db.RowMapper<ContentLink> MAPPER = new Db.RowMapper<ContentLink>() {
        @Override
        public ContentLink map(ResultSet rs) throws SQLException {
            ContentLink l = new ContentLink();
            l.setLinkId(rs.getLong("link_id"));
            l.setContentId(rs.getLong("content_id"));
            l.setLinkType(rs.getString("link_type"));
            l.setLinkUrl(rs.getString("link_url"));
            l.setVideoId(rs.getString("video_id"));
            l.setLinkTitle(rs.getString("link_title"));
            l.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            return l;
        }
    };

    public List<ContentLink> findByContentId(long contentId) {
        String sql = "SELECT " + COLS + " FROM iw_content_link l WHERE l.content_id = ? ORDER BY l.link_id ASC";
        return Db.query(sql, MAPPER, contentId);
    }

    public Map<Long, List<ContentLink>> findByContentIds(List<Long> contentIds) {
        Map<Long, List<ContentLink>> map = new LinkedHashMap<Long, List<ContentLink>>();
        if (contentIds == null || contentIds.isEmpty()) {
            return map;
        }
        String sql = "SELECT " + COLS + " FROM iw_content_link l WHERE l.content_id IN ("
                + DaoSupport.placeholders(contentIds.size()) + ") ORDER BY l.content_id ASC, l.link_id ASC";
        Db.query(sql, new Db.RowMapper<ContentLink>() {
            @Override
            public ContentLink map(ResultSet rs) throws SQLException {
                ContentLink l = MAPPER.map(rs);
                List<ContentLink> list = map.get(l.getContentId());
                if (list == null) {
                    list = new ArrayList<ContentLink>();
                    map.put(l.getContentId(), list);
                }
                list.add(l);
                return l;
            }
        }, contentIds.toArray());
        return map;
    }

    public long insert(ContentLink l) {
        String sql = "INSERT INTO iw_content_link (content_id, link_type, link_url, video_id, link_title) "
                + "VALUES (?,?,?,?,?)";
        return Db.insert(sql, l.getContentId(), l.getLinkType(), l.getLinkUrl(), l.getVideoId(), l.getLinkTitle());
    }

    public void deleteByContentId(long contentId) {
        Db.update("DELETE FROM iw_content_link WHERE content_id = ?", contentId);
    }

    public void delete(long linkId) {
        Db.update("DELETE FROM iw_content_link WHERE link_id = ?", linkId);
    }

    /** 최근 등록된 유튜브 링크 (메인 '임장왕 영상' 영역). */
    public List<ContentLink> findRecentYoutube(int limit) {
        String sql = "SELECT " + COLS + " FROM iw_content_link l "
                + "JOIN iw_content c ON c.content_id = l.content_id "
                + "WHERE l.link_type = 'YOUTUBE' AND c.status = 'PUBLISHED' "
                + "ORDER BY c.published_at DESC, l.link_id DESC LIMIT ?";
        return Db.query(sql, MAPPER, limit);
    }
}
