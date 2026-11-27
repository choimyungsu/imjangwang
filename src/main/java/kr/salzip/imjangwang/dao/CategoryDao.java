package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.model.Category;
import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * iw_category 접근 객체. SQL 은 이 클래스에만 존재합니다.
 */
public class CategoryDao {

    private static final String COLS =
            "c.category_id, c.parent_id, c.category_name, c.category_slug, c.description, "
            + "c.thumbnail_path, c.depth, c.sort_order, c.is_active, c.is_monitoring, c.is_main, "
            + "c.is_deleted, c.created_at, c.updated_at";

    private final Db.RowMapper<Category> MAPPER = new Db.RowMapper<Category>() {
        @Override
        public Category map(ResultSet rs) throws SQLException {
            Category c = new Category();
            c.setCategoryId(rs.getLong("category_id"));
            long pid = rs.getLong("parent_id");
            c.setParentId(rs.wasNull() ? null : pid);
            c.setCategoryName(rs.getString("category_name"));
            c.setCategorySlug(rs.getString("category_slug"));
            c.setDescription(rs.getString("description"));
            c.setThumbnailPath(rs.getString("thumbnail_path"));
            c.setDepth(rs.getInt("depth"));
            c.setSortOrder(rs.getInt("sort_order"));
            c.setActive(rs.getInt("is_active") == 1);
            c.setMonitoring(rs.getInt("is_monitoring") == 1);
            c.setMain(rs.getInt("is_main") == 1);
            c.setDeleted(rs.getInt("is_deleted") == 1);
            c.setCreatedAt(DaoSupport.dt(rs, "created_at"));
            c.setUpdatedAt(DaoSupport.dt(rs, "updated_at"));
            return c;
        }
    };

