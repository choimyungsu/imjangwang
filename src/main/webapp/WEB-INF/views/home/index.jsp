<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<c:set var="headline" value="${data.headline}" />

<%-- ===================================================================
     1. 인트로 — 임장왕이 무엇을 하는 곳인지 한 화면에서 이해되도록
     =================================================================== --%>
<div class="wrap">
  <div class="dateline">
    <span><strong>임장왕 지면</strong> &middot; <c:out value="${todayText}"/></span>
    <span>등록 콘텐츠 <fmt:formatNumber value="${data.totalCount}"/> 건</span>
  </div>
</div>

<section class="home-hero" id="home-hero" aria-labelledby="home-hero-title">
  <div class="wrap">
    <p class="home-hero-kicker"><span class="home-hero-dot" aria-hidden="true"></span>지역 개발 정보 아카이브</p>
    <h1 class="home-hero-title" id="home-hero-title">발로 뛴 기록이<br>판단의 근거가 됩니다</h1>
    <p class="home-hero-desc">
      철도 &middot; 도로 &middot; 개발 &middot; 부동산 이슈를 <strong>지역별로 쌓아가는</strong> 곳입니다.
      오늘의 뉴스로 소비하지 않고, <strong>이력</strong>으로 확인합니다.
    </p>

    <form class="home-hero-search" action="<c:out value='${ctx}'/>/search" method="get" role="search">
      <label for="hero-search" class="skip-link">검색어</label>
      <input type="search" id="hero-search" name="q" placeholder="지역 · 노선 · 단지 이름으로 찾기" maxlength="100" value="<c:out value='${currentQuery}'/>" autocomplete="off">
      <button type="submit" aria-label="검색">검색</button>
    </form>

    <ul class="home-hero-stats">
      <li><b><fmt:formatNumber value="${fn:length(navRoots)}"/></b>분야</li>
      <li><b><fmt:formatNumber value="${fn:length(data.monitoring)}"/></b>추적 중인 주제</li>
      <li><b><fmt:formatNumber value="${data.totalCount}"/></b>누적 기록</li>
    </ul>
  </div>
</section>

<%-- ===================================================================
     2. 분야 바로가기 (모바일 가로 스크롤)
     =================================================================== --%>
<c:if test="${not empty navRoots}">
  <nav class="home-chips" aria-label="분야 바로가기">
    <div class="wrap">
      <ul class="chip-rail">
        <c:forEach var="root" items="${navRoots}">
          <li>
            <a class="home-chip" href="<c:out value='${ctx}'/>/category/<c:out value='${root.categorySlug}'/>">
              <span class="home-chip-dot" aria-hidden="true"></span>
              <span><c:out value="${root.categoryName}"/></span>
            </a>
          </li>
        </c:forEach>
        <li>
          <a class="home-chip home-chip-plain" href="<c:out value='${ctx}'/>/news">
            <span>전체 소식</span>
          </a>
        </li>
      </ul>
    </div>
  </nav>
</c:if>

