package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.CategoryDao;
import kr.salzip.imjangwang.dao.ContentDao;
import kr.salzip.imjangwang.model.Category;
import kr.salzip.imjangwang.util.WebUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 카테고리 업무 로직: 트리 구성, 경로 계산, CRUD 및 삭제 제약.
 */
public class CategoryService {

    private final CategoryDao dao = new CategoryDao();
    private final ContentDao contentDao = new ContentDao();

    public List<Category> findAll(boolean activeOnly) {
        return dao.findAll(activeOnly);
    }

    public List<Category> tree(boolean activeOnly) {
        return dao.buildTree(dao.findAll(activeOnly));
    }

    public Category findBySlug(String slug) {
        if (slug == null || slug.trim().isEmpty()) {
            return null;
        }
        Category c = dao.findBySlug(slug.trim());
        if (c == null) {
            return null;
        }
        attachNavigation(c);
        c.setContentCount(dao.countContents(c.getCategoryId()));
        return c;
    }

    public Category findById(long id) {
        return dao.findById(id);
    }

    /** breadcrumb(조상) + children 채우기. */
    public void attachNavigation(Category c) {
        if (c == null) {
            return;
        }
        c.setAncestors(dao.findAncestors(c));
        List<Category> kids = dao.findByParent(c.getCategoryId(), true);
        c.setChildren(kids);
    }

    /** breadcrumb 전체 경로 (루트 → 자신). */
    public List<Category> breadcrumb(Category c) {
        List<Category> list = new ArrayList<Category>(dao.findAncestors(c));
        list.add(c);
        return list;
    }

    public List<Long> descendantIds(Category c) {
        return dao.findDescendantIds(c.getCategoryId(), true);
    }

    public List<Category> roots(boolean activeOnly) {
        return dao.findRoots(activeOnly);
    }

    public List<Category> findByParent(Long parentId, boolean activeOnly) {
        return dao.findByParent(parentId, activeOnly);
    }

    public List<Category> monitoring(int limit) {
        List<Category> list = dao.findMonitoring(limit);
        for (Category c : list) {
            c.setContentCount(dao.countContents(c.getCategoryId()));
            List<Category> anc = dao.findAncestors(c);
            c.setAncestors(anc);
        }
        return list;
    }

    public List<Category> mainCategories(int limit) {
        return dao.findMainCategories(limit);
    }

    public int countAll() {
        return dao.countAll();
    }

    public int countMonitoring() {
        return dao.countMonitoring();
    }

    /**
     * 저장 (신규/수정). depth 는 부모를 따라 자동 계산.
     * @return 저장된 카테고리 id
     */
    public long save(Category form) {
        Category parent = form.getParentId() == null ? null : dao.findById(form.getParentId());
        if (form.getParentId() != null && parent == null) {
            form.setParentId(null);
        }
        // 자기 자신을 부모로 지정 방지
        if (form.getParentId() != null && form.getParentId() == form.getCategoryId()) {
            form.setParentId(null);
            parent = null;
        }
        form.setDepth(parent == null ? 1 : parent.getDepth() + 1);

        String slug = form.getCategorySlug();
        if (slug == null || slug.trim().isEmpty()) {
            slug = WebUtil.slugify(form.getCategoryName());
        }
        slug = slug.trim().toLowerCase().replaceAll("[^0-9a-z\\uAC00-\\uD7A3-]", "-")
                .replaceAll("-{2,}", "-").replaceAll("^-|-$", "");
        // 중복 슬러그면 suffix
        String base = slug;
        int n = 2;
        while (dao.slugExists(slug, form.getCategoryId())) {
            slug = base + "-" + n++;
        }
        form.setCategorySlug(slug);

        if (form.getCategoryId() > 0) {
            dao.update(form);
            return form.getCategoryId();
        }
        return dao.insert(form);
    }

    /** 삭제 가능 여부 검사. */
    public String deleteBlockReason(long categoryId) {
        if (dao.countChildren(categoryId) > 0) {
            return "하위 카테고리가 있어 삭제할 수 없습니다. 하위 카테고리를 먼저 이동하거나 삭제하세요.";
        }
        int cnt = dao.countContents(categoryId);
        if (cnt > 0) {
            return "연결된 콘텐츠가 " + cnt + "건 있어 삭제할 수 없습니다. 콘텐츠의 카테고리를 먼저 변경하세요.";
        }
        return null;
    }

    public void softDelete(long categoryId) {
        dao.softDelete(categoryId);
    }

