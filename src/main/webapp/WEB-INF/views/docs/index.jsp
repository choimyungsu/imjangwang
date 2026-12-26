<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<c:set var="docView" value="${not empty doc}" />

<div class="wrap wrap-wide">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a><span class="sep">/</span>
    <c:choose>
      <c:when test="${docView}">
        <a href="<c:out value='${ctx}'/>/archive">자료</a>
        <c:forEach var="c" items="${crumbs}">
          <span class="sep">/</span>
          <a href="<c:out value='${ctx}'/>/archive?folder=${c.folderId}"><c:out value="${c.folderName}"/></a>
        </c:forEach>
        <c:if test="${not empty currentFolder}">
          <span class="sep">/</span>
          <a href="<c:out value='${ctx}'/>/archive?folder=${currentFolder.folderId}"><c:out value="${currentFolder.folderName}"/></a>
        </c:if>
        <span class="sep">/</span>
        <span class="current"><c:out value="${doc.title}"/></span>
      </c:when>
      <c:when test="${not empty currentFolder}">
        <a href="<c:out value='${ctx}'/>/archive">자료</a><span class="sep">/</span>
        <span class="current"><c:out value="${currentFolder.folderName}"/></span>
      </c:when>
      <c:otherwise>
        <span class="current">자료</span>
      </c:otherwise>
    </c:choose>
  </nav>

  <div class="page-head">
    <h1>자료</h1>
    <p class="desc">임장왕이 정리한 개발 자료실입니다. 왼쪽 폴더 트리에서 분류를 고르고, 오른쪽에서 자료를 읽습니다.</p>
  </div>

  <div class="docs-layout">

    <%-- ===== 좌측: 폴더 트리 (약 20%) ===== --%>
    <aside class="docs-tree iwtree" id="docsTree"
           data-mode="public"
           data-folder-link="<c:out value='${ctx}'/>/archive?folder="
           data-empty-text="등록된 폴더가 없습니다."
           aria-label="자료 폴더 트리">
      <div class="docs-tree-head">
        <h2>폴더</h2>
        <c:if test="${not empty loginAdmin}">
          <a class="docs-admin-link" href="<c:out value='${ctx}'/>/admin/docs">관리</a>
        </c:if>
      </div>

      <div class="iwtree-toolbar iwtree-toolbar-plain">
        <input type="search" class="iwt-search" placeholder="폴더 검색" aria-label="폴더 검색">
      </div>

      <a class="docs-tree-all-link ${empty currentFolder and not docView ? 'is-current' : ''}"
         href="<c:out value='${ctx}'/>/archive">전체 자료 <span class="n">${totalDocs}</span></a>

      <%-- 폴더 데이터(평면) — docs-tree.js 가 중첩 트리로 그립니다. --%>
      <ul class="iwtree-src" hidden>
        <c:forEach var="f" items="${flattenTree}">
          <li data-id="${f.folderId}" data-parent="${empty f.parentId ? 0 : f.parentId}"
              data-name="<c:out value='${f.folderName}'/>"
              data-desc="<c:out value='${f.description}'/>"
              data-count="${f.totalDocCount}"
              data-active="${f.active ? 1 : 0}"
              data-current="${(not empty currentFolder and currentFolder.folderId eq f.folderId) ? 1 : 0}"></li>
        </c:forEach>
      </ul>

      <div class="iwtree-body"></div>
    </aside>

    <%-- ===== 우측: 자료 본문 (약 80%) ===== --%>
    <section class="docs-main" aria-label="자료 내용">

      <c:choose>
        <%-- ---------- 자료 1건 보기 ---------- --%>
        <c:when test="${docView}">
          <article class="doc-article">
            <header class="doc-article-head">
              <c:if test="${not empty currentFolder}">
                <a class="doc-folder-chip" href="<c:out value='${ctx}'/>/archive?folder=${currentFolder.folderId}">
                  <c:out value="${currentFolder.folderName}"/>
                </a>
              </c:if>
              <h2><c:out value="${doc.title}"/></h2>
              <div class="doc-article-meta">
                <span>수정 <c:out value="${doc.updatedText}"/></span>
                <c:if test="${not empty doc.sourceName}">
                  <span>출처 <c:out value="${doc.sourceName}"/></span>
                </c:if>
                <span>조회 <c:out value="${doc.viewCount}"/></span>
              </div>
              <c:if test="${not empty doc.sourceUrl}">
                <p class="doc-source">
                  원문 :
                  <a href="<c:out value='${doc.sourceUrl}'/>" target="_blank" rel="noopener noreferrer nofollow"><c:out value="${doc.sourceUrl}"/></a>
                </p>
              </c:if>
            </header>

            <%-- 자료 HTML 은 업로드한 문서의 <style> 을 유지하므로 사이트 CSS 와 섞이지 않도록
                 /archive/frame 에서 독립 문서로 렌더링해 iframe 으로 격리합니다. --%>
            <div class="doc-frame-wrap">
              <iframe class="doc-frame" id="docFrame"
                      src="<c:out value='${ctx}'/>/archive/frame?doc=${doc.docId}"
                      title="<c:out value='${doc.title}'/>"
                      loading="eager" scrolling="no"></iframe>
            </div>
            <p class="doc-frame-fallback">
              <a href="<c:out value='${ctx}'/>/archive/frame?doc=${doc.docId}" target="_blank" rel="noopener">자료 원문만 새 창에서 보기 &#8599;</a>
            </p>

            <div class="doc-article-foot">
              <c:if test="${not empty loginAdmin}">
                <div class="admin-edit-bar" style="margin:0 0 16px">
                  <span class="admin-edit-flag">관리자 모드 · <c:out value="${loginAdmin.adminName}"/></span>
                  <div class="btn-row">
                    <a class="btn btn-primary btn-sm" href="<c:out value='${ctx}'/>/admin/docs/edit?docId=${doc.docId}">이 자료 편집</a>
                    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs">자료 관리</a>
                  </div>
                </div>
              </c:if>
              <a class="btn" href="<c:out value='${ctx}'/>/archive<c:if test="${not empty currentFolder}">?folder=${currentFolder.folderId}</c:if>">&larr; 목록으로</a>
            </div>
          </article>
        </c:when>

        <%-- ---------- 자료 목록 ---------- --%>
        <c:otherwise>
          <div class="section-head">
            <h2>
              <c:choose>
                <c:when test="${not empty currentFolder}"><c:out value="${currentFolder.folderName}"/></c:when>
                <c:otherwise>전체 자료</c:otherwise>
              </c:choose>
            </h2>
            <span class="more">${fn:length(docs)}건</span>
          </div>
          <c:if test="${not empty currentFolder and not empty currentFolder.description}">
            <p class="doc-folder-desc"><c:out value="${currentFolder.description}"/></p>
          </c:if>

          <c:choose>
            <c:when test="${empty docs}">
              <div class="empty-state">
                <strong>표시할 자료가 없습니다</strong>
                <p>관리자가 자료를 올리면 이곳에 표시됩니다.</p>
              </div>
            </c:when>
            <c:otherwise>
              <ul class="doc-list">
                <c:forEach var="d" items="${docs}">
                  <li class="doc-list-item">
                    <a href="<c:out value='${ctx}'/>/archive?doc=${d.docId}">
                      <span class="doc-list-title"><c:out value="${d.title}"/></span>
                    </a>
                    <p class="doc-list-summary"><c:out value="${d.summary}"/></p>
                    <div class="doc-list-meta">
                      <c:if test="${not empty d.folderName}">
                        <span class="doc-folder-chip"><c:out value="${d.folderName}"/></span>
                      </c:if>
                      <span><c:out value="${d.updatedText}"/></span>
                      <span>조회 <c:out value="${d.viewCount}"/></span>
                    </div>
                  </li>
                </c:forEach>
              </ul>
            </c:otherwise>
          </c:choose>
        </c:otherwise>
      </c:choose>
    </section>
  </div>
</div>

<script src="<c:out value='${ctx}'/>/assets/js/docs-tree.js"></script>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
