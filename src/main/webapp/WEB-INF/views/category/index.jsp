<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<c:set var="cat" value="${data.category}" />
<c:set var="basePath" value="${isTopic ? '/topic/' : '/category/'}" />

<div class="wrap">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a>
    <c:forEach var="b" items="${data.breadcrumb}">
      <span class="sep">/</span>
      <c:choose>
        <c:when test="${b.categoryId eq cat.categoryId}"><span class="current"><c:out value="${b.categoryName}"/></span></c:when>
        <c:otherwise><a href="<c:out value='${ctx}'/>/category/<c:out value='${b.categorySlug}'/>"><c:out value="${b.categoryName}"/></a></c:otherwise>
      </c:choose>
    </c:forEach>
  </nav>

  <header class="page-head">
    <c:if test="${cat.monitoring}">
      <span class="headline-eyebrow"><span class="live-dot" aria-hidden="true"></span>모니터링 주제</span>
    </c:if>
    <h1><c:out value="${cat.categoryName}"/></h1>
    <c:if test="${not empty cat.description}">
      <p class="desc"><c:out value="${cat.description}"/></p>
    </c:if>
    <div class="article-meta" style="margin-top:14px">
      <span>누적 콘텐츠 <strong><fmt:formatNumber value="${data.total}"/></strong>건</span>
      <c:if test="${not empty cat.updatedAt}"><span>최근 갱신 <c:out value="${cat.createdText}"/></span></c:if>
    </div>
  </header>

  <div class="page-body">
    <div class="layout-main">
      <div>
        <%-- 하위 카테고리 --%>
        <c:if test="${not empty data.subCategories}">
          <div class="filter-bar" style="margin-bottom:14px">
            <span class="label">하위 주제</span>
            <c:forEach var="sub" items="${data.subCategories}">
              <a class="chip" href="<c:out value='${ctx}'/>/category/<c:out value='${sub.categorySlug}'/>"><c:out value="${sub.categoryName}"/></a>
            </c:forEach>
          </div>
        </c:if>

        <%-- 유형 필터 --%>
        <div class="filter-bar" role="group" aria-label="유형 필터">
          <span class="label">유형</span>
          <a class="chip ${data.type eq 'ALL' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>">전체 <span class="n">${data.pager.total}</span></a>
          <a class="chip ${data.type eq 'POST' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>?type=POST">게시글 <span class="n">${data.typeCounts['POST'] == null ? 0 : data.typeCounts['POST']}</span></a>
          <a class="chip ${data.type eq 'YOUTUBE' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>?type=YOUTUBE">영상 <span class="n">${data.typeCounts['YOUTUBE'] == null ? 0 : data.typeCounts['YOUTUBE']}</span></a>
          <a class="chip ${data.type eq 'IMAGE' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>?type=IMAGE">사진 <span class="n">${data.typeCounts['IMAGE'] == null ? 0 : data.typeCounts['IMAGE']}</span></a>
          <a class="chip ${data.type eq 'GALLERY' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>?type=GALLERY">갤러리 <span class="n">${data.typeCounts['GALLERY'] == null ? 0 : data.typeCounts['GALLERY']}</span></a>
          <a class="chip ${data.type eq 'DOCUMENT' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>?type=DOCUMENT">문서 <span class="n">${data.typeCounts['DOCUMENT'] == null ? 0 : data.typeCounts['DOCUMENT']}</span></a>
          <a class="chip ${data.type eq 'LINK' ? 'is-on' : ''}" href="<c:out value='${ctx}'/>${basePath}<c:out value='${cat.categorySlug}'/>?type=LINK">외부자료 <span class="n">${data.typeCounts['LINK'] == null ? 0 : data.typeCounts['LINK']}</span></a>
        </div>

        <%-- 최신 정보 --%>
        <div class="section-head" style="margin-top:26px">
          <h2>최신 정보</h2>
          <span class="more">최신순</span>
        </div>

        <c:choose>
          <c:when test="${empty data.items}">
            <div class="empty-state">
              <strong>아직 기록이 없습니다</strong>
              <p>이 주제의 첫 기록이 등록되면 여기에 표시됩니다.</p>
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
                      <span><c:out value="${it.publishedText}"/></span>
                      <c:if test="${not empty it.sourceName}"><span>출처 <c:out value="${it.sourceName}"/></span></c:if>
                      <span>조회 <c:out value="${it.viewText}"/></span>
                    </div>
                  </div>
                </article>
              </c:forEach>
            </div>
            <c:out value="${data.pager.html(ctx.concat(basePath).concat(cat.categorySlug).concat('?type=').concat(data.type).concat('&amp;'))}" escapeXml="false"/>
          </c:otherwise>
        </c:choose>

        <%-- 과거 히스토리 --%>
        <c:if test="${not empty data.history}">
          <section class="related-block" id="category-history">
            <h2>과거 히스토리</h2>
            <p style="font-size:13.5px;color:var(--muted);margin:0 0 18px">
              이 주제의 콘텐츠가 언제 어떻게 갱신되었는지 시간순으로 남깁니다.
            </p>
            <ul class="timeline">
              <c:forEach var="h" items="${data.history}">
                <li>
                  <div class="when"><c:out value="${h.createdText}"/></div>
                  <div class="what">
                    <span class="tag-type"><c:out value="${h.changeLabel}"/></span>
                    <c:choose>
                      <c:when test="${h.changeType eq 'CREATE' or h.changeType eq 'UPDATE'}">
                        <a href="<c:out value='${ctx}'/>/content/${h.contentId}"><c:out value="${empty h.newTitle ? h.oldTitle : h.newTitle}"/></a>
                      </c:when>
                      <c:otherwise>
                        <c:out value="${empty h.newTitle ? h.oldTitle : h.newTitle}"/>
                        <span style="color:var(--muted);font-weight:400">(<c:out value="${h.oldTitle}"/> &rarr; <c:out value="${h.newTitle}"/>)</span>
                      </c:otherwise>
                    </c:choose>
                  </div>
                  <div class="who"><c:out value="${h.adminName}"/></div>
                </li>
              </c:forEach>
            </ul>
          </section>
        </c:if>
      </div>

      <aside class="sidebar">
        <c:if test="${not empty cat.thumbUrl}">
          <section class="side-panel">
            <h2>대표 이미지</h2>
            <img src="<iw:media value="${cat.thumbUrl}"/>" alt="<c:out value='${cat.categoryName}'/>" style="border-radius:3px">
          </section>
        </c:if>
        <c:if test="${not empty data.subCategories}">
          <section class="side-panel">
            <h2>하위 주제</h2>
            <ul>
              <c:forEach var="sub" items="${data.subCategories}">
                <li><a href="<c:out value='${ctx}'/>/category/<c:out value='${sub.categorySlug}'/>"><span><c:out value="${sub.categoryName}"/></span><span class="n">&rsaquo;</span></a></li>
              </c:forEach>
            </ul>
          </section>
        </c:if>
        <section class="side-panel">
          <h2>이 주제 안내</h2>
          <p style="font-size:13px;color:var(--muted);margin:0">
            <c:out value="${empty cat.description ? '이 주제의 콘텐츠를 시간순으로 축적합니다.' : cat.description}"/>
          </p>
        </section>
      </aside>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
