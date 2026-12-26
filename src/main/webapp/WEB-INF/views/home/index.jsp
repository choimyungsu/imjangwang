<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<c:set var="headline" value="${data.headline}" />

<div class="wrap">
  <div class="dateline">
    <span><strong>임장왕 지면</strong> &middot; <c:out value="${todayText}"/></span>
    <span>등록 콘텐츠 <fmt:formatNumber value="${data.totalCount}"/> 건</span>
  </div>

  <c:choose>
    <c:when test="${not empty headline}">
      <section class="headline" id="headline-section">
        <c:if test="${headline.hasThumb}">
          <div class="headline-media">
            <a href="<c:out value='${ctx}'/>/content/${headline.contentId}">
              <img src="<iw:media value="${headline.thumbUrl}"/>" alt="<c:out value='${headline.title}'/>" fetchpriority="high">
            </a>
          </div>
        </c:if>
        <div class="headline-body">
          <c:if test="${not empty headline.primaryName}">
            <span class="headline-eyebrow"><c:out value="${headline.primaryName}"/></span>
          </c:if>
          <h2><a href="<c:out value='${ctx}'/>/content/${headline.contentId}"><c:out value="${headline.title}"/></a></h2>
          <p class="lead"><c:out value="${headline.summaryOrBody}"/></p>
          <div class="headline-meta">
            <span><c:out value="${headline.publishedText}"/></span>
            <c:if test="${not empty headline.sourceName}"><span>출처 <c:out value="${headline.sourceName}"/></span></c:if>
            <span>조회 <c:out value="${headline.viewText}"/></span>
          </div>
        </div>
      </section>
    </c:when>
    <c:otherwise>
      <div class="empty-state" style="margin-top:24px">
        <strong>아직 게시된 콘텐츠가 없습니다</strong>
        <p>관리자 화면에서 첫 콘텐츠를 등록하면 이 자리에 헤드라인이 표시됩니다.</p>
      </div>
    </c:otherwise>
  </c:choose>

  <%-- 주요 뉴스 --%>
  <c:if test="${not empty data.mainNews}">
    <section class="news-strip" id="main-news">
      <div class="section-head">
        <h2>주요 뉴스</h2>
        <a class="more" href="<c:out value='${ctx}'/>/news">전체 보기 &rsaquo;</a>
      </div>
      <div class="grid-3">
        <c:forEach var="n" items="${data.mainNews}" varStatus="s">
          <c:if test="${s.index < 6}">
            <article class="card">
              <c:if test="${n.hasThumb}">
                <div class="card-media">
                  <a href="<c:out value='${ctx}'/>/content/${n.contentId}">
                    <img src="<iw:media value="${n.thumbUrl}"/>" alt="<c:out value='${n.title}'/>" loading="lazy">
                  </a>
                  <c:if test="${not empty n.primaryName}"><span class="card-cat"><c:out value="${n.primaryName}"/></span></c:if>
                </div>
              </c:if>
              <h3><a href="<c:out value='${ctx}'/>/content/${n.contentId}"><c:out value="${n.title}"/></a></h3>
              <p><c:out value="${fn:substring(n.summaryOrBody, 0, 90)}"/><c:if test="${fn:length(n.summaryOrBody) > 90}">…</c:if></p>
              <div class="card-meta">
                <span class="tag-type t-${fn:toLowerCase(n.contentType)}"><c:out value="${n.typeLabel}"/></span>
                <span><c:out value="${n.publishedText}"/></span>
              </div>
            </article>
          </c:if>
        </c:forEach>
      </div>
    </section>
  </c:if>

  <%-- 자료 (노출 옵션: 헤드라인 / 공지 / 메인 노출) — 지정된 공개 자료만 표시 --%>
  <c:if test="${not empty homeDocs}">
    <section class="news-strip" id="home-docs">
      <div class="section-head">
        <h2>자료</h2>
        <a class="more" href="<c:out value='${ctx}'/>/archive">자료실 전체 보기 &rsaquo;</a>
      </div>
      <ul class="home-doc-list">
        <c:forEach var="d" items="${homeDocs}">
          <li class="home-doc-item">
            <a href="<c:out value='${ctx}'/>/archive?doc=${d.docId}">
              <c:if test="${d.featured}"><span class="flag on">헤드라인</span></c:if>
              <c:if test="${d.notice}"><span class="flag on">공지</span></c:if>
              <c:if test="${d.main}"><span class="flag on">메인</span></c:if>
              <span class="home-doc-title"><c:out value="${d.title}"/></span>
              <span class="home-doc-summary"><c:out value="${d.summaryOrBody}"/></span>
              <span class="home-doc-meta">
                <c:if test="${not empty d.folderName}"><c:out value="${d.folderName}"/> &middot; </c:if><c:out value="${d.updatedDateText}"/>
              </span>
            </a>
          </li>
        </c:forEach>
      </ul>
    </section>
  </c:if>

  <%-- 분야별 지면 --%>
  <c:forEach var="sec" items="${data.sections}">
    <section class="field-block" id="field-${sec.category.categorySlug}">
      <div class="section-head">
        <h2><span class="num">01</span><c:out value="${sec.category.categoryName}"/></h2>
        <a class="more" href="<c:out value='${ctx}'/>/category/<c:out value='${sec.category.categorySlug}'/>">
          <fmt:formatNumber value="${sec.total}"/>건 &middot; 더 보기 &rsaquo;
        </a>
      </div>
      <div class="field-grid">
        <c:forEach var="it" items="${sec.items}">
          <article class="card">
            <c:if test="${it.hasThumb}">
              <div class="card-media">
                <a href="<c:out value='${ctx}'/>/content/${it.contentId}">
                  <img src="<iw:media value="${it.thumbUrl}"/>" alt="<c:out value='${it.title}'/>" loading="lazy">
                </a>
              </div>
            </c:if>
            <h3 style="font-size:15.5px"><a href="<c:out value='${ctx}'/>/content/${it.contentId}"><c:out value="${it.title}"/></a></h3>
            <div class="card-meta"><span><c:out value="${it.publishedText}"/></span></div>
          </article>
        </c:forEach>
      </div>
    </section>
  </c:forEach>

  <%-- 모니터링 주제 --%>
  <c:if test="${not empty data.monitoring}">
    <section class="monitor-block" id="monitoring-topics">
      <div class="section-head">
        <h2>모니터링 주제</h2>
        <span class="more">계속 추적 중인 이슈</span>
      </div>
      <div class="monitor-grid">
        <c:forEach var="m" items="${data.monitoring}">
          <a class="monitor-card" href="<c:out value='${ctx}'/>/topic/<c:out value='${m.categorySlug}'/>">
            <c:if test="${not empty m.ancestors}">
              <div class="path">
                <c:forEach var="a" items="${m.ancestors}" varStatus="as"><c:out value="${a.categoryName}"/><c:if test="${not as.last}"> &middot; </c:if></c:forEach>
              </div>
            </c:if>
            <h3><span class="live-dot" aria-hidden="true"></span><c:out value="${m.categoryName}"/></h3>
            <div class="count">누적 기록 <fmt:formatNumber value="${m.contentCount}"/>건</div>
          </a>
        </c:forEach>
      </div>
    </section>
  </c:if>
