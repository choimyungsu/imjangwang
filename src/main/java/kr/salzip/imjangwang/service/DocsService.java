package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.DocDao;
import kr.salzip.imjangwang.dao.DocFolderDao;
import kr.salzip.imjangwang.model.Doc;
import kr.salzip.imjangwang.model.DocFolder;
import kr.salzip.imjangwang.util.JsonUtil;
import kr.salzip.imjangwang.util.WebUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 자료(Docs) 업무 로직 — 폴더 트리 + 자료(HTML 문서) 관리.
 */
public class DocsService {

    private final DocFolderDao folderDao = new DocFolderDao();
    private final DocDao docDao = new DocDao();

    // ------------------------------------------------------------------
    //  폴더 (트리)
    // ------------------------------------------------------------------

    /** 공개용 폴더 트리 (사용 폴더 + 공개 자료 수). */
    public List<DocFolder> publicTree() {
        List<DocFolder> flat = folderDao.findAll(true);
        Map<Long, Integer> counts = folderDao.countDocsByFolder(true);
        for (DocFolder f : flat) {
            f.setDocCount(counts.containsKey(f.getFolderId()) ? counts.get(f.getFolderId()) : 0);
        }
        List<DocFolder> roots = folderDao.buildTree(flat);
        for (DocFolder r : roots) {
            sumCounts(r);
        }
        return roots;
    }

    /** 관리자용 폴더 트리 (숨김 포함, 전체 자료 수). */
    public List<DocFolder> adminTree() {
        List<DocFolder> flat = folderDao.findAll(false);
        Map<Long, Integer> counts = folderDao.countDocsByFolder(false);
        for (DocFolder f : flat) {
            f.setDocCount(counts.containsKey(f.getFolderId()) ? counts.get(f.getFolderId()) : 0);
        }
        List<DocFolder> roots = folderDao.buildTree(flat);
        for (DocFolder r : roots) {
            sumCounts(r);
        }
        return roots;
    }

    private int sumCounts(DocFolder f) {
        int total = f.getDocCount();
        for (DocFolder k : f.getChildren()) {
            total += sumCounts(k);
        }
        f.setTotalDocCount(total);
        return total;
    }

    /**
     * 공개 폴더 트리를 화면 표시용(전위 순회) 평면 목록으로 펼칩니다.
     * 각 항목은 {@code depth} 와 {@code totalDocCount}(하위 포함)를 가집니다.
     */
    public List<DocFolder> flattenPublicTree() {
        List<DocFolder> out = new ArrayList<DocFolder>();
        for (DocFolder r : publicTree()) {
            flatten(r, out, 0);
        }
        return out;
    }

    /** 관리자용 폴더 트리 평면 목록. */
    public List<DocFolder> flattenAdminTree() {
        List<DocFolder> out = new ArrayList<DocFolder>();
        for (DocFolder r : adminTree()) {
            flatten(r, out, 0);
        }
        return out;
    }

    private void flatten(DocFolder f, List<DocFolder> out, int guard) {
        if (guard > 40) {
            return;
        }
        out.add(f);
        for (DocFolder k : f.getChildren()) {
            flatten(k, out, guard + 1);
        }
    }

    public List<DocFolder> allFolders() {
        return folderDao.findAll(false);
    }

    public DocFolder findFolder(long id) {
        return folderDao.findById(id);
    }

    public List<DocFolder> ancestors(DocFolder f) {
        return folderDao.findAncestors(f);
    }

    public String folderPathText(long id) {
        return folderDao.pathText(id);
    }

    /** 폴더 id + 하위 폴더 id 목록. */
    public List<Long> folderSubtreeIds(long folderId) {
        List<Long> ids = new ArrayList<Long>();
        ids.add(folderId);
        ids.addAll(folderDao.findDescendantIds(folderId));
        return ids;
    }

