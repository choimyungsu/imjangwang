package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.DocDao;
import kr.salzip.imjangwang.dao.DocFolderDao;
import kr.salzip.imjangwang.model.Doc;
import kr.salzip.imjangwang.model.DocFolder;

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
}