</div>

<%-- 임장왕 영상 --%>
<c:if test="${not empty data.videos}">
  <section class="video-block" id="videos">
    <div class="video-inner">
      <div class="section-head">
        <h2>임장왕 영상</h2>
        <c:if test="${not empty siteConfig['site.youtube.channel']}">
          <a class="more" href="<c:out value='${siteConfig["site.youtube.channel"]}'/>" target="_blank" rel="noopener noreferrer">채널 바로가기 &rsaquo;</a>
        </c:if>
      </div>
      <div class="video-grid">
        <c:forEach var="v" items="${data.videos}">
          <c:set var="yt" value="${v.youtubeLink}" />
          <article class="video-card">
            <a class="video-thumb" href="<c:out value='${ctx}'/>/content/${v.contentId}">
              <c:choose>
                <c:when test="${not empty yt}">
                  <img src="<iw:media value="${yt.thumbUrl}"/>" data-fallback="<iw:media value="${yt.thumbFallbackUrl}"/>" alt="<c:out value='${v.title}'/>" loading="lazy">
                </c:when>
                <c:otherwise>
                  <img src="<iw:media value="${v.thumbUrl}"/>" alt="<c:out value='${v.title}'/>" loading="lazy">
                </c:otherwise>
              </c:choose>
              <span class="play" aria-hidden="true">&#9654;</span>
            </a>
            <h3><a href="<c:out value='${ctx}'/>/content/${v.contentId}"><c:out value="${v.title}"/></a></h3>
          </article>
        </c:forEach>
      </div>
    </div>
  </section>
</c:if>

<div class="wrap">
  <c:if test="${not empty data.popular}">
    <section class="news-strip" id="popular" style="border-bottom:0">
      <div class="section-head">
        <h2>많이 읽은 기록</h2>
        <span class="more">조회수 기준</span>
      </div>
      <ol class="rank-list" style="max-width:720px">
        <c:forEach var="p" items="${data.popular}">
          <li>
            <a href="<c:out value='${ctx}'/>/content/${p.contentId}">
              <c:out value="${p.title}"/>
              <span class="meta"><c:out value="${p.primaryName}"/> &middot; 조회 <c:out value="${p.viewText}"/></span>
            </a>
          </li>
        </c:forEach>
      </ol>
    </section>
  </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
