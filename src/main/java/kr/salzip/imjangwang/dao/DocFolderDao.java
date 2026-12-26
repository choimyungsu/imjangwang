package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.DocFolder;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * iw_doc_folder 접근 객체. SQL 은 이 클래스에만 존재합니다.
 *
 * <p>자기참조 parent_id 로 N단계 트리를 이룹니다.
 * 트리 조립(buildTree)은 service 에서 하지 않고 여기서 처리해
 * 호출한 쪽은 완성된 트리만 받습니다.</p>
 */
public class DocFolderDao {

    private static final String COLS =
            "f.folder_id, f.parent_id, f.folder_name, f.description, f.depth, f.sort_order, "
            + "f.is_active, f.is_deleted, f.created_at, f.updated_at";

    private static final Db.RowMapper<DocFolder> MAPPER = new Db.RowMapper<DocFolder>() {
        @Override
        public DocFolder map(ResultSet rs) throws SQLException {
            DocFolder f = new DocFolder();
            f.setFolderId(rs.getLong("folder_id"));
            long pid = rs.getLong("parent_id");
            f.setParentId(rs.wasNull() ? null : pid);
            f.setFolderName(rs.getString("folder_name"));
            f.setDescription(rs.getString("description"));
            f.setDepth(rs.getInt("depth"));
            f.setSortOrder(rs.getInt("sort_order"));
            f.setActive(rs.getInt("is_active") == 1);
            f.setDeleted(rs.getInt("is_deleted") == 1);
            f.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            f.setUpdatedAt(DaoSupport.dt(rs, "updated_at"));
            return f;
        }
    };

    /** 전체 폴더 (삭제 제외). activeOnly=true 면 숨김 폴더도 제외. */
    public List<DocFolder> findAll(boolean activeOnly) {
        String sql = "SELECT " + COLS + " FROM iw_doc_folder f WHERE f.is_deleted = 0 "
                + (activeOnly ? "AND f.is_active = 1 " : "")
                + "ORDER BY f.depth ASC, f.sort_order ASC, f.folder_id ASC";
        return Db.query(sql, MAPPER);
    }

    public DocFolder findById(long id) {
        String sql = "SELECT " + COLS + " FROM iw_doc_folder f "
                + "WHERE f.folder_id = ? AND f.is_deleted = 0";
        return Db.queryOne(sql, MAPPER, id);
    }

    public long insert(DocFolder f) {
        String sql = "INSERT INTO iw_doc_folder (parent_id, folder_name, description, depth, sort_order, is_active) "
                + "VALUES (?,?,?,?,?,?)";
        return Db.insert(sql, f.getParentId(), f.getFolderName(), f.getDescription(),
                f.getDepth(), f.getSortOrder(), f.isActive() ? 1 : 0);
    }

    public void update(DocFolder f) {
        String sql = "UPDATE iw_doc_folder SET parent_id=?, folder_name=?, description=?, "
                + "depth=?, sort_order=?, is_active=? WHERE folder_id=?";
        Db.update(sql, f.getParentId(), f.getFolderName(), f.getDescription(),
                f.getDepth(), f.getSortOrder(), f.isActive() ? 1 : 0, f.getFolderId());
    }

    /** 소프트 삭제. 하위 폴더와 자료는 같은 폴더에 남지만, 공개 목록에서는 빠집니다. */
    public void softDelete(long id) {
        Db.update("UPDATE iw_doc_folder SET is_deleted = 1, is_active = 0 WHERE folder_id = ?", id);
    }

    /** 하위 폴더가 있으면 depth/부모 이동용으로 하위도 함께 소프트 삭제. */
    public void softDeleteSubtree(long id) {
        List<Long> ids = findDescendantIds(id);
        ids.add(0, id);
        for (Long fid : ids) {
            Db.update("UPDATE iw_doc_folder SET is_deleted = 1, is_active = 0 WHERE folder_id = ?", fid);
        }
    }

    public int countChildren(long id) {
        return (int) Db.queryLong(
                "SELECT COUNT(*) FROM iw_doc_folder WHERE parent_id = ? AND is_deleted = 0", id);
    }

    /** 자기 자신을 제외한 서브트리 폴더 id 목록 (depth 순). */
    public List<Long> findDescendantIds(long id) {
        List<Long> out = new ArrayList<Long>();
        List<DocFolder> all = findAll(false);
        Map<Long, List<DocFolder>> byParent = new LinkedHashMap<Long, List<DocFolder>>();
        for (DocFolder f : all) {
            Long pid = f.getParentId();
            if (!byParent.containsKey(pid)) {
                byParent.put(pid, new ArrayList<DocFolder>());
            }
            byParent.get(pid).add(f);
        }
        collect(id, byParent, out, 0);
        return out;
    }

    private void collect(Long parentId, Map<Long, List<DocFolder>> byParent, List<Long> out, int guard) {
        if (guard > 40) {
            return;
        }
        List<DocFolder> kids = byParent.get(parentId);
        if (kids == null) {
            return;
        }
        for (DocFolder k : kids) {
            out.add(k.getFolderId());
            collect(k.getFolderId(), byParent, out, guard + 1);
        }
    }

    /** 부모 체인 (루트 → 현재). */
    public List<DocFolder> findAncestors(DocFolder f) {
        List<DocFolder> chain = new ArrayList<DocFolder>();
        Long pid = f.getParentId();
        int guard = 0;
        while (pid != null && guard++ < 40) {
            DocFolder p = findById(pid);
            if (p == null) {
                break;
            }
            chain.add(0, p);
            pid = p.getParentId();
        }
        return chain;
    }

    /** 폴더별 공개 자료 수 (직접 속한 것만). */
    public Map<Long, Integer> countDocsByFolder(boolean publishedOnly) {
        Map<Long, Integer> map = new LinkedHashMap<Long, Integer>();
        String sql = "SELECT folder_id AS fid, COUNT(*) AS cnt FROM iw_doc "
                + "WHERE is_deleted = 0 AND folder_id IS NOT NULL "
                + (publishedOnly ? "AND status = 'PUBLISHED' " : "")
                + "GROUP BY folder_id";
        Db.query(sql, new Db.RowMapper<Object>() {
            @Override
            public Object map(ResultSet rs) throws SQLException {
                map.put(rs.getLong("fid"), rs.getInt("cnt"));
                return null;
            }
        });
        return map;
    }

    /** 평면 목록 → 트리 (children 채움, 원시 목록도 유지). */
    public List<DocFolder> buildTree(List<DocFolder> flat) {
        Map<Long, DocFolder> byId = new LinkedHashMap<Long, DocFolder>();
        for (DocFolder f : flat) {
            f.setChildren(new ArrayList<DocFolder>());
            byId.put(f.getFolderId(), f);
        }
        List<DocFolder> roots = new ArrayList<DocFolder>();
        for (DocFolder f : flat) {
            DocFolder parent = f.getParentId() == null ? null : byId.get(f.getParentId());
            if (parent == null) {
                roots.add(f);
            } else {
                parent.getChildren().add(f);
            }
        }
        return roots;
    }

    /** 부모 체인 문자열 (예: "지침 / 2026"). */
    public String pathText(long id) {
        DocFolder f = findById(id);
        if (f == null) {
            return "";
        }
        List<DocFolder> chain = findAncestors(f);
        StringBuilder sb = new StringBuilder();
        for (DocFolder a : chain) {
            sb.append(a.getFolderName()).append(" / ");
        }
        sb.append(f.getFolderName());
        return sb.toString();
    }
}
