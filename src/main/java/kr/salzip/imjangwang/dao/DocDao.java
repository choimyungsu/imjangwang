package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.Doc;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * iw_doc 접근 객체. SQL 은 이 클래스에만 존재합니다.
 */
public class DocDao {

    private static final String COLS =
            "d.doc_id, d.folder_id, d.title, d.summary, d.html_body, d.status, "
            + "d.source_name, d.source_url, d.author_id, d.view_count, d.sort_order, d.is_deleted, "
            + "d.created_at, d.updated_at";

    /** 목록용 — 본문 제외 (LONGTEXT 를 목록에서 읽지 않습니다). */
    private static final String LIST_COLS =
            "d.doc_id, d.folder_id, d.title, d.summary, d.status, d.source_name, d.source_url, "
            + "d.author_id, d.view_count, d.sort_order, d.is_deleted, d.created_at, d.updated_at, "
            + "f.folder_name";

    private static final Db.RowMapper<Doc> MAPPER = new Db.RowMapper<Doc>() {
        @Override
        public Doc map(ResultSet rs) throws SQLException {
            Doc d = new Doc();
            d.setDocId(rs.getLong("doc_id"));
            long fid = rs.getLong("folder_id");
            d.setFolderId(rs.wasNull() ? null : fid);
            d.setTitle(rs.getString("title"));
            d.setSummary(rs.getString("summary"));
            d.setHtmlBody(rs.getString("html_body"));
            d.setStatus(rs.getString("status"));
            d.setSourceName(rs.getString("source_name"));
            d.setSourceUrl(rs.getString("source_url"));
            d.setAuthorId(rs.getLong("author_id"));
            d.setViewCount(rs.getLong("view_count"));
            d.setSortOrder(rs.getInt("sort_order"));
            d.setDeleted(rs.getInt("is_deleted") == 1);
            d.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            d.setUpdatedAt(DaoSupport.dt(rs, "updated_at"));
            return d;
        }
    };

    private static final Db.RowMapper<Doc> LIST_MAPPER = new Db.RowMapper<Doc>() {
        @Override
        public Doc map(ResultSet rs) throws SQLException {
            Doc d = new Doc();
            d.setDocId(rs.getLong("doc_id"));
            long fid = rs.getLong("folder_id");
            d.setFolderId(rs.wasNull() ? null : fid);
            d.setTitle(rs.getString("title"));
            d.setSummary(rs.getString("summary"));
            d.setStatus(rs.getString("status"));
            d.setSourceName(rs.getString("source_name"));
            d.setSourceUrl(rs.getString("source_url"));
            d.setAuthorId(rs.getLong("author_id"));
            d.setViewCount(rs.getLong("view_count"));
            d.setSortOrder(rs.getInt("sort_order"));
            d.setDeleted(rs.getInt("is_deleted") == 1);
            d.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            d.setUpdatedAt(DaoSupport.dt(rs, "updated_at"));
            d.setFolderName(rs.getString("folder_name"));
            return d;
        }
    };

    /** 전체 (삭제 제외), 본문 제외. 관리자 목록용. */
    public List<Doc> findAllList() {
        String sql = "SELECT " + LIST_COLS + " FROM iw_doc d "
                + "LEFT JOIN iw_doc_folder f ON f.folder_id = d.folder_id "
                + "WHERE d.is_deleted = 0 "
                + "ORDER BY d.updated_at DESC, d.doc_id DESC";
        return Db.query(sql, LIST_MAPPER);
    }

    /** 공개 자료 목록 (삭제·비공개 제외), 본문 제외. */
    public List<Doc> findPublishedList() {
        String sql = "SELECT " + LIST_COLS + " FROM iw_doc d "
                + "LEFT JOIN iw_doc_folder f ON f.folder_id = d.folder_id "
                + "WHERE d.is_deleted = 0 AND d.status = 'PUBLISHED' "
                + "ORDER BY d.sort_order ASC, d.doc_id DESC";
        return Db.query(sql, LIST_MAPPER);
    }