    public void updateSort(long categoryId, int sortOrder) {
        dao.updateSort(categoryId, sortOrder);
    }

    /** 메인 분야별 블록용: 루트 카테고리 + 최신 콘텐츠. */
    public Map<String, Object> mainSections(int limit) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        List<Category> mains = dao.findMainCategories(6);
        if (mains.isEmpty()) {
            mains = dao.findRoots(true);
        }
        List<Map<String, Object>> sections = new ArrayList<Map<String, Object>>();
        for (Category c : mains) {
            Map<String, Object> sec = new LinkedHashMap<String, Object>();
            sec.put("category", c);
            List<Long> ids = dao.findDescendantIds(c.getCategoryId(), true);
            sec.put("items", contentDao.findByCategoryIds(ids, null, 0, limit));
            sec.put("total", contentDao.countByCategoryIds(ids, null));
            sections.add(sec);
        }
        out.put("sections", sections);
        return out;
    }

    /** 선택 목록 (폼 셀렉트박스용, 계층 표시 문자열 포함). */
    public List<Map<String, Object>> flatOptions() {
        List<Category> all = dao.findAll(false);
        Map<Long, List<Category>> byParent = new LinkedHashMap<Long, List<Category>>();
        List<Category> roots = new ArrayList<Category>();
        for (Category c : all) {
            if (c.getParentId() == null) {
                roots.add(c);
            } else {
                List<Category> kids = byParent.get(c.getParentId());
                if (kids == null) {
                    kids = new ArrayList<Category>();
                    byParent.put(c.getParentId(), kids);
                }
                kids.add(c);
            }
        }
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Category r : roots) {
            addOption(out, r, 0, byParent);
        }
        return out;
    }

    private void addOption(List<Map<String, Object>> out, Category c, int level,
                           Map<Long, List<Category>> byParent) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", c.getCategoryId());
        m.put("name", c.getCategoryName());
        m.put("label", repeat("　", level) + (level > 0 ? "└ " : "") + c.getCategoryName());
        m.put("depth", c.getDepth());
        out.add(m);
        List<Category> kids = byParent.get(c.getCategoryId());
        if (kids != null) {
            for (Category k : kids) {
                addOption(out, k, level + 1, byParent);
            }
        }
    }

    private static String repeat(String s, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            sb.append(s);
        }
        return sb.toString();
    }

    public List<Category> emptyList() {
        return Collections.emptyList();
    }

    // ==================== 사이트맵 화면 (/sitemap) ====================

    /**
     * 사이트맵 화면용 분야 목록.
     *
     * <p>활성 카테고리 트리를 전개 순서(루트 → 하위 → 하위의 하위)로 펼쳐
     * {@link SitemapCategory#getLevel()} 로 들여쓰기만 한 평면 목록을 돌려줍니다.
     * 각 분야에는 <b>직접 연결된 공개 콘텐츠 수</b>(ownCount) 와
     * <b>하위 포함 콘텐츠 수</b>(totalCount) 를 함께 채웁니다.</p>
     */
    public List<kr.salzip.imjangwang.model.SitemapCategory> sitemapTree() {
        List<Category> flat = dao.findAll(true);
        List<Category> roots = dao.buildTree(flat);

        Map<Long, Integer> own = contentDao.countPublishedByCategory();

        List<kr.salzip.imjangwang.model.SitemapCategory> out =
                new ArrayList<kr.salzip.imjangwang.model.SitemapCategory>();
        for (Category r : roots) {
            addSitemapNode(out, r, 0, own);
        }
        return out;
    }

    private int addSitemapNode(List<kr.salzip.imjangwang.model.SitemapCategory> out,
                               Category c, int level, Map<Long, Integer> own) {
        kr.salzip.imjangwang.model.SitemapCategory n =
                new kr.salzip.imjangwang.model.SitemapCategory();
        n.setCategoryId(c.getCategoryId());
        n.setName(c.getCategoryName());
        n.setSlug(c.getCategorySlug());
        n.setDescription(c.getDescription());
        n.setMonitoring(c.isMonitoring());
        n.setLevel(level);

        Integer cnt = own.get(Long.valueOf(c.getCategoryId()));
        int ownCount = cnt == null ? 0 : cnt.intValue();
        n.setOwnCount(ownCount);

        int total = ownCount;
        List<Category> kids = c.getChildren();
        if (kids != null) {
            for (Category k : kids) {
                total += addSitemapNode(out, k, level + 1, own);
            }
        }
        n.setTotalCount(total);
        out.add(n);
        return total;
    }
}
