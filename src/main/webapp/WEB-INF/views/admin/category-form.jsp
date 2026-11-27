<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<c:set var="isEdit" value="${category.categoryId > 0}" />

<section class="panel">
  <div class="panel-head">
    <h2><c:out value="${isEdit ? '카테고리 수정' : '카테고리 등록'}"/></h2>
    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/categories">목록으로</a>
  </div>
  <div class="panel-body">
    <c:if test="${not empty formError}">
      <div class="flash flash-err"><c:out value="${formError}"/></div>
    </c:if>

    <form method="post" action="<c:out value='${ctx}'/>/admin/categories/save">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="categoryId" value="${category.categoryId}">

      <div class="form-grid">
        <div class="form-row">
          <label class="lbl" for="categoryName">카테고리명 <span class="req">*</span></label>
          <input class="input" type="text" id="categoryName" name="categoryName" required maxlength="100"
                 value="<c:out value='${category.categoryName}'/>" placeholder="예) 검단-경명로">
        </div>
        <div class="form-row">
          <label class="lbl" for="categorySlug">슬러그 (URL)</label>
          <input class="input" type="text" id="categorySlug" name="categorySlug" maxlength="150"
                 value="<c:out value='${category.categorySlug}'/>" placeholder="비우면 자동 생성 (예: geomdan-gyeongmyeong)">
          <div class="help">URL: /category/<span id="slug-preview"><c:out value="${empty category.categorySlug ? 'slug' : category.categorySlug}"/></span> 또는 /topic/...</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="parentId">상위 카테고리</label>
          <select class="select" id="parentId" name="parentId">
            <option value="0">— 최상위 (1단계) —</option>
            <c:forEach var="opt" items="${options}">
              <c:if test="${opt.id ne category.categoryId}">
                <option value="${opt.id}" ${category.parentId eq opt.id ? 'selected' : ''}>
                  <c:out value="${opt.label}"/>
                </option>
              </c:if>
            </c:forEach>
          </select>
          <div class="help">상위를 지정하면 depth가 자동 계산됩니다 (최대 3단계 권장).</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="sortOrder">정렬 순서</label>
          <input class="input" type="number" id="sortOrder" name="sortOrder" min="0" max="9999"
                 value="${category.sortOrder}">
          <div class="help">숫자가 작을수록 먼저 노출됩니다.</div>
        </div>

        <div class="form-row is-wide">
          <label class="lbl" for="description">설명</label>
          <textarea class="textarea" id="description" name="description" maxlength="500"
                    placeholder="이 주제에서 무엇을 추적하는지 한두 문장으로 적어 주세요."><c:out value="${category.description}"/></textarea>
        </div>

        <div class="form-row">
          <label class="lbl" for="thumbnailPath">대표 이미지 경로</label>
          <input class="input" type="text" id="thumbnailPath" name="thumbnailPath" maxlength="500"
                 value="<c:out value='${category.thumbnailPath}'/>" placeholder="/assets/images/cat-road.svg 또는 업로드 경로">
          <div class="help">이미지는 콘텐츠 등록 화면에서 업로드 후 경로를 붙여넣을 수 있습니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl">옵션</label>
          <div class="check-row" style="padding-top:8px">
            <label><input type="checkbox" name="isActive" value="1" ${category.active ? 'checked' : ''}> 사용</label>
            <label><input type="checkbox" name="isMonitoring" value="1" ${category.monitoring ? 'checked' : ''}> 모니터링 주제</label>
            <label><input type="checkbox" name="isMain" value="1" ${category.main ? 'checked' : ''}> 메인 노출</label>
          </div>
          <div class="help">모니터링 주제는 메인 '모니터링 주제' 블록과 /topic/ URL 로 노출됩니다.</div>
        </div>
      </div>

      <div class="btn-row" style="margin-top:22px">
        <button class="btn btn-primary" type="submit"><c:out value="${isEdit ? '수정 저장' : '등록' }"/></button>
        <a class="btn" href="<c:out value='${ctx}'/>/admin/categories">취소</a>
        <c:if test="${isEdit}">
          <a class="btn" href="<c:out value='${ctx}'/>/category/<c:out value='${category.categorySlug}'/>" target="_blank" rel="noopener">공개 페이지 보기 &#8599;</a>
        </c:if>
      </div>
    </form>
  </div>
</section>

<script>
(function () {
    var nameEl = document.getElementById('categoryName');
    var slugEl = document.getElementById('categorySlug');
    var preview = document.getElementById('slug-preview');
    var editing = <c:out value="${isEdit ? 'true' : 'false'}"/>;
    function slugify(s) {
        return String(s).trim().toLowerCase()
            .replace(/[^0-9a-z\uAC00-\uD7A3\s-]/g, '')
            .replace(/\s+/g, '-').replace(/-{2,}/g, '-').replace(/^-|-$/g, '');
    }
    function sync() {
        var v = slugEl.value.trim();
        preview.textContent = (v ? slugify(v) : slugify(nameEl.value)) || 'slug';
    }
    if (nameEl && slugEl) {
        nameEl.addEventListener('input', function () {
            if (!editing && !slugEl.dataset.touched) { sync(); }
        });
        slugEl.addEventListener('input', function () { slugEl.dataset.touched = '1'; sync(); });
        sync();
    }
})();
</script>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