    /** 공개 자료 목록 — 특정 폴더(하위 폴더 포함)에 속한 것. */
    public List<Doc> findPublishedByFolders(List<Long> folderIds) {
        if (folderIds == null || folderIds.isEmpty()) {
            return new ArrayList<Doc>();
        }
        StringBuilder in = new StringBuilder();
        List<Object> params = new ArrayList<Object>();
        for (Long id : folderIds) {
            if (in.length() > 0) {
                in.append(',');
            }
            in.append('?');
            params.add(id);
        }
        String sql = "SELECT " + LIST_COLS + " FROM iw_doc d "
                + "LEFT JOIN iw_doc_folder f ON f.folder_id = d.folder_id "
                + "WHERE d.is_deleted = 0 AND d.status = 'PUBLISHED' "
                + "AND d.folder_id IN (" + in + ") "
                + "ORDER BY d.sort_order ASC, d.doc_id DESC";
        return Db.query(sql, LIST_MAPPER, params.toArray());
    }

    public Doc findById(long id) {
        String sql = "SELECT " + COLS + " FROM iw_doc d WHERE d.doc_id = ? AND d.is_deleted = 0";
        return Db.queryOne(sql, MAPPER, id);
    }

    public Doc findByIdWithFolder(long id) {
        String sql = "SELECT " + COLS + ", f.folder_name FROM iw_doc d "
                + "LEFT JOIN iw_doc_folder f ON f.folder_id = d.folder_id "
                + "WHERE d.doc_id = ? AND d.is_deleted = 0";
        return Db.queryOne(sql, new Db.RowMapper<Doc>() {
            @Override
            public Doc map(ResultSet rs) throws SQLException {
                Doc d = MAPPER.map(rs);
                d.setFolderName(rs.getString("folder_name"));
                return d;
            }
        }, id);
    }

    public List<Doc> findByFolder(long folderId) {
        String sql = "SELECT " + LIST_COLS + " FROM iw_doc d "
                + "LEFT JOIN iw_doc_folder f ON f.folder_id = d.folder_id "
                + "WHERE d.is_deleted = 0 AND d.folder_id = ? "
                + "ORDER BY d.sort_order ASC, d.doc_id DESC";
        return Db.query(sql, LIST_MAPPER, folderId);
    }

    public long insert(Doc d) {
        String sql = "INSERT INTO iw_doc (folder_id, title, summary, html_body, status, "
                + "source_name, source_url, author_id, sort_order) VALUES (?,?,?,?,?,?,?,?,?)";
        return Db.insert(sql, d.getFolderId(), d.getTitle(), d.getSummary(), d.getHtmlBody(),
                d.getStatus(), d.getSourceName(), d.getSourceUrl(), d.getAuthorId(), d.getSortOrder());
    }

    public void update(Doc d) {
        String sql = "UPDATE iw_doc SET folder_id=?, title=?, summary=?, html_body=?, status=?, "
                + "source_name=?, source_url=?, sort_order=? WHERE doc_id=?";
        Db.update(sql, d.getFolderId(), d.getTitle(), d.getSummary(), d.getHtmlBody(),
                d.getStatus(), d.getSourceName(), d.getSourceUrl(), d.getSortOrder(), d.getDocId());
    }

    public void softDelete(long id) {
        Db.update("UPDATE iw_doc SET is_deleted = 1 WHERE doc_id = ?", id);
    }

    public void increaseView(long id) {
        Db.update("UPDATE iw_doc SET view_count = view_count + 1 WHERE doc_id = ?", id);
    }

    public int countAll() {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_doc WHERE is_deleted = 0");
    }

    public int countPublished() {
        return (int) Db.queryLong(
                "SELECT COUNT(*) FROM iw_doc WHERE is_deleted = 0 AND status = 'PUBLISHED'");
    }
}