    /**
     * 폴더 저장 (신규/수정). depth 를 부모에서 자동 계산합니다.
     * @return 저장된 folder_id
     */
    public long saveFolder(DocFolder form) {
        Long parentId = form.getParentId();
        DocFolder parent = parentId == null ? null : folderDao.findById(parentId);
        if (parentId != null && parent == null) {
            form.setParentId(null);
            parentId = null;
        }
        // 자기 자신을 부모로 지정 / 자기 하위로 이동 방지
        if (parentId != null && form.getFolderId() > 0L) {
            if (parentId.longValue() == form.getFolderId()) {
                form.setParentId(null);
                parentId = null;
            } else if (folderDao.findDescendantIds(form.getFolderId()).contains(parentId)) {
                form.setParentId(null);
                parentId = null;
            }
        }
        form.setDepth(parent == null ? 1 : parent.getDepth() + 1);

        if (form.getFolderId() > 0L) {
            folderDao.update(form);
            return form.getFolderId();
        }
        return folderDao.insert(form);
    }

    public void deleteFolder(long id) {
        folderDao.softDeleteSubtree(id);
    }

    /** 폴더 삭제 가능 여부 (하위 폴더 포함 삭제하므로 사유 없음 → 관리 화면에서 확인창 사용). */
    public boolean folderExists(long id) {
        return folderDao.findById(id) != null;
    }

    // ------------------------------------------------------------------
    //  자료
    // ------------------------------------------------------------------

    /** 공개 자료 목록 (본문 제외). */
    public List<Doc> publishedDocs() {
        return docDao.findPublishedList();
    }

    /** 공개 자료 목록 — 특정 폴더(하위 포함). */
    public List<Doc> publishedDocsInFolder(long folderId) {
        return docDao.findPublishedByFolders(folderSubtreeIds(folderId));
    }

    /** 관리자 자료 목록 (본문 제외). */
    public List<Doc> adminDocs() {
        return docDao.findAllList();
    }

    // ------------------------------------------------------------------
    //  노출 옵션 (메인 노출 · 헤드라인 · 공지)
    // ------------------------------------------------------------------

    /** 헤드라인으로 지정된 공개 자료 1건 (없으면 null). */
    public Doc headlineDoc() {
        return docDao.findHeadlineDoc();
    }

    /** 공지로 지정된 공개 자료 목록. */
    public List<Doc> noticeDocs(int limit) {
        return docDao.findNoticeDocs(limit);
    }

    /** 메인 노출로 지정된 공개 자료 목록. */
    public List<Doc> mainDocs(int limit) {
        return docDao.findMainDocs(limit);
    }

    /**
     * 메인 화면 '자료' 영역에 표시할 노출 자료 목록.
     *
     * <p>헤드라인 → 공지 → 메인 노출 순으로 앞에 두고, 중복은 제거합니다.
     * 노출 옵션이 하나도 지정되지 않은 자료는 포함하지 않습니다.</p>
     */
    public List<Doc> homeDocs(int limit) {
        List<Doc> out = new ArrayList<Doc>();
        addUnique(out, docDao.findHeadlineDoc());
        addUnique(out, docDao.findNoticeDocs(limit));
        addUnique(out, docDao.findMainDocs(limit));
        if (out.size() > limit) {
            out = new ArrayList<Doc>(out.subList(0, limit));
        }
        return out;
    }

    private void addUnique(List<Doc> out, Doc d) {
        if (d == null) {
            return;
        }
        for (Doc e : out) {
            if (e.getDocId() == d.getDocId()) {
                return;
            }
        }
        out.add(d);
    }

    private void addUnique(List<Doc> out, List<Doc> docs) {
        if (docs == null) {
            return;
        }
        for (Doc d : docs) {
            addUnique(out, d);
        }
    }

    /** 공개 자료 1건 (없거나 비공개면 null). */
    public Doc findPublished(long id) {
        Doc d = docDao.findByIdWithFolder(id);
        if (d == null || !d.isPublished()) {
            return null;
        }
        return d;
    }

    /** 관리자용 자료 1건 (비공개 포함, 본문 포함). */
    public Doc findAny(long id) {
        return docDao.findByIdWithFolder(id);
    }

    public void increaseView(long id) {
        docDao.increaseView(id);
    }