<div class="wrap">

  <%-- ===================================================================
       3. 오늘의 임장 (헤드라인)
       =================================================================== --%>
  <c:choose>
    <c:when test="${not empty headline}">
      <a class="lead-card${headline.hasThumb ? ' is-media' : ''}" id="headline-section"
         href="<c:out value='${ctx}'/>/content/${headline.contentId}">
        <c:if test="${headline.hasThumb}">
          <span class="lead-card-media">
            <img src="<iw:media value="${headline.thumbUrl}"/>" alt="<c:out value='${headline.title}'/>" fetchpriority="high">
          </span>
        </c:if>
        <span class="lead-card-body">
          <span class="lead-badge">오늘의 임장</span>
          <c:if test="${not empty headline.primaryName}">
            <span class="lead-cat"><c:out value="${headline.primaryName}"/></span>
          </c:if>
          <strong class="lead-title"><c:out value="${headline.title}"/></strong>
          <span class="lead-summary"><c:out value="${headline.summaryOrBody}"/></span>
          <span class="lead-meta">
            <span><c:out value="${headline.publishedText}"/></span>
            <c:if test="${not empty headline.sourceName}"><span>출처 <c:out value="${headline.sourceName}"/></span></c:if>
            <span>조회 <c:out value="${headline.viewText}"/></span>
          </span>
        </span>
      </a>
    </c:when>
    <c:otherwise>
      <div class="empty-state" style="margin:24px 0 0">
        <strong>아직 게시된 콘텐츠가 없습니다</strong>
        <p>관리자 화면에서 첫 콘텐츠를 등록하면 이 자리에 헤드라인이 표시됩니다.</p>
      </div>
    </c:otherwise>
  </c:choose>

  <%-- ===================================================================
       4. 주요 뉴스
       =================================================================== --%>
  <c:if test="${not empty data.mainNews}">
    <section class="home-section" id="main-news">
      <div class="section-head">
        <h2>주요 뉴스</h2>
        <a class="more" href="<c:out value='${ctx}'/>/news">전체 보기 <span aria-hidden="true">&rsaquo;</span></a>
      </div>
      <div class="rail rail-3">
        <c:forEach var="n" items="${data.mainNews}" end="5">
          <article class="card${n.hasThumb ? '' : ' is-textonly'}">
            <c:if test="${n.hasThumb}">
              <div class="card-media">
                <a href="<c:out value='${ctx}'/>/content/${n.contentId}" tabindex="-1" aria-hidden="true">
                  <img src="<iw:media value="${n.thumbUrl}"/>" alt="" loading="lazy">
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
        </c:forEach>
      </div>
    </section>
  </c:if>

  <%-- ===================================================================
       5. 분야별 지면
       =================================================================== --%>
  <c:forEach var="sec" items="${data.sections}" varStatus="s">
    <section class="home-section field-block" id="field-${sec.category.categorySlug}">
      <div class="section-head">
        <h2>
          <span class="num"><fmt:formatNumber value="${s.index + 1}" minIntegerDigits="2"/></span>
          <c:out value="${sec.category.categoryName}"/>
        </h2>
        <a class="more" href="<c:out value='${ctx}'/>/category/<c:out value='${sec.category.categorySlug}'/>">
          <fmt:formatNumber value="${sec.total}"/>건 &middot; 더 보기 <span aria-hidden="true">&rsaquo;</span>
        </a>
      </div>
      <c:if test="${not empty sec.category.description}">
        <p class="section-sub"><c:out value="${sec.category.description}"/></p>
      </c:if>
      <div class="rail rail-4">
        <c:forEach var="it" items="${sec.items}">
          <article class="card card-compact">
            <c:if test="${it.hasThumb}">
              <div class="card-media">
                <a href="<c:out value='${ctx}'/>/content/${it.contentId}" tabindex="-1" aria-hidden="true">
                  <img src="<iw:media value="${it.thumbUrl}"/>" alt="" loading="lazy">
                </a>
              </div>
            </c:if>
            <h3><a href="<c:out value='${ctx}'/>/content/${it.contentId}"><c:out value="${it.title}"/></a></h3>
            <div class="card-meta"><span><c:out value="${it.publishedText}"/></span></div>
          </article>
        </c:forEach>
      </div>
    </section>
  </c:forEach>

  <%-- ===================================================================
       6. 모니터링 주제
       =================================================================== --%>
  <c:if test="${not empty data.monitoring}">
    <section class="home-section" id="monitoring-topics">
      <div class="section-head">
        <h2>모니터링 주제</h2>
        <span class="more">계속 추적 중인 이슈</span>
      </div>
      <ul class="topic-grid">
        <c:forEach var="m" items="${data.monitoring}">
          <li>
            <a class="topic-card" href="<c:out value='${ctx}'/>/topic/<c:out value='${m.categorySlug}'/>">
              <c:if test="${not empty m.ancestors}">
                <span class="topic-path">
                  <c:forEach var="a" items="${m.ancestors}" varStatus="as"><c:out value="${a.categoryName}"/><c:if test="${not as.last}"> &middot; </c:if></c:forEach>
                </span>
              </c:if>
              <span class="topic-name"><span class="live-dot" aria-hidden="true"></span><c:out value="${m.categoryName}"/></span>
              <span class="topic-count">누적 기록 <fmt:formatNumber value="${m.contentCount}"/>건</span>
            </a>
          </li>
        </c:forEach>
      </ul>
    </section>
  </c:if>
</div>

<%-- ===================================================================
     7. 임장왕 영상
     =================================================================== --%>
<c:if test="${not empty data.videos}">
  <section class="video-block" id="videos">
    <div class="video-inner">
      <div class="section-head">
        <h2>임장왕 영상</h2>
        <c:if test="${not empty siteConfig['site.youtube.channel']}">
          <a class="more" href="<c:out value='${siteConfig["site.youtube.channel"]}'/>" target="_blank" rel="noopener noreferrer">채널 바로가기 <span aria-hidden="true">&rsaquo;</span></a>
        </c:if>
      </div>
      <div class="rail rail-3 rail-video">
        <c:forEach var="v" items="${data.videos}">
          <c:set var="yt" value="${v.youtubeLink}" />
          <article class="video-card">
            <a class="video-thumb" href="<c:out value='${ctx}'/>/content/${v.contentId}" tabindex="-1" aria-hidden="true">
              <c:choose>
                <c:when test="${not empty yt}">
                  <img src="<iw:media value="${yt.thumbUrl}"/>" data-fallback="<iw:media value="${yt.thumbFallbackUrl}"/>" alt="" loading="lazy">
                </c:when>
                <c:otherwise>
                  <img src="<iw:media value="${v.thumbUrl}"/>" alt="" loading="lazy">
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
  <%-- ===================================================================
       8. 많이 읽은 기록
       =================================================================== --%>
  <c:if test="${not empty data.popular}">
    <section class="home-section home-section-last" id="popular">
      <div class="section-head">
        <h2>많이 읽은 기록</h2>
        <span class="more">조회수 기준</span>
      </div>
      <ol class="rank-list">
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