    /** 전체 (삭제 제외). activeOnly=true 면 숨김 카테고리도 제외. */
    public List<Category> findAll(boolean activeOnly) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE c.is_deleted = 0 "
                + (activeOnly ? "AND c.is_active = 1 " : "")
                + "ORDER BY c.depth ASC, c.sort_order ASC, c.category_id ASC";
        return Db.query(sql, MAPPER);
    }

    public Category findById(long id) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE c.category_id = ? AND c.is_deleted = 0";
        return Db.queryOne(sql, MAPPER, id);
    }

    public Category findBySlug(String slug) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE c.category_slug = ? AND c.is_deleted = 0";
        return Db.queryOne(sql, MAPPER, slug);
    }

    public boolean slugExists(String slug, long excludeId) {
        String sql = "SELECT COUNT(*) FROM iw_category WHERE category_slug = ? AND category_id <> ?";
        return Db.queryLong(sql, slug, excludeId) > 0;
    }

    public long insert(Category c) {
        String sql = "INSERT INTO iw_category (parent_id, category_name, category_slug, description, "
                + "thumbnail_path, depth, sort_order, is_active, is_monitoring, is_main) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?)";
        return Db.insert(sql, c.getParentId(), c.getCategoryName(), c.getCategorySlug(),
                c.getDescription(), c.getThumbnailPath(), c.getDepth(), c.getSortOrder(),
                c.isActive() ? 1 : 0, c.isMonitoring() ? 1 : 0, c.isMain() ? 1 : 0);
    }

    public void update(Category c) {
        String sql = "UPDATE iw_category SET parent_id=?, category_name=?, category_slug=?, description=?, "
                + "thumbnail_path=?, depth=?, sort_order=?, is_active=?, is_monitoring=?, is_main=? "
                + "WHERE category_id=?";
        Db.update(sql, c.getParentId(), c.getCategoryName(), c.getCategorySlug(), c.getDescription(),
                c.getThumbnailPath(), c.getDepth(), c.getSortOrder(),
                c.isActive() ? 1 : 0, c.isMonitoring() ? 1 : 0, c.isMain() ? 1 : 0, c.getCategoryId());
    }

    /** 소프트 삭제 (연결 콘텐츠는 보존). */
    public void softDelete(long id) {
        Db.update("UPDATE iw_category SET is_deleted = 1, is_active = 0 WHERE category_id = ?", id);
    }

    public void updateSort(long id, int sortOrder) {
        Db.update("UPDATE iw_category SET sort_order = ? WHERE category_id = ?", sortOrder, id);
    }

    public int countChildren(long id) {
        return (int) Db.queryLong(
                "SELECT COUNT(*) FROM iw_category WHERE parent_id = ? AND is_deleted = 0", id);
    }

    /** 카테고리에 직접 연결된 공개 콘텐츠 수. */
    public int countContents(long id) {
        return (int) Db.queryLong(
                "SELECT COUNT(DISTINCT cc.content_id) FROM iw_content_category cc "
                        + "JOIN iw_content ct ON ct.content_id = cc.content_id "
                        + "WHERE cc.category_id = ? AND ct.status = 'PUBLISHED'", id);
    }

    /** 조상 체인 (breadcrumb). 루트 → 현재 순. */
    public List<Category> findAncestors(Category c) {
        List<Category> chain = new ArrayList<Category>();
        Long pid = c.getParentId();
        int guard = 0;
        while (pid != null && guard++ < 10) {
            Category parent = findById(pid);
            if (parent == null) {
                break;
            }
            chain.add(0, parent);
            pid = parent.getParentId();
        }
        return chain;
    }

    /** 하위 카테고리 ID 전체 (자신 포함). */
    public List<Long> findDescendantIds(long rootId, boolean includeSelf) {
        List<Category> all = findAll(false);
        Map<Long, List<Category>> byParent = new LinkedHashMap<Long, List<Category>>();
        for (Category c : all) {
            Long p = c.getParentId();
            if (!byParent.containsKey(p)) {
                byParent.put(p, new ArrayList<Category>());
            }
            byParent.get(p).add(c);
        }
        List<Long> out = new ArrayList<Long>();
        if (includeSelf) {
            out.add(rootId);
        }
        List<Long> queue = new ArrayList<Long>();
        queue.add(rootId);
        int guard = 0;
        while (!queue.isEmpty() && guard++ < 5000) {
            Long cur = queue.remove(0);
            List<Category> kids = byParent.get(cur);
            if (kids == null) {
                continue;
            }
            for (Category k : kids) {
                out.add(k.getCategoryId());
                queue.add(k.getCategoryId());
            }
        }
        return out;
    }

    /** depth 1 카테고리 (메인 내비게이션). */
    public List<Category> findRoots(boolean activeOnly) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE c.parent_id IS NULL AND c.is_deleted = 0 "
                + (activeOnly ? "AND c.is_active = 1 " : "")
                + "ORDER BY c.sort_order ASC, c.category_id ASC";
        return Db.query(sql, MAPPER);
    }

    public List<Category> findByParent(Long parentId, boolean activeOnly) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE "
                + (parentId == null ? "c.parent_id IS NULL" : "c.parent_id = ?")
                + " AND c.is_deleted = 0 "
                + (activeOnly ? "AND c.is_active = 1 " : "")
                + "ORDER BY c.sort_order ASC, c.category_id ASC";
        return parentId == null ? Db.query(sql, MAPPER) : Db.query(sql, MAPPER, parentId);
    }

    public List<Category> findMonitoring(int limit) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE c.is_monitoring = 1 "
                + "AND c.is_active = 1 AND c.is_deleted = 0 ORDER BY c.sort_order ASC, c.category_id ASC "
                + "LIMIT " + Math.max(1, limit);
        return Db.query(sql, MAPPER);
    }

    public List<Category> findMainCategories(int limit) {
        String sql = "SELECT " + COLS + " FROM iw_category c WHERE c.is_main = 1 "
                + "AND c.is_active = 1 AND c.is_deleted = 0 ORDER BY c.depth ASC, c.sort_order ASC, c.category_id ASC "
                + "LIMIT " + Math.max(1, limit);
        return Db.query(sql, MAPPER);
    }

    public int countAll() {
        return (int) Db.queryLong("SELECT COUNT(*) FROM iw_category WHERE is_deleted = 0");
    }

    public int countMonitoring() {
        return (int) Db.queryLong(
                "SELECT COUNT(*) FROM iw_category WHERE is_deleted = 0 AND is_active = 1 AND is_monitoring = 1");
    }

    /**
     * 여러 콘텐츠의 카테고리를 한 번에 로딩 (N+1 방지).
     * is_primary DESC 정렬이므로 각 목록의 첫 항목이 대표 카테고리입니다.
     */
    public Map<Long, List<Category>> findCategoriesForContents(List<Long> contentIds) {
        Map<Long, List<Category>> map = new LinkedHashMap<Long, List<Category>>();
        if (contentIds == null || contentIds.isEmpty()) {
            return map;
        }
        String sql = "SELECT cc.content_id AS cc_content_id, " + COLS
                + " FROM iw_content_category cc "
                + "JOIN iw_category c ON c.category_id = cc.category_id "
                + "WHERE cc.content_id IN (" + DaoSupport.placeholders(contentIds.size()) + ") "
                + "AND c.is_deleted = 0 "
                + "ORDER BY cc.content_id ASC, cc.is_primary DESC, c.depth ASC, c.sort_order ASC";
        Db.query(sql, new Db.RowMapper<Category>() {
            @Override
            public Category map(ResultSet rs) throws SQLException {
                Category c = MAPPER.map(rs);
                long cid = rs.getLong("cc_content_id");
                List<Category> list = map.get(cid);
                if (list == null) {
                    list = new ArrayList<Category>();
                    map.put(cid, list);
                }
                list.add(c);
                return c;
            }
        }, contentIds.toArray());
        return map;
    }

    /** 전체를 트리로 조립 (루트 목록 반환, children 채움). */
    public List<Category> buildTree(List<Category> flat) {
        Map<Long, Category> index = new LinkedHashMap<Long, Category>();
        for (Category c : flat) {
            index.put(c.getCategoryId(), c);
            c.setChildren(new ArrayList<Category>());
        }
        List<Category> roots = new ArrayList<Category>();
        for (Category c : flat) {
            if (c.getParentId() != null && index.containsKey(c.getParentId())) {
                Category parent = index.get(c.getParentId());
                parent.getChildren().add(c);
                c.setParentName(parent.getCategoryName());
            } else {
                roots.add(c);
            }
        }
        return roots;
    }
}
