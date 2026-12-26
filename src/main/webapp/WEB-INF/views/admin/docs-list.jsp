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
  <section class="panel">
    <div class="panel-head">
      <h2>자료 폴더 (트리)</h2>
      <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs/folder">+ 폴더</a>
    </div>
    <div class="panel-body">
      <c:choose>
        <c:when test="${empty flatFolders}">
          <div class="empty-state" style="padding:26px 12px">
            <strong>폴더가 없습니다</strong>
            <p>먼저 자료를 분류할 폴더를 만들어 주세요.</p>
          </div>
        </c:when>
        <c:otherwise>
          <ul class="docs-admin-tree">
            <c:forEach var="f" items="${flatFolders}">
              <li class="docs-admin-node docs-admin-lv${f.depth}">
                <div class="docs-admin-row">
                  <span class="docs-admin-name" title="<c:out value='${f.description}'/>">
                    <c:out value="${f.folderName}"/>
                    <c:if test="${not f.active}"><span class="flag">숨김</span></c:if>
                  </span>
                  <span class="docs-admin-count" title="하위 폴더 포함 자료 수">${f.totalDocCount}</span>
                </div>
                <div class="docs-admin-actions">
                  <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs/folder?parentId=${f.folderId}" title="이 폴더의 하위 폴더 추가">+ 하위</a>
                  <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs/new?folderId=${f.folderId}" title="이 폴더에 자료 추가">+ 자료</a>
                  <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs/folder?id=${f.folderId}">수정</a>
                  <form method="post" action="<c:out value='${ctx}'/>/admin/docs/folder/delete" style="display:inline"
                        onsubmit="return confirm('이 폴더를 삭제할까요? 하위 폴더도 함께 삭제됩니다. (자료는 보존되지만 폴더에서 빠집니다)');">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="folderId" value="${f.folderId}">
                    <button class="btn btn-sm btn-danger" type="submit">삭제</button>
                  </form>
                </div>
              </li>
            </c:forEach>
          </ul>
        </c:otherwise>
      </c:choose>
    </div>
  </section>

  <%-- ===== 우측: 자료 목록 ===== --%>
  <section class="panel">
    <div class="panel-head">
      <h2>자료 목록</h2>
      <span style="font-size:12px;color:var(--muted)">총 ${docTotal}건</span>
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
                <tr>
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

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
