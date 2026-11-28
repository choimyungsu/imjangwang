<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<c:set var="isEdit" value="${content.contentId > 0}" />
<c:set var="ytLink" value="${content.youtubeLink}" />
<c:set var="extLink" value="${null}" />
<c:forEach var="l" items="${content.links}">
  <c:if test="${l.linkType eq 'EXTERNAL'}"><c:set var="extLink" value="${l}"/></c:if>
</c:forEach>

<form method="post" action="<c:out value='${ctx}'/>/admin/contents/save" id="content-form" enctype="application/x-www-form-urlencoded">
<input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
<input type="hidden" name="contentId" value="${content.contentId}">
<input type="hidden" name="back" value="<c:out value='${ctx}'/>/admin/contents">

<c:if test="${not empty formError}">
  <div class="flash flash-err"><c:out value="${formError}"/></div>
</c:if>

<div style="display:grid;grid-template-columns:minmax(0,1.6fr) minmax(0,1fr);gap:20px" class="editor-grid">

  <%-- ============ 좌측: 본문 ============ --%>
  <div>
    <section class="panel">
      <div class="panel-head">
        <h2>기본 정보</h2>
        <span style="font-size:12px;color:var(--muted)">${isEdit ? '수정 중' : '신규 등록'}</span>
      </div>
      <div class="panel-body">
        <div class="form-row">
          <label class="lbl" for="title">제목 <span class="req">*</span></label>
          <input class="input" type="text" id="title" name="title" required maxlength="300"
                 value="<c:out value='${content.title}'/>" placeholder="예) 검단 경명로 지하차도, 12월 말 개통 확정">
        </div>
        <div class="form-row">
          <label class="lbl" for="summary">요약 (목록·검색에 노출)</label>
          <textarea class="textarea" id="summary" name="summary" maxlength="500" style="min-height:74px"
                    placeholder="한두 문장으로 핵심을 정리하세요."><c:out value="${content.summary}"/></textarea>
        </div>
        <div class="form-row">
          <label class="lbl" for="body">본문 (HTML 허용: p, h2, ul, table, img, a …)</label>
          <textarea class="textarea is-body" id="body" name="body"><c:out value="${content.body}"/></textarea>
          <div class="help">script, iframe, on* 속성은 저장 시 자동 제거됩니다. 영상은 아래 '유튜브 URL'로 넣어 주세요.</div>
        </div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head"><h2>유형별 연결</h2></div>
      <div class="panel-body">
        <div class="form-row">
          <label class="lbl" for="youtubeUrl">유튜브 URL</label>
          <input class="input" type="url" id="youtubeUrl" name="youtubeUrl" maxlength="1000"
                 value="<c:out value='${ytLink.safeUrl}'/>" placeholder="https://www.youtube.com/watch?v=XXXXXXXXXXX">
          <div class="help">URL 입력 시 영상 ID를 자동 추출합니다. 유형을 '영상'으로 선택하면 상세 화면에 플레이어가 표시됩니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="externalUrl">외부 링크 (외부자료용)</label>
          <input class="input" type="url" id="externalUrl" name="externalUrl" maxlength="1000"
                 value="<c:out value='${extLink.safeUrl}'/>" placeholder="https://www.incheon.go.kr/...">
        </div>
        <div class="form-row">
          <label class="lbl" for="linkTitle">링크 표시명</label>
          <input class="input" type="text" id="linkTitle" name="linkTitle" maxlength="300"
                 value="<c:out value='${empty ytLink ? extLink.linkTitle : ytLink.linkTitle}'/>" placeholder="예) 인천시 도시철도 기본계획 고시">
        </div>
        <div class="form-row">
          <label class="lbl" for="thumbnailPath">대표 이미지 경로</label>
          <input class="input" type="text" id="thumbnailPath" name="thumbnailPath" maxlength="500"
                 value="<c:out value='${content.thumbnailPath}'/>" placeholder="비우면 업로드한 첫 이미지 또는 유튜브 썸네일 사용">
        </div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head">
        <h2>첨부 (사진 · PDF)</h2>
        <span style="font-size:12px;color:var(--muted)">업로드 후 자동 저장됩니다</span>
      </div>
      <div class="panel-body">
        <div class="upload-zone" id="upload-zone" tabindex="0" role="button" aria-label="파일 업로드">
          <strong>파일을 끌어다 놓거나 클릭하세요</strong>
          <small>jpg / jpeg / png / gif / webp / pdf &middot; 파일당 최대 15MB</small>
          <input type="file" id="file-input" multiple accept=".jpg,.jpeg,.png,.gif,.webp,.pdf" hidden>
        </div>
        <div id="upload-status" style="font-size:12.5px;color:var(--muted);margin-top:8px"></div>
        <ul class="upload-list" id="upload-list">
          <c:forEach var="f" items="${content.files}">
            <li class="upload-item" data-file-id="${f.fileId}">
              <div class="preview">
                <c:choose>
                  <c:when test="${f.image}"><img src="<iw:media value="${f.url}"/>" alt="<c:out value='${f.originalName}'/>"></c:when>
                  <c:otherwise><span class="doc"><c:out value="${f.extension}"/></span></c:otherwise>
                </c:choose>
              </div>
              <div class="meta" title="<c:out value='${f.originalName}'/>"><c:out value="${f.originalName}"/> &middot; <c:out value="${f.sizeText}"/></div>
              <input type="hidden" name="fileIds" value="${f.fileId}">
              <button type="button" class="del" aria-label="삭제" title="삭제"
                      data-file-id="${f.fileId}" data-content-id="${content.contentId}">&#10005;</button>
            </li>
          </c:forEach>
        </ul>
      </div>
    </section>

    <c:if test="${not empty history}">
      <section class="panel">
        <div class="panel-head"><h2>변경 이력</h2></div>
        <div class="panel-body">
          <ul class="timeline">
            <c:forEach var="h" items="${history}">
              <li>
                <div class="when"><c:out value="${h.createdText}"/></div>
                <div class="what"><span class="tag-type"><c:out value="${h.changeLabel}"/></span> <c:out value="${empty h.newTitle ? h.oldTitle : h.newTitle}"/></div>
                <div class="who"><c:out value="${h.adminName}"/></div>
              </li>
            </c:forEach>
          </ul>
        </div>
      </section>
    </c:if>
  </div>

  <%-- ============ 우측: 발행 설정 ============ --%>
  <div>
    <section class="panel">
      <div class="panel-head"><h2>발행</h2></div>
      <div class="panel-body">
        <div class="form-row">
          <label class="lbl" for="status">상태</label>
          <select class="select" id="status" name="status">
            <option value="DRAFT" ${content.status eq 'DRAFT' ? 'selected' : ''}>임시저장 (미노출)</option>
            <option value="PUBLISHED" ${content.status eq 'PUBLISHED' ? 'selected' : ''}>게시</option>
            <option value="PRIVATE" ${content.status eq 'PRIVATE' ? 'selected' : ''}>비공개</option>
          </select>
        </div>
        <div class="form-row">
          <label class="lbl" for="contentType">콘텐츠 유형</label>
          <select class="select" id="contentType" name="contentType">
            <option value="POST" ${content.contentType eq 'POST' ? 'selected' : ''}>게시글</option>
            <option value="YOUTUBE" ${content.contentType eq 'YOUTUBE' ? 'selected' : ''}>유튜브 영상</option>
            <option value="IMAGE" ${content.contentType eq 'IMAGE' ? 'selected' : ''}>단일 사진</option>
            <option value="GALLERY" ${content.contentType eq 'GALLERY' ? 'selected' : ''}>사진 갤러리</option>
            <option value="LINK" ${content.contentType eq 'LINK' ? 'selected' : ''}>외부 링크</option>
            <option value="DOCUMENT" ${content.contentType eq 'DOCUMENT' ? 'selected' : ''}>문서 (PDF)</option>
          </select>
        </div>
        <div class="form-row">
          <label class="lbl" for="publishedAt">게시 일시 (비우면 저장 시각)</label>
          <input class="input" type="datetime-local" id="publishedAt" name="publishedAt"
                 value="<c:out value='${content.publishedInput}'/>">
        </div>
        <div class="form-row">
          <label class="lbl">노출 옵션</label>
          <div class="check-row">
            <label><input type="checkbox" name="isMain" value="1" ${content.main ? 'checked' : ''}> 메인 노출</label>
            <label><input type="checkbox" name="isFeatured" value="1" ${content.featured ? 'checked' : ''}> 헤드라인</label>
            <label><input type="checkbox" name="isNotice" value="1" ${content.notice ? 'checked' : ''}> 공지</label>
          </div>
          <div class="help">헤드라인은 메인 최상단 1건에 우선 적용됩니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="sourceName">출처</label>
          <input class="input" type="text" id="sourceName" name="sourceName" maxlength="150"
                 value="<c:out value='${content.sourceName}'/>" placeholder="예) 인천 서구청">
        </div>
        <div class="form-row">
          <label class="lbl" for="sourceUrl">출처 URL</label>
          <input class="input" type="url" id="sourceUrl" name="sourceUrl" maxlength="1000"
                 value="<c:out value='${content.sourceUrl}'/>" placeholder="https://...">
        </div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head"><h2>카테고리 <span style="font-size:11px;color:var(--muted)">(복수 선택)</span></h2></div>
      <div class="panel-body">
        <div class="cat-check-grid">
          <c:forEach var="opt" items="${options}">
            <c:set var="checked" value="false" />
            <c:forEach var="cc" items="${content.categories}">
              <c:if test="${cc.categoryId eq opt.id}"><c:set var="checked" value="true" /></c:if>
            </c:forEach>
            <label><input type="checkbox" name="categoryIds" value="${opt.id}" ${checked ? 'checked' : ''}> <c:out value="${opt.label}"/></label>
          </c:forEach>
        </div>
        <div class="help">첫 번째로 선택한 카테고리가 대표 카테고리로 사용됩니다.</div>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head"><h2>태그</h2></div>
      <div class="panel-body">
        <input class="input" type="text" name="tags" id="tags" maxlength="500"
               value="<c:out value='${content.tagNamesCsv}'/>" placeholder="검단, GTX-B, 분양가">
        <div class="help">쉼표(,)로 구분. 통합검색 대상에 포함됩니다.</div>
      </div>
    </section>

    <div class="btn-row">
      <button class="btn btn-primary" type="submit"><c:out value="${isEdit ? '저장' : '등록'}"/></button>
      <a class="btn" href="<c:out value='${ctx}'/>/admin/contents">목록</a>
      <c:if test="${isEdit and content.status eq 'PUBLISHED'}">
        <a class="btn" href="<c:out value='${ctx}'/>/content/${content.contentId}" target="_blank" rel="noopener">공개 페이지 &#8599;</a>
      </c:if>
    </div>
  </div>
</div>
</form>

<script>
window.IW_UPLOAD = {
    endpoint: '<c:out value="${ctx}"/>' + '/admin/upload',
    csrf: '<c:out value="${csrfToken}"/>',
    deleteEndpoint: '<c:out value="${ctx}"/>' + '/admin/contents/file-delete'
};
</script>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
