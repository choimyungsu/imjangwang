<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div class="btn-row" style="margin-bottom:18px">
  <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/docs/new">+ 자료 추가</a>
  <a class="btn" href="<c:out value='${ctx}'/>/admin/docs/folder">+ 폴더 추가</a>
  <a class="btn" href="<c:out value='${ctx}'/>/archive" target="_blank" rel="noopener">자료 화면 &#8599;</a>
  <span style="font-size:12.5px;color:var(--muted)">
    폴더 <strong>${fn:length(flatFolders)}</strong>개 · 자료 <strong>${docTotal}</strong>건 (공개 ${publishedTotal}건)
  </span>
</div>

<div class="docs-admin-grid">

  <%-- ===== 좌측: 폴더 트리 (관리자 CRUD) ===== --%>
  <section class="panel docs-admin-panel">
    <div class="panel-head">
      <h2>자료 폴더 (트리)</h2>
      <span style="font-size:11.5px;color:var(--muted)">폴더를 선택하면 오른쪽 목록이 필터링됩니다</span>
    </div>
    <div class="panel-body">

      <div class="iwtree iwtree-admin" id="docsAdminTree"
           data-mode="admin"
           data-folder-url="<c:out value='${ctx}'/>/admin/docs/folder"
           data-delete-url="<c:out value='${ctx}'/>/admin/docs/folder/delete"
           data-csrf="<c:out value='${csrfToken}'/>"
           data-empty-text="폴더가 없습니다. [+ 폴더] 로 첫 폴더를 만들어 보세요.">

        <%-- 툴바: 추가 · 수정 · 삭제 · 모두 펼침 · 모두 접힘 · 검색 --%>
        <div class="iwtree-toolbar">
          <button type="button" class="iwt-btn iwt-add" data-act="add" title="폴더 추가 (선택한 폴더가 있으면 그 하위 폴더로 추가)">
            <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M8 2.5v11M2.5 8h11" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"/></svg>
            <span class="sr-only">폴더 추가</span>
          </button>
          <button type="button" class="iwt-btn iwt-edit" data-act="edit" disabled title="선택한 폴더 수정">
            <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M11.2 2.3l2.5 2.5-7.6 7.6-3.1.6.6-3.1 7.6-7.6z" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>
            <span class="sr-only">폴더 수정</span>
          </button>
          <button type="button" class="iwt-btn iwt-del" data-act="delete" disabled title="선택한 폴더 삭제 (하위 포함)">
            <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M3 4.5h10M6.2 2.5h3.6M4.2 4.5l.6 8.2c.05.7.6 1.3 1.3 1.3h3.8c.7 0 1.25-.6 1.3-1.3l.6-8.2" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
            <span class="sr-only">폴더 삭제</span>
          </button>
          <button type="button" class="iwt-btn iwt-exp" data-act="expandall" title="모두 펼치기">
            <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M2.5 2.5h5v5h-5zM8.5 8.5h5v5h-5zM10 4.5l2.5 2.5M6 11.5L3.5 9" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>
            <span class="sr-only">모두 펼치기</span>
          </button>
          <button type="button" class="iwt-btn iwt-col" data-act="collapseall" title="모두 접기">
            <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M2.5 2.5h5v5h-5zM8.5 8.5h5v5h-5zM12.5 4.5L10 6.5M3.5 11.5L6 9.5" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/></svg>
            <span class="sr-only">모두 접기</span>
          </button>
          <input type="search" class="iwt-search" placeholder="폴더 검색" aria-label="폴더 검색">
        </div>

        <div class="iwtree-body"></div>

        <%-- 평면 데이터 — docs-tree.js 가 중첩 트리로 그립니다 --%>
        <ul class="iwtree-src" hidden>
          <c:forEach var="f" items="${flatFolders}">
            <li data-id="${f.folderId}" data-parent="${empty f.parentId ? 0 : f.parentId}"
                data-name="<c:out value='${f.folderName}'/>"
                data-desc="<c:out value='${f.description}'/>"
                data-count="${f.totalDocCount}"
                data-active="${f.active ? 1 : 0}"
                data-current="0"></li>
          </c:forEach>
        </ul>
      </div>
    </div>
  </section>

  <%-- ===== 우측: 자료 목록 ===== --%>
  <section class="panel">
    <div class="panel-head">
      <h2>자료 목록</h2>
      <span style="font-size:12px;color:var(--muted)">총 ${docTotal}건</span>
    </div>
    <div class="docs-filter-note" id="docsFilterNote" hidden>
      선택한 폴더(하위 포함)의 자료만 표시: <strong id="docsFilterLabel"></strong>
      <button type="button" class="btn btn-sm" id="docsFilterClear">전체 보기</button>
    </div>
    <div class="panel-body is-flush">
      <c:choose>
        <c:when test="${empty docs}">
          <div class="empty-state" style="border:0">
            <strong>등록된 자료가 없습니다</strong>
            <p><b>+ 자료 추가</b>에서 HTML 파일을 올리거나 HTML 을 붙여넣어 자료를 만들 수 있습니다.</p>
          </div>
        </c:when>
        <c:otherwise>
          <table class="data-table">
            <thead>
              <tr>
                <th style="width:60px">ID</th>
                <th>제목</th>
                <th class="hide-sm" style="width:150px">폴더</th>
                <th style="width:84px">상태</th>
                <th class="hide-sm" style="width:130px">수정일</th>
                <th style="width:150px">관리</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach var="d" items="${docs}">
                <tr data-doc-folder="${empty d.folderId ? 0 : d.folderId}">
                  <td class="num">${d.docId}</td>
                  <td class="title-cell">
                    <a href="<c:out value='${ctx}'/>/admin/docs/edit?docId=${d.docId}"><c:out value="${d.title}"/></a>
                    <c:if test="${not empty d.summary}">
                      <div style="font-size:11.5px;color:var(--muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">
                        <c:out value="${d.summary}"/>
                      </div>
                    </c:if>
                  </td>
                  <td class="hide-sm" style="font-size:12px;color:var(--muted)">
                    <c:out value="${empty d.folderName ? '—' : d.folderName}"/>
                  </td>
                  <td><span class="badge badge-${fn:toLowerCase(d.status)}"><c:out value="${d.statusLabel}"/></span></td>
                  <td class="hide-sm" style="color:var(--muted);white-space:nowrap;font-size:12px"><c:out value="${d.updatedText}"/></td>
                  <td>
                    <span class="btn-row">
                      <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs/edit?docId=${d.docId}">편집</a>
                      <c:if test="${d.published}">
                        <a class="btn btn-sm" href="<c:out value='${ctx}'/>/archive?doc=${d.docId}" target="_blank" rel="noopener">보기 &#8599;</a>
                      </c:if>
                      <form method="post" action="<c:out value='${ctx}'/>/admin/docs/delete" style="display:inline"
                            onsubmit="return confirm('이 자료를 삭제할까요?');">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="docId" value="${d.docId}">
                        <button class="btn btn-sm btn-danger" type="submit">삭제</button>
                      </form>
                    </span>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>
        </c:otherwise>
      </c:choose>
    </div>
  </section>
</div>

<script src="<c:out value='${ctx}'/>/assets/js/docs-tree.js"></script>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
