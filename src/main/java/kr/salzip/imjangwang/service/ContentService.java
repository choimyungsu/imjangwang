package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.CategoryDao;
import kr.salzip.imjangwang.dao.ContentDao;
import kr.salzip.imjangwang.dao.ContentFileDao;
import kr.salzip.imjangwang.dao.ContentHistoryDao;
import kr.salzip.imjangwang.dao.ContentLinkDao;
import kr.salzip.imjangwang.dao.TagDao;
import kr.salzip.imjangwang.model.Category;
import kr.salzip.imjangwang.model.Content;
import kr.salzip.imjangwang.model.ContentFile;
import kr.salzip.imjangwang.model.ContentLink;
import kr.salzip.imjangwang.model.ContentHistory;
import kr.salzip.imjangwang.util.Db;
import kr.salzip.imjangwang.util.Pager;
import kr.salzip.imjangwang.util.WebUtil;
import kr.salzip.imjangwang.util.YoutubeUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 콘텐츠 업무 로직. 등록/수정 시 카테고리·태그·파일·링크를 한 트랜잭션으로 연결하고
 * 변경 이력을 남깁니다.
 */
public class ContentService {

    private final ContentDao contentDao = new ContentDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final ContentFileDao fileDao = new ContentFileDao();
    private final ContentLinkDao linkDao = new ContentLinkDao();
    private final TagDao tagDao = new TagDao();
    private final ContentHistoryDao historyDao = new ContentHistoryDao();
    private final CategoryService categoryService = new CategoryService();

    // ==================== 공개 화면 ====================

    /** 메인 페이지 데이터 일괄 조회. */
    public Map<String, Object> homeData(int headlineCount, int newsCount) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();

        Content headline = contentDao.findHeadline();
        map.put("headline", headline);

        List<Content> mainNews = contentDao.findMainList(Math.max(newsCount, 5));
        if (headline != null) {
            List<Content> rest = new ArrayList<Content>();
            for (Content c : mainNews) {
                if (c.getContentId() != headline.getContentId()) {
                    rest.add(c);
                }
            }
            mainNews = rest;
        }
        map.put("mainNews", mainNews);

        // 분야별 블록
        List<Category> roots = categoryDao.findRoots(true);
        List<Map<String, Object>> sections = new ArrayList<Map<String, Object>>();
        for (Category root : roots) {
            List<Long> ids = categoryDao.findDescendantIds(root.getCategoryId(), true);
            List<Content> items = contentDao.findByCategoryIds(ids, null, 0, 4);
            if (items.isEmpty()) {
                continue;
            }
            Map<String, Object> sec = new LinkedHashMap<String, Object>();
            sec.put("category", root);
            sec.put("items", items);
            sec.put("total", contentDao.countByCategoryIds(ids, null));
            sections.add(sec);
        }
        map.put("sections", sections);

        // 모니터링 주제
        map.put("monitoring", categoryService.monitoring(8));

        // 임장왕 영상
        map.put("videos", contentDao.search(null, "YOUTUBE", 0, 3));

        // 인기
        map.put("popular", contentDao.findPopular(5));

