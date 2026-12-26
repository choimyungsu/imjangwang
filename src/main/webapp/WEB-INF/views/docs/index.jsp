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

  <div class="docs-layout" id="docsLayout">

    <%-- ===== 좌측: 폴더 트리 (약 20%) — jsTree ===== --%>
    <aside class="docs-tree docs-jstree-aside" aria-label="자료 폴더 트리">
      <div class="docs-tree-head">
        <h2>폴더</h2>
        <c:if test="${not empty loginAdmin}">
          <a class="docs-admin-link" href="<c:out value='${ctx}'/>/admin/docs">관리</a>
        </c:if>
      </div>

      <div class="iwtree-toolbar iwtree-toolbar-plain">
        <input type="search" class="iwt-search" data-role="tree-search" placeholder="폴더 검색" aria-label="폴더 검색">
      </div>

      <%-- jsTree 가 이 안에 폴더 트리를 그립니다 (docs-jstree.js). --%>
      <div id="docsJstree"
           data-mode="public"
           data-list-url="<c:out value='${ctx}'/>/api/docs/list"
           data-doc-url="<c:out value='${ctx}'/>/api/docs/doc"
           data-base-url="<c:out value='${ctx}'/>/archive"
           data-current-folder="${empty currentFolder ? 0 : currentFolder.folderId}"
           data-empty-text="등록된 폴더가 없습니다."
           aria-label="자료 폴더 트리"></div>

      <%-- jsTree 데이터(중첩 JSON) — JsonUtil 이 < > & 를 이스케이프해 출력합니다. --%>
      <script type="application/json" id="docsTreeData">${docsTreeJson}</script>
    </aside>

    <%-- ===== 우측: 자료 목록 + 본문 (약 80%) — 한 화면 안에서 나란히 ===== --%>
    <section class="docs-main" aria-label="자료 내용">
      <div class="docs-split">

        <%-- ---------- 목록 (jsTree 노드 선택 시 이 영역만 갱신) ---------- --%>
        <div class="docs-list-pane" id="docsListPane"
             data-folder="${empty currentFolder ? 0 : currentFolder.folderId}">
          <div class="section-head">
            <h2 id="docsListTitle">
              <c:choose>
                <c:when test="${not empty currentFolder}"><c:out value="${currentFolder.folderName}"/></c:when>
                <c:otherwise>전체 자료</c:otherwise>
              </c:choose>
            </h2>
            <span class="more" id="docsListCount">${fn:length(docs)}건</span>
          </div>
          <p class="doc-folder-desc" id="docsListDesc"<c:if test="${empty currentFolder or empty currentFolder.description}"> hidden</c:if>><c:out value="${currentFolder.description}"/></p>

          <div id="docsListBody">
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
                    <li class="doc-list-item${docView and doc.docId eq d.docId ? ' is-active' : ''}"
                        data-doc-id="${d.docId}">
                      <a href="<c:out value='${ctx}'/>/archive?doc=${d.docId}" data-doc-link="${d.docId}">
                        <c:if test="${d.featured}"><span class="flag on">헤드라인</span></c:if>
                        <c:if test="${d.notice}"><span class="flag on">공지</span></c:if>
                        <c:if test="${d.main}"><span class="flag on">메인</span></c:if>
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
          </div>
        </div>

        <%-- ---------- 본문 (목록에서 자료를 누르면 이 패널에 바로 표시) ---------- --%>
        <div class="docs-viewer" id="docsViewer"<c:if test="${not docView}"> hidden</c:if>>
          <article class="doc-article">

            <%-- 읽기 모드 상단 바: 목록으로 · 이전/다음 자료 · 넓게 보기(트리까지 숨김) --%>
            <nav class="doc-view-bar" aria-label="자료 이동">
              <a class="btn btn-sm" id="docViewBack" href="<c:out value='${ctx}'/>/archive<c:if test="${not empty currentFolder}">?folder=${currentFolder.folderId}</c:if>">&#9776; 목록</a>
              <span class="doc-view-nav">
                <a class="btn btn-sm" id="docViewPrev" href="#" aria-label="이전 자료" hidden>&larr; 이전</a>
                <a class="btn btn-sm" id="docViewNext" href="#" aria-label="다음 자료" hidden>다음 &rarr;</a>
              </span>
              <button type="button" class="btn btn-sm doc-view-focus-btn" id="docViewFocus" aria-pressed="false">&#8596; 넓게 보기</button>
            </nav>

            <header class="doc-article-head">
              <a class="doc-folder-chip" id="docViewChip" href="<c:out value='${ctx}'/>/archive<c:if test="${not empty currentFolder}">?folder=${currentFolder.folderId}</c:if>"<c:if test="${empty currentFolder}"> hidden</c:if>><c:out value="${currentFolder.folderName}"/></a>
              <h2 id="docViewTitle"><c:out value="${doc.title}"/></h2>
              <div class="doc-article-meta">
                <span>수정 <span id="docViewUpdated"><c:out value="${doc.updatedText}"/></span></span>
                <span id="docViewSourceNameWrap"<c:if test="${empty doc.sourceName}"> hidden</c:if>>출처 <span id="docViewSourceName"><c:out value="${doc.sourceName}"/></span></span>
                <span>조회 <span id="docViewCount"><c:out value="${doc.viewCount}"/></span></span>
              </div>
              <p class="doc-source" id="docViewSource"<c:if test="${empty doc.sourceUrl}"> hidden</c:if>>
                원문 :
                <a id="docViewSourceLink" href="<c:out value='${doc.sourceUrl}'/>" target="_blank" rel="noopener noreferrer nofollow"><c:out value="${doc.sourceUrl}"/></a>
              </p>
            </header>

            <%-- 자료 HTML 은 업로드한 문서의 <style> 을 유지하므로 사이트 CSS 와 섞이지 않도록
                 /archive/frame 에서 독립 문서로 렌더링해 iframe 으로 격리합니다. --%>
            <div class="doc-frame-wrap">
              <c:choose>
                <c:when test="${docView}">
                  <iframe class="doc-frame" id="docFrame"
                          src="<c:out value='${ctx}'/>/archive/frame?doc=${doc.docId}"
                          title="<c:out value='${doc.title}'/>"
                          loading="eager" scrolling="no"></iframe>
                </c:when>
                <c:otherwise>
                  <iframe class="doc-frame" id="docFrame"
                          src="" title="자료 본문"
                          loading="lazy" scrolling="no"></iframe>
                </c:otherwise>
              </c:choose>
            </div>
            <p class="doc-frame-fallback">
              <a id="docViewFallback" href="<c:out value='${ctx}'/>/archive/frame?doc=${doc.docId}" target="_blank" rel="noopener">자료 원문만 새 창에서 보기 &#8599;</a>
            </p>

            <div class="doc-article-foot">
              <c:if test="${not empty loginAdmin}">
                <div class="admin-edit-bar" style="margin:0 0 16px">
                  <span class="admin-edit-flag">관리자 모드 · <c:out value="${loginAdmin.adminName}"/></span>
                  <div class="btn-row">
                    <a class="btn btn-primary btn-sm" id="docViewEdit" href="<c:out value='${ctx}'/>/admin/docs/edit?docId=${doc.docId}">이 자료 편집</a>
                    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs">자료 관리</a>
                  </div>
                </div>
              </c:if>
              <a class="btn" id="docViewClose" href="<c:out value='${ctx}'/>/archive<c:if test="${not empty currentFolder}">?folder=${currentFolder.folderId}</c:if>">&larr; 목록으로</a>
            </div>
          </article>
        </div>
      </div>
    </section>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
