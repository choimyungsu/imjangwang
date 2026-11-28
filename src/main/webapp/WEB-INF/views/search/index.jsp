<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="kw" value="${searchKeyword}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a><span class="sep">/</span><span class="current">통합검색</span>
  </nav>

  <div class="page-head">
    <h1>통합검색</h1>
    <p class="desc">제목, 본문, 카테고리명, 태그, 출처를 한 번에 검색합니다.</p>
  </div>

  <div class="page-body">
    <form class="search-box-large" action="<c:out value='${ctx}'/>/search" method="get" role="search">
      <label for="q-main" class="skip-link">검색어</label>
      <input type="search" id="q-main" name="q" value="<c:out value='${kw}'/>" placeholder="예) 검단, GTX-B, 청라, 분양가" maxlength="100" autofocus>
      <button type="submit">검색</button>
    </form>

    <c:if test="${not empty kw}">
      <p class="search-summary">
        <strong><c:out value="${kw}"/></strong> 검색 결과 <strong><fmt:formatNumber value="${data.total}"/></strong>건
      </p>

      <div class="filter-bar" role="group" aria-label="검색 결과 유형 필터">
        <span class="label">유형</span>
        <a class="chip ${data.type eq 'ALL' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>">전체 <span class="n">${data.typeCounts['ALL']}</span></a>
        <a class="chip ${data.type eq 'POST' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>&amp;type=POST">게시글 <span class="n">${data.typeCounts['POST']}</span></a>
        <a class="chip ${data.type eq 'YOUTUBE' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>&amp;type=YOUTUBE">영상 <span class="n">${data.typeCounts['YOUTUBE']}</span></a>
        <a class="chip ${data.type eq 'IMAGE' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>&amp;type=IMAGE">사진 <span class="n">${data.typeCounts['IMAGE']}</span></a>
        <a class="chip ${data.type eq 'GALLERY' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>&amp;type=GALLERY">갤러리 <span class="n">${data.typeCounts['GALLERY']}</span></a>
        <a class="chip ${data.type eq 'LINK' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>&amp;type=LINK">외부자료 <span class="n">${data.typeCounts['LINK']}</span></a>
        <a class="chip ${data.type eq 'DOCUMENT' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/search?q=<c:out value='${kw}'/>&amp;type=DOCUMENT">문서 <span class="n">${data.typeCounts['DOCUMENT']}</span></a>
      </div>

      <c:choose>
        <c:when test="${empty data.items}">
          <div class="empty-state">
            <strong>'<c:out value="${kw}"/>'에 대한 결과가 없습니다</strong>
            <p>검색어를 줄이거나 다른 키워드로 시도해 보세요.</p>
          </div>
        </c:when>
        <c:otherwise>
          <div class="list-articles">
            <c:forEach var="it" items="${data.items}">
              <article class="article-row">
                <c:if test="${it.hasThumb}">
                  <a class="thumb" href="<c:out value='${ctx}'/>/content/${it.contentId}" tabindex="-1" aria-hidden="true">
                    <img src="<iw:media value="${it.thumbUrl}"/>" alt="" loading="lazy">
                  </a>
                </c:if>
                <div class="body">
                  <h3><a href="<c:out value='${ctx}'/>/content/${it.contentId}"><c:out value="${it.title}"/></a></h3>
                  <p><c:out value="${it.summaryOrBody}"/></p>
                  <div class="article-meta">
                    <span class="tag-type t-${fn:toLowerCase(it.contentType)}"><c:out value="${it.typeLabel}"/></span>
                    <c:if test="${not empty it.primarySlug}">
                      <a href="<c:out value='${ctx}'/>/category/<c:out value='${it.primarySlug}'/>" style="color:var(--muted)"><c:out value="${it.primaryName}"/></a>
                    </c:if>
                    <span><c:out value="${it.publishedText}"/></span>
                    <c:if test="${not empty it.sourceName}"><span>출처 <c:out value="${it.sourceName}"/></span></c:if>
                  </div>
                </div>
              </article>
            </c:forEach>
          </div>
          <c:out value="${data.pager.html(ctx.concat('/search?q=').concat(kw).concat('&amp;type=').concat(data.type).concat('&amp;'))}" escapeXml="false"/>
        </c:otherwise>
      </c:choose>
    </c:if>

    <c:if test="${empty kw}">
      <div style="margin-top:34px">
        <div class="empty-state">
          <strong>검색어를 입력하세요</strong>
          <p>지역명(검단·청라·김포), 노선명(GTX-B·서해선), 주제(분양가·입주물량)로 찾을 수 있습니다.</p>
        </div>
      </div>
      <c:if test="${not empty data.popularTags}">
        <section class="side-panel" style="margin-top:30px">
          <h2>많이 찾는 태그</h2>
          <div class="tagcloud">
            <c:forEach var="t" items="${data.popularTags}">
              <a href="<c:out value='${ctx}'/>/search?q=<c:out value='${t.tagName}'/>">#<c:out value="${t.tagName}"/> <span style="color:var(--muted-light)">${t.useCount}</span></a>
            </c:forEach>
          </div>
        </section>
      </c:if>
    </c:if>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
