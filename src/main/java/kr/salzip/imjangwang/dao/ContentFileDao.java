package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.ContentFile;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * iw_content_file 접근 객체.
 */
public class ContentFileDao {

    private static final String COLS =
            "f.file_id, f.content_id, f.original_name, f.stored_name, f.file_path, f.mime_type, "
            + "f.file_size, f.file_type, f.sort_order, f.created_at";

    private final Db.RowMapper<ContentFile> MAPPER = new Db.RowMapper<ContentFile>() {
        @Override
        public ContentFile map(ResultSet rs) throws SQLException {
            ContentFile f = new ContentFile();
            f.setFileId(rs.getLong("file_id"));
            f.setContentId(rs.getLong("content_id"));
            f.setOriginalName(rs.getString("original_name"));
            f.setStoredName(rs.getString("stored_name"));
            f.setFilePath(rs.getString("file_path"));
            f.setMimeType(rs.getString("mime_type"));
            f.setFileSize(rs.getLong("file_size"));
            f.setFileType(rs.getString("file_type"));
            f.setSortOrder(rs.getInt("sort_order"));
            f.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            return f;
        }
    };

    public List<ContentFile> findByContentId(long contentId) {
        String sql = "SELECT " + COLS + " FROM iw_content_file f WHERE f.content_id = ? "
                + "ORDER BY f.sort_order ASC, f.file_id ASC";
        return Db.query(sql, MAPPER, contentId);
    }

    public Map<Long, List<ContentFile>> findByContentIds(List<Long> contentIds) {
        Map<Long, List<ContentFile>> map = new LinkedHashMap<Long, List<ContentFile>>();
        if (contentIds == null || contentIds.isEmpty()) {
            return map;
        }
        String sql = "SELECT " + COLS + " FROM iw_content_file f WHERE f.content_id IN ("
                + DaoSupport.placeholders(contentIds.size()) + ") "
                + "ORDER BY f.content_id ASC, f.sort_order ASC, f.file_id ASC";
        Db.query(sql, new Db.RowMapper<ContentFile>() {
            @Override
            public ContentFile map(ResultSet rs) throws SQLException {
                ContentFile f = MAPPER.map(rs);
                List<ContentFile> list = map.get(f.getContentId());
                if (list == null) {
                    list = new ArrayList<ContentFile>();
                    map.put(f.getContentId(), list);
                }
                list.add(f);
                return f;
            }
        }, contentIds.toArray());
        return map;
    }

    public ContentFile findById(long fileId) {
        String sql = "SELECT " + COLS + " FROM iw_content_file f WHERE f.file_id = ?";
        return Db.queryOne(sql, MAPPER, fileId);
    }

    public long insert(ContentFile f) {
        String sql = "INSERT INTO iw_content_file (content_id, original_name, stored_name, file_path, "
                + "mime_type, file_size, file_type, sort_order) VALUES (?,?,?,?,?,?,?,?)";
        // content_id = 0 은 "아직 콘텐츠에 연결되지 않은 임시 업로드" → DB 에는 NULL 로 저장
        Object contentId = f.getContentId() > 0 ? Long.valueOf(f.getContentId()) : null;
        return Db.insert(sql, contentId, f.getOriginalName(), f.getStoredName(), f.getFilePath(),
                f.getMimeType(), f.getFileSize(), f.getFileType(), f.getSortOrder());
    }

    public void delete(long fileId) {
        Db.update("DELETE FROM iw_content_file WHERE file_id = ?", fileId);
    }

    public void deleteByContentId(long contentId) {
        Db.update("DELETE FROM iw_content_file WHERE content_id = ?", contentId);
    }

    /** 대표 이미지 (정렬 첫 번째 이미지) */
    public ContentFile findFirstImage(long contentId) {
        String sql = "SELECT " + COLS + " FROM iw_content_file f WHERE f.content_id = ? "
                + "AND (f.file_type = 'IMAGE' OR f.mime_type LIKE 'image/%') "
                + "ORDER BY f.sort_order ASC, f.file_id ASC LIMIT 1";
        return Db.queryOne(sql, MAPPER, contentId);
    }

    public int countByContent(long contentId) {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_content_file WHERE content_id = ?", contentId);
    }
}
