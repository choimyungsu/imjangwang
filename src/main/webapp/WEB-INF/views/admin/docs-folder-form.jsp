<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<section class="panel">
  <div class="panel-head">
    <h2><c:out value="${isEdit ? '폴더 수정' : '폴더 추가'}"/></h2>
    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/docs">자료 관리로</a>
  </div>
  <div class="panel-body">
    <c:if test="${not empty formError}">
      <div class="flash flash-err"><c:out value="${formError}"/></div>
    </c:if>

    <form method="post" action="<c:out value='${ctx}'/>/admin/docs/folder/save">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="folderId" value="${folder.folderId}">

      <div class="form-grid">
        <div class="form-row">
          <label class="lbl" for="folderName">폴더 이름 <span class="req">*</span></label>
          <input class="input" type="text" id="folderName" name="folderName" required maxlength="120"
                 value="<c:out value='${folder.folderName}'/>" placeholder="예) 도시계획 지침">
        </div>
        <div class="form-row">
          <label class="lbl" for="parentId">상위 폴더</label>
          <select class="select" id="parentId" name="parentId">
            <option value="0">— 최상위 폴더 —</option>
            <c:forEach var="opt" items="${flatFolders}">
              <c:if test="${opt.folderId ne folder.folderId}">
                <option value="${opt.folderId}" ${folder.parentId eq opt.folderId ? 'selected' : ''}>
                  <c:forEach var="i" begin="1" end="${opt.depth - 1}">　</c:forEach><c:out value="${opt.folderName}"/>
                </option>
              </c:if>
            </c:forEach>
          </select>
          <div class="help">상위를 지정하면 하위 폴더가 됩니다. depth 는 자동 계산됩니다.</div>
        </div>

        <div class="form-row is-wide">
          <label class="lbl" for="description">설명</label>
          <textarea class="textarea" id="description" name="description" maxlength="500"
                    style="min-height:74px"
                    placeholder="이 폴더에 어떤 자료를 모으는지 적어 주세요."><c:out value="${folder.description}"/></textarea>
        </div>

        <div class="form-row">
          <label class="lbl" for="sortOrder">정렬 순서</label>
          <input class="input" type="number" id="sortOrder" name="sortOrder" min="0" max="9999"
                 value="${folder.sortOrder}">
          <div class="help">숫자가 작을수록 먼저 표시됩니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl">옵션</label>
          <div class="check-row" style="padding-top:8px">
            <label><input type="checkbox" name="isActive" value="1" ${folder.active ? 'checked' : ''}> 공개</label>
          </div>
          <div class="help">공개를 끄면 비회원 자료 화면의 트리에서 숨겨집니다.</div>
        </div>
      </div>

      <div class="btn-row" style="margin-top:22px">
        <button class="btn btn-primary" type="submit"><c:out value="${isEdit ? '수정 저장' : '폴더 추가'}"/></button>
        <a class="btn" href="<c:out value='${ctx}'/>/admin/docs">취소</a>
      </div>
    </form>
  </div>
</section>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
