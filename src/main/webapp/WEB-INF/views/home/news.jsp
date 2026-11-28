<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a><span class="sep">/</span>
    <span class="current">전체 소식</span>
  </nav>

  <div class="page-head">
    <h1>전체 소식</h1>
    <p class="desc">철도·도로·개발·부동산 이슈를 유형별로 모아 최신순으로 보여줍니다. 총 <fmt:formatNumber value="${data.total}"/>건.</p>
  </div>

  <div class="page-body">
    <div class="layout-main">
      <div>
        <%-- 유형 필터 --%>
        <div class="filter-bar" role="group" aria-label="콘텐츠 유형 필터">
          <span class="label">유형</span>
          <a class="chip ${data.type eq 'ALL' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news">전체</a>
          <a class="chip ${data.type eq 'POST' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news?type=POST">게시글</a>
          <a class="chip ${data.type eq 'YOUTUBE' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news?type=YOUTUBE">영상</a>
          <a class="chip ${data.type eq 'IMAGE' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news?type=IMAGE">사진</a>
          <a class="chip ${data.type eq 'GALLERY' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news?type=GALLERY">갤러리</a>
          <a class="chip ${data.type eq 'LINK' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news?type=LINK">외부자료</a>
          <a class="chip ${data.type eq 'DOCUMENT' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>/news?type=DOCUMENT">문서</a>
        </div>

        <c:choose>
          <c:when test="${empty data.items}">
            <div class="empty-state">
              <strong>표시할 소식이 없습니다</strong>
              <p>다른 유형을 선택해 보세요.</p>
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
                      <span>조회 <c:out value="${it.viewText}"/></span>
                    </div>
                  </div>
                </article>
              </c:forEach>
            </div>
            <c:out value="${data.pager.html(ctx.concat('/news?type=').concat(data.type).concat('&amp;'))}" escapeXml="false"/>
          </c:otherwise>
        </c:choose>
      </div>

      <aside class="sidebar">
        <section class="side-panel">
          <h2>분야별 바로가기</h2>
          <ul>
            <c:forEach var="root" items="${navRoots}">
              <li><a href="<c:out value='${ctx}'/>/category/<c:out value='${root.categorySlug}'/>"><span><c:out value="${root.categoryName}"/></span><span class="n">&rsaquo;</span></a></li>
            </c:forEach>
          </ul>
        </section>
        <c:if test="${not empty siteConfig['site.youtube.channel']}">
          <section class="side-panel">
            <h2>채널</h2>
            <ul>
              <li><a href="<c:out value='${siteConfig["site.youtube.channel"]}'/>" target="_blank" rel="noopener noreferrer"><span>유튜브 채널</span><span class="n">&#8599;</span></a></li>
            </ul>
          </section>
        </c:if>
      </aside>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