        map.put("totalCount", contentDao.countPublished());
        return map;
    }

    /** 카테고리 페이지 데이터. */
    public Map<String, Object> categoryData(String slug, String type, int page, int size) {
        Category category = categoryService.findBySlug(slug);
        if (category == null) {
            return null;
        }
        List<Long> ids = categoryService.descendantIds(category);
        long total = contentDao.countByCategoryIds(ids, type);
        Pager pager = new Pager(page, size, total);
        List<Content> items = contentDao.findByCategoryIds(ids, type, pager.getOffset(), pager.getSize());

        Map<String, Integer> typeCounts = contentDao.countByTypeInCategory(ids);

        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("category", category);
        map.put("breadcrumb", categoryService.breadcrumb(category));
        map.put("items", items);
        map.put("pager", pager);
        map.put("typeCounts", typeCounts);
        map.put("type", type == null || type.isEmpty() ? "ALL" : type);
        map.put("total", total);
        map.put("history", historyDao.findByCategoryIds(ids, 12));
        map.put("subCategories", categoryDao.findByParent(category.getCategoryId(), true));
        return map;
    }

    /** 전체 소식 목록. */
    public Map<String, Object> newsData(String type, int page, int size) {
        long total;
        List<Content> items;
        if (type == null || type.isEmpty() || "ALL".equals(type)) {
            total = contentDao.countPublished();
            Pager pager = new Pager(page, size, total);
            items = contentDao.findPublished(pager.getOffset(), pager.getSize());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("items", items);
            m.put("pager", pager);
            m.put("total", total);
            m.put("type", "ALL");
            return m;
        }
        // 유형 필터는 검색 인프라 재사용
        total = contentDao.countSearch(null, type);
        Pager pager = new Pager(page, size, total);
        items = contentDao.search(null, type, pager.getOffset(), pager.getSize());
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("items", items);
        m.put("pager", pager);
        m.put("total", total);
        m.put("type", type);
        return m;
    }

    /** 통합 검색. */
    public Map<String, Object> searchData(String keyword, String type, int page, int size) {
        long total = contentDao.countSearch(keyword, type);
        Pager pager = new Pager(page, size, total);
        List<Content> items = contentDao.search(keyword, type, pager.getOffset(), pager.getSize());

        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("keyword", keyword);
        map.put("type", type == null || type.isEmpty() ? "ALL" : type);
        map.put("items", items);
        map.put("pager", pager);
        map.put("total", total);

        // 유형별 건수
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        counts.put("ALL", (int) contentDao.countSearch(keyword, null));
        counts.put("POST", (int) contentDao.countSearch(keyword, "POST"));
        counts.put("YOUTUBE", (int) contentDao.countSearch(keyword, "YOUTUBE"));
        counts.put("IMAGE", (int) contentDao.countSearch(keyword, "IMAGE"));
        counts.put("GALLERY", (int) contentDao.countSearch(keyword, "GALLERY"));
        counts.put("LINK", (int) contentDao.countSearch(keyword, "LINK"));
        counts.put("DOCUMENT", (int) contentDao.countSearch(keyword, "DOCUMENT"));
        map.put("typeCounts", counts);
        map.put("popularTags", tagDao.findPopular(15));
        return map;
    }

    /** 콘텐츠 상세. */
    public Content detail(long contentId, boolean publishedOnly) {
        return contentDao.findById(contentId, publishedOnly);
    }

    /** 조회수 증가 (동일 방문자 중복 방지). */
    public void countView(long contentId, String viewerKey) {
        if (contentDao.tryRecordView(contentId, viewerKey)) {
            contentDao.increaseView(contentId);
        }
    }

    public List<Content> related(long contentId, int limit) {
        return contentDao.findRelated(contentId, limit);
    }

    public Content prevOf(Content c) {
        if (c == null || c.getPublishedAt() == null) {
            return null;
        }
        return contentDao.findPrev(c.getContentId(), c.getPublishedAt().toString().replace('T', ' '));
    }

    public Content nextOf(Content c) {
        if (c == null || c.getPublishedAt() == null) {
            return null;
        }
        return contentDao.findNext(c.getContentId(), c.getPublishedAt().toString().replace('T', ' '));
    }

    public List<ContentHistory> history(long contentId) {
        return historyDao.findByContentId(contentId, 30);
    }

    // ==================== 관리자 ====================

    public Map<String, Object> adminList(String status, String type, String keyword, Long categoryId,
                                         int page, int size) {
        long total = contentDao.adminCount(status, type, keyword, categoryId);
        Pager pager = new Pager(page, size, total);
        List<Content> items = contentDao.adminList(status, type, keyword, categoryId,
                pager.getOffset(), pager.getSize());
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("items", items);
        map.put("pager", pager);
        map.put("total", total);
        map.put("status", status == null || status.isEmpty() ? "ALL" : status);
        map.put("type", type == null || type.isEmpty() ? "ALL" : type);
        map.put("keyword", keyword == null ? "" : keyword);
        map.put("categoryId", categoryId);
        return map;
    }

    public Content findForEdit(long id) {
        return contentDao.findById(id, false);
    }

    /**
     * 콘텐츠 저장. 신규면 insert 후 관계 저장, 기존이면 diff 이력 기록.
     *
     * @param c         폼 값이 담긴 콘텐츠
     * @param categoryIds 선택 카테고리
     * @param tagCsv    "태그1,태그2"
     * @param fileIds   이미 업로드된 파일 ID 목록
     * @param youtubeUrl 유튜브 URL (없으면 null)
     * @param externalUrl 외부 링크
     * @param adminId   작업 관리자
     * @return contentId
     */
    public long save(final Content c, final long[] categoryIds, final String tagCsv,
                     final long[] fileIds, final String youtubeUrl, final String externalUrl,
                     final String linkTitle, final long adminId) {

        final boolean isNew = c.getContentId() <= 0;
        final Content old = isNew ? null : contentDao.findById(c.getContentId(), false);

        // 본문 XSS 살균 (허용 태그/속성만 통과)
        c.setBody(kr.salzip.imjangwang.util.HtmlSanitizer.clean(c.getBody()));

        // 유튜브 ID 추출 및 썸네일 보정
        final String videoId = YoutubeUtil.extractVideoId(youtubeUrl);
        if (videoId != null && (c.getThumbnailPath() == null || c.getThumbnailPath().isEmpty())) {
            // 썸네일은 화면에서 영상 썸네일로 대체되므로 DB 저장 생략
        }

        final long[] newId = new long[1];
        Db.inTransaction(con -> {
            if (isNew) {
                newId[0] = contentDao.insert(c);
            } else {
                newId[0] = c.getContentId();
                contentDao.update(c);
            }
            long cid = newId[0];

            // 카테고리
            Db.update("DELETE FROM iw_content_category WHERE content_id = ?", cid);
            if (categoryIds != null) {
                boolean first = true;
                for (long catId : categoryIds) {
                    if (catId <= 0) {
                        continue;
                    }
                    Db.update("INSERT IGNORE INTO iw_content_category (content_id, category_id, is_primary) "
                            + "VALUES (?,?,?)", cid, catId, first ? 1 : 0);
                    first = false;
                }
            }

            // 링크 (유튜브/외부)
            linkDao.deleteByContentId(cid);
            if (videoId != null) {
                ContentLink yt = new ContentLink();
                yt.setContentId(cid);
                yt.setLinkType("YOUTUBE");
                yt.setLinkUrl("https://www.youtube.com/watch?v=" + videoId);
                yt.setVideoId(videoId);
                yt.setLinkTitle(linkTitle);
                linkDao.insert(yt);
            } else if (externalUrl != null && !externalUrl.trim().isEmpty()
                    && YoutubeUtil.isSafeUrl(externalUrl)) {
                ContentLink ex = new ContentLink();
                ex.setContentId(cid);
                ex.setLinkType("EXTERNAL");
                ex.setLinkUrl(externalUrl.trim());
                ex.setLinkTitle(linkTitle);
                linkDao.insert(ex);
            }

            // 파일 연결 (업로드 시 content_id = NULL 인 임시 상태로 저장된 파일을 연결)
            //
            // ★ 주의: 임시 업로드는 content_id 가 0 이 아니라 NULL 입니다.
            //   (ContentFileDao.insert 가 content_id<=0 을 NULL 로 넣습니다.
            //    스키마도 'NULL = 임시 업로드' 이며 FK 가 걸려 있어 0 은 넣을 수 없습니다)
            //   따라서 'content_id = 0' 조건은 절대 매칭되지 않아
            //   사진이 콘텐츠에 붙지 않고 화면에 나타나지 않았습니다.
            //   → IS NULL 로 비교하고, 다시 저장(수정)할 때도 재연결되도록 함께 갱신합니다.
            if (fileIds != null) {
                for (long fid : fileIds) {
                    if (fid > 0) {
                        Db.update("UPDATE iw_content_file SET content_id = ? "
                                        + "WHERE file_id = ? AND (content_id IS NULL OR content_id = ?)",
                                cid, fid, cid);
                    }
                }
            }

            // 대표 썸네일 자동 지정
            if (c.getThumbnailPath() == null || c.getThumbnailPath().trim().isEmpty()) {
                ContentFile img = fileDao.findFirstImage(cid);
                if (img != null) {
                    Db.update("UPDATE iw_content SET thumbnail_path = ? WHERE content_id = ?",
                            img.getFilePath(), cid);
                }
            }
        });

        long cid = newId[0];

        // 태그 (트랜잭션 밖에서 안전하게)
        tagDao.syncTags(cid, tagCsv);

        // 이력
        if (isNew) {
            historyDao.insert(cid, adminId, "CREATE", null, c.getTitle(), null, c.getBody());
        } else if (old != null) {
            boolean changed = !equalsStr(old.getTitle(), c.getTitle())
                    || !equalsStr(old.getBody(), c.getBody())
                    || !equalsStr(old.getSummary(), c.getSummary());
            if (changed) {
                historyDao.insert(cid, adminId, "UPDATE",
                        old.getTitle(), c.getTitle(), old.getBody(), c.getBody());
            }
            if (!equalsStr(old.getStatus(), c.getStatus())) {
                historyDao.insert(cid, adminId, "STATUS", old.getStatus(), c.getStatus(), null, null);
            }
        }
        return cid;
    }

    private static boolean equalsStr(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }

    public void changeStatus(long id, String status, long adminId) {
        Content old = contentDao.findById(id, false);
        contentDao.updateStatus(id, status);
        if (old != null) {
            historyDao.insert(id, adminId, "STATUS", old.getStatus(), status, null, null);
        }
    }

    public void delete(long id, long adminId) {
        Content old = contentDao.findById(id, false);
        contentDao.softDelete(id);
        if (old != null) {
            historyDao.insert(id, adminId, "DELETE", old.getTitle(), null, null, null);
        }
    }

    /** 파일 삭제 (DB 행만; 실제 파일은 FileStorageService 가 처리). */
    public ContentFile findFile(long fileId) {
        return fileDao.findById(fileId);
    }

    public void removeFile(long fileId) {
        fileDao.delete(fileId);
    }

    public Map<String, Object> dashboardData() {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        map.put("totalContents", contentDao.countAll());
        map.put("monthContents", contentDao.countThisMonth());
        map.put("draftContents", contentDao.countDraft());
        map.put("publishedContents", contentDao.countPublishedAll());
        map.put("totalViews", contentDao.totalViews());
        map.put("recent", contentDao.findRecent(8));
        map.put("popular", contentDao.findPopular(5));
        map.put("monitoringCount", categoryService.countMonitoring());
        map.put("categoryCount", categoryService.countAll());
        return map;
    }

    public List<Content> latestInCategory(Category c, int limit) {
        List<Long> ids = categoryService.descendantIds(c);
        return contentDao.findByCategoryIds(ids, null, 0, limit);
    }

    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    public String summaryOf(Content c) {
        return WebUtil.cut(c.getSummaryOrBody(), 120);
    }
}
