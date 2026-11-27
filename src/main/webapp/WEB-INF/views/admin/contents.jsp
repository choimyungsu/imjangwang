<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<form method="get" action="<c:out value='${ctx}'/>/admin/contents" class="panel" style="padding:14px 18px;margin-bottom:18px">
  <div class="btn-row" style="flex-wrap:wrap;gap:10px">
    <select class="select" name="status" style="width:auto;min-width:120px">
      <option value="ALL" ${data.status eq 'ALL' ? 'selected' : ''}>상태 전체</option>
      <option value="PUBLISHED" ${data.status eq 'PUBLISHED' ? 'selected' : ''}>게시중</option>
      <option value="DRAFT" ${data.status eq 'DRAFT' ? 'selected' : ''}>임시저장</option>
      <option value="PRIVATE" ${data.status eq 'PRIVATE' ? 'selected' : ''}>비공개</option>
    </select>
    <select class="select" name="type" style="width:auto;min-width:120px">
      <option value="ALL" ${data.type eq 'ALL' ? 'selected' : ''}>유형 전체</option>
      <option value="POST" ${data.type eq 'POST' ? 'selected' : ''}>게시글</option>
      <option value="YOUTUBE" ${data.type eq 'YOUTUBE' ? 'selected' : ''}>영상</option>
      <option value="IMAGE" ${data.type eq 'IMAGE' ? 'selected' : ''}>사진</option>
      <option value="GALLERY" ${data.type eq 'GALLERY' ? 'selected' : ''}>갤러리</option>
      <option value="LINK" ${data.type eq 'LINK' ? 'selected' : ''}>외부자료</option>
      <option value="DOCUMENT" ${data.type eq 'DOCUMENT' ? 'selected' : ''}>문서</option>
    </select>
    <select class="select" name="categoryId" style="width:auto;min-width:160px">
      <option value="0">카테고리 전체</option>
      <c:forEach var="opt" items="${options}">
        <option value="${opt.id}" ${data.categoryId eq opt.id ? 'selected' : ''}><c:out value="${opt.label}"/></option>
      </c:forEach>
    </select>
    <input class="input" type="search" name="keyword" value="<c:out value='${data.keyword}'/>" placeholder="제목·요약 검색" style="width:auto;min-width:180px;flex:1">
    <button class="btn" type="submit">필터 적용</button>
    <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/contents/new">+ 새 콘텐츠</a>
  </div>
</form>

<section class="panel">
  <div class="panel-head">
    <h2>콘텐츠 목록</h2>
    <span style="font-size:12px;color:var(--muted)">총 <fmt:formatNumber value="${data.total}"/>건</span>
  </div>
  <div class="panel-body is-flush">
    <table class="data-table">
      <thead>
        <tr>
          <th style="width:60px">ID</th>
          <th>제목</th>
          <th class="hide-sm" style="width:80px">유형</th>
          <th class="hide-sm">카테고리</th>
          <th style="width:84px">상태</th>
          <th class="hide-sm" style="width:90px">조회</th>
          <th class="hide-sm" style="width:110px">등록일</th>
          <th style="width:150px">관리</th>
        </tr>
      </thead>
      <tbody>
        <c:forEach var="it" items="${data.items}">
          <tr>
            <td class="num">${it.contentId}</td>
            <td class="title-cell">
              <a href="<c:out value='${ctx}'/>/admin/contents/edit?id=${it.contentId}"><c:out value="${it.title}"/></a>
              <c:if test="${it.main}"><span class="flag on" style="margin-left:6px">메인</span></c:if>
              <c:if test="${it.featured}"><span class="flag on">헤드라인</span></c:if>
            </td>
            <td class="hide-sm"><span class="tag-type t-${fn:toLowerCase(it.contentType)}"><c:out value="${it.typeLabel}"/></span></td>
            <td class="hide-sm" style="font-size:12px;color:var(--muted)">
              <c:forEach var="cc" items="${it.categories}" varStatus="s"><c:out value="${cc.categoryName}"/><c:if test="${not s.last}">, </c:if></c:forEach>
            </td>
            <td><span class="badge badge-${fn:toLowerCase(it.status)}"><c:out value="${it.statusLabel}"/></span></td>
            <td class="hide-sm" style="color:var(--muted)"><fmt:formatNumber value="${it.viewCount}"/></td>
            <td class="hide-sm" style="color:var(--muted);white-space:nowrap"><c:out value="${it.publishedText}"/></td>
            <td>
              <span class="btn-row">
                <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/contents/edit?id=${it.contentId}">수정</a>
                <c:if test="${it.status ne 'PUBLISHED'}">
                  <form method="post" action="<c:out value='${ctx}'/>/admin/contents/status" style="display:inline">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="contentId" value="${it.contentId}">
                    <input type="hidden" name="status" value="PUBLISHED">
                    <button class="btn btn-sm btn-primary" type="submit">게시</button>
                  </form>
                </c:if>
                <c:if test="${it.status eq 'PUBLISHED'}">
                  <form method="post" action="<c:out value='${ctx}'/>/admin/contents/status" style="display:inline">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="contentId" value="${it.contentId}">
                    <input type="hidden" name="status" value="PRIVATE">
                    <button class="btn btn-sm" type="submit">비공개</button>
                  </form>
                </c:if>
                <form method="post" action="<c:out value='${ctx}'/>/admin/contents/delete" style="display:inline"
                      onsubmit="return confirm('이 콘텐츠를 삭제할까요? (이력은 남습니다)');">
                  <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                  <input type="hidden" name="contentId" value="${it.contentId}">
                  <button class="btn btn-sm btn-danger" type="submit">삭제</button>
                </form>
              </span>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty data.items}">
          <tr><td colspan="8" class="empty-row">조건에 맞는 콘텐츠가 없습니다.</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</section>

<c:set var="qs" value="${ctx}/admin/contents?status=${data.status}&amp;type=${data.type}&amp;keyword=${data.keyword}&amp;categoryId=${empty data.categoryId ? 0 : data.categoryId}&amp;"/>
<c:out value="${data.pager.html(qs)}" escapeXml="false"/>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