    /**
     * 자료 저장 (신규/수정).
     * <p>htmlBody 는 저장 전에 {@link kr.salzip.imjangwang.util.HtmlSanitizer#cleanDoc(String)}
     * 로 살균합니다. (script/iframe/on* 제거, 단 {@code <style>}·{@code class}·인라인 style 은
     * 유지하여 업로드한 HTML 문서의 디자인을 보존)</p>
     */
    public long saveDoc(Doc form) {
        form.setTitle(form.getTitle() == null ? "" : form.getTitle().trim());
        form.setHtmlBody(kr.salzip.imjangwang.util.HtmlSanitizer.cleanDoc(form.getHtmlBody()));
        if (form.getStatus() == null || form.getStatus().trim().isEmpty()) {
            form.setStatus("PUBLISHED");
        }
        if (form.getFolderId() != null && folderDao.findById(form.getFolderId()) == null) {
            form.setFolderId(null);
        }
        if (form.getDocId() > 0L) {
            docDao.update(form);
            return form.getDocId();
        }
        return docDao.insert(form);
    }

    public void deleteDoc(long id) {
        docDao.softDelete(id);
    }

    public int countAll() {
        return docDao.countAll();
    }

    public int countPublished() {
        return docDao.countPublished();
    }

    /** 관리자용 — 특정 폴더(하위 포함)의 자료 목록 (상태 무관). */
    public List<Doc> adminDocsInFolder(long folderId) {
        List<Long> ids = folderSubtreeIds(folderId);
        List<Doc> out = new ArrayList<Doc>();
        for (Doc d : docDao.findAllList()) {
            if (d.getFolderId() != null && ids.contains(d.getFolderId())) {
                out.add(d);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------
    //  JSON (jsTree / 자료 목록 패널용)
    // ------------------------------------------------------------------

    /**
     * jsTree 에 넘길 폴더 트리 JSON (중첩 배열).
     *
     * <p>맨 앞에 "전체 자료" 가상 루트(id="0")를 두고 그 아래에 폴더 트리를 붙입니다.
     * 각 노드는 {@code id, text, state, a_attr, data, children} 형태입니다.</p>
     */
    public String treeJson(boolean admin) {
        List<DocFolder> roots = admin ? adminTree() : publicTree();
        int total = admin ? countAll() : countPublished();

        StringBuilder sb = new StringBuilder(512);
        sb.append("[{");
        sb.append("\"id\":\"0\"");
        sb.append(",\"text\":").append(JsonUtil.quote("전체 자료"));
        sb.append(",\"state\":{\"opened\":true}");
        sb.append(",\"a_attr\":{\"data-count\":")
                .append(JsonUtil.quote(String.valueOf(total))).append('}');
        sb.append(",\"children\":[");
        for (int i = 0; i < roots.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendFolderNode(sb, roots.get(i), admin);
        }
        sb.append("]}]");
        return sb.toString();
    }

    private void appendFolderNode(StringBuilder sb, DocFolder f, boolean admin) {
        sb.append('{');
        sb.append("\"id\":").append(JsonUtil.quote(String.valueOf(f.getFolderId())));
        String text = f.getFolderName() == null ? "" : f.getFolderName();
        if (!f.isActive()) {
            text = text + " (숨김)";
        }
        sb.append(",\"text\":").append(JsonUtil.quote(text));
        sb.append(",\"state\":{\"opened\":true}");
        sb.append(",\"a_attr\":{");
        sb.append("\"data-count\":").append(JsonUtil.quote(String.valueOf(f.getTotalDocCount())));
        if (f.getDescription() != null && !f.getDescription().trim().isEmpty()) {
            sb.append(",\"title\":").append(JsonUtil.quote(f.getDescription().trim()));
        }
        sb.append('}');
        if (!f.isActive()) {
            sb.append(",\"li_attr\":{\"class\":\"iwjt-hidden\"}");
        }
        sb.append(",\"children\":[");
        List<DocFolder> kids = f.getChildren();
        for (int i = 0; i < kids.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendFolderNode(sb, kids.get(i), admin);
        }
        sb.append("]}");
    }

    /**
     * 자료 1건 메타 JSON (공개 화면의 목록 → 본문 즉시 표시용).
     *
     * <p>공개 자료가 아니거나 없으면 {@code null}. 조회수는 이 호출에서 1 증가하며
     * 응답에는 증가된 값이 담깁니다. 본문 HTML 은 담지 않고, 화면은 기존
     * {@code /archive/frame?doc=ID} iframe 을 사용합니다.</p>
     */
    public String docJson(long docId) {
        Doc d = findPublished(docId);
        if (d == null) {
            return null;
        }
        increaseView(docId);

        StringBuilder sb = new StringBuilder(256);
        sb.append("{\"docId\":").append(d.getDocId());
        sb.append(",\"title\":").append(JsonUtil.quote(d.getTitle()));
        sb.append(",\"folderId\":").append(d.getFolderId() == null ? 0L : d.getFolderId());
        sb.append(",\"folderName\":").append(JsonUtil.quote(d.getFolderName() == null ? "" : d.getFolderName()));
        sb.append(",\"updatedText\":").append(JsonUtil.quote(d.getUpdatedText()));
        sb.append(",\"viewCount\":").append(d.getViewCount() + 1L);
        sb.append(",\"sourceName\":").append(JsonUtil.quote(d.getSourceName() == null ? "" : d.getSourceName()));
        sb.append(",\"sourceUrl\":").append(JsonUtil.quote(d.getSourceUrl() == null ? "" : d.getSourceUrl()));
        sb.append(",\"featured\":").append(d.isFeatured());
        sb.append(",\"notice\":").append(d.isNotice());
        sb.append(",\"main\":").append(d.isMain());
        sb.append('}');
        return sb.toString();
    }

    /**
     * 자료 목록 패널 JSON — 특정 폴더(하위 포함)의 자료 목록.
     * folderId 0 이면 전체. admin=true 면 공개 여부와 무관하게 전체 자료.
     */
    public String docsJson(long folderId, boolean admin) {
        DocFolder folder = null;
        if (folderId > 0L) {
            folder = folderDao.findById(folderId);
            if (!admin && folder != null && !folder.isActive()) {
                folder = null;
            }
        }
        List<Doc> docs;
        if (folder == null) {
            docs = admin ? docDao.findAllList() : docDao.findPublishedList();
        } else {
            docs = admin ? adminDocsInFolder(folder.getFolderId())
                    : docDao.findPublishedByFolders(folderSubtreeIds(folder.getFolderId()));
        }

        StringBuilder sb = new StringBuilder(512);
        sb.append("{\"folderId\":").append(folder == null ? 0L : folder.getFolderId());
        sb.append(",\"folderName\":")
                .append(JsonUtil.quote(folder == null ? "전체 자료" : folder.getFolderName()));
        sb.append(",\"folderDesc\":")
                .append(JsonUtil.quote(folder == null || folder.getDescription() == null
                        ? "" : folder.getDescription()));
        sb.append(",\"total\":").append(docs.size());
        sb.append(",\"docs\":[");
        for (int i = 0; i < docs.size(); i++) {
            Doc d = docs.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append('{');
            sb.append("\"docId\":").append(d.getDocId());
            sb.append(",\"title\":").append(JsonUtil.quote(d.getTitle()));
            sb.append(",\"summary\":").append(JsonUtil.quote(d.getSummaryOrBody()));
            sb.append(",\"folderId\":").append(d.getFolderId() == null ? 0L : d.getFolderId());
            sb.append(",\"folderName\":").append(JsonUtil.quote(d.getFolderName() == null ? "" : d.getFolderName()));
            sb.append(",\"updatedText\":").append(JsonUtil.quote(d.getUpdatedText()));
            sb.append(",\"viewCount\":").append(d.getViewCount());
            sb.append(",\"status\":").append(JsonUtil.quote(d.getStatus() == null ? "" : d.getStatus()));
            sb.append(",\"statusLabel\":").append(JsonUtil.quote(d.getStatusLabel()));
            sb.append(",\"published\":").append(d.isPublished());
            sb.append(",\"featured\":").append(d.isFeatured());
            sb.append(",\"notice\":").append(d.isNotice());
            sb.append(",\"main\":").append(d.isMain());
            sb.append('}');
        }
        sb.append("]}");
        return sb.toString();
    }
}
