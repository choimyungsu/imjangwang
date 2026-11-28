<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<c:set var="ct" value="${content}" />
<c:set var="yt" value="${ct.youtubeLink}" />
<c:set var="images" value="${ct.imageFiles}" />
<c:set var="documents" value="${ct.documentFiles}" />

<div class="wrap wrap-narrow">
  <%--
    관리자 전용 상단 편집 바.
    세션에 관리자 로그인이 있을 때만 출력되며(로그아웃 방문자에게는 DOM 자체가 없음),
    버튼은 이 기사의 관리자 수정 화면으로 바로 이동합니다.
  --%>
  <c:if test="${not empty loginAdmin}">
    <div class="admin-edit-bar" id="admin-edit-bar">
      <span class="admin-edit-flag">관리자 모드 · <c:out value="${loginAdmin.adminName}"/></span>
      <div class="btn-row">
        <a class="btn btn-primary btn-sm" href="<c:out value='${ctx}'/>/admin/contents/edit?id=${ct.contentId}">이 기사 수정</a>
        <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/contents">기사 목록</a>
        <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/dashboard">대시보드</a>
      </div>
    </div>
  </c:if>

  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a>
    <c:if test="${not empty ct.primarySlug}">
      <span class="sep">/</span>
      <a href="<c:out value='${ctx}'/>/category/<c:out value='${ct.primarySlug}'/>"><c:out value="${ct.primaryName}"/></a>
    </c:if>
    <span class="sep">/</span>
    <span class="current"><c:out value="${ct.typeLabel}"/></span>
  </nav>

  <article>
    <header class="article-head">
      <span class="tag-type t-${fn:toLowerCase(ct.contentType)}"><c:out value="${ct.typeLabel}"/></span>
      <c:if test="${ct.featured}"><span class="flag on" style="margin-left:6px">헤드라인</span></c:if>
      <h1><c:out value="${ct.title}"/></h1>
      <c:if test="${not empty ct.summary}">
        <p class="sub"><c:out value="${ct.summary}"/></p>
      </c:if>
      <div class="article-byline">
        <span class="author"><c:out value="${empty ct.sourceName ? siteName : ct.sourceName}"/></span>
        <span><c:out value="${ct.publishedDateTimeText}"/></span>
        <span>조회 <c:out value="${ct.viewText}"/></span>
        <c:if test="${not empty ct.categories}">
          <span>
            <c:forEach var="cc" items="${ct.categories}" varStatus="s">
              <a href="<c:out value='${ctx}'/>/category/<c:out value='${cc.categorySlug}'/>" style="color:var(--muted)"><c:out value="${cc.categoryName}"/></a><c:if test="${not s.last}">, </c:if>
            </c:forEach>
          </span>
        </c:if>
      </div>
    </header>

    <%-- ========== 유형별 본문 ========== --%>

    <%-- YOUTUBE: 영상 플레이어 --%>
    <c:if test="${ct.contentType eq 'YOUTUBE' and not empty yt}">
      <div class="embed-wrap" data-lazy-embed="<c:out value='${yt.videoId}'/>">
        <img src="<iw:media value="${yt.thumbUrl}"/>" data-fallback="<iw:media value="${yt.thumbFallbackUrl}"/>"
             alt="<c:out value='${ct.title}'/>" style="width:100%;height:100%;object-fit:cover">
        <a class="play js-play" href="<c:out value='${yt.safeUrl}'/>" style="position:absolute;inset:0;display:grid;place-items:center;color:#fff;font-size:46px;text-shadow:0 2px 16px rgba(0,0,0,.6)">&#9654;</a>
      </div>
      <p class="help" style="font-size:12px;color:var(--muted)">영상을 클릭하면 재생됩니다. (YouTube 개인정보 보호 임베드)</p>
    </c:if>

    <%-- IMAGE: 큰 이미지 --%>
    <c:if test="${ct.contentType eq 'IMAGE' and not empty images}">
      <figure class="article-figure">
        <img src="<c:out value='${images[0].url}'/>" alt="<c:out value='${images[0].originalName}'/>">
        <figcaption><c:out value="${images[0].originalName}"/> (<c:out value="${images[0].sizeText}"/>)</figcaption>
      </figure>
    </c:if>

    <%-- POST / LINK / DOCUMENT: 대표 이미지 --%>
    <c:if test="${(ct.contentType eq 'POST' or ct.contentType eq 'LINK' or ct.contentType eq 'DOCUMENT') and ct.hasThumb}">
      <figure class="article-figure">
        <img src="<iw:media value="${ct.thumbUrl}"/>" alt="<c:out value='${ct.title}'/>">
      </figure>
    </c:if>

    <%-- GALLERY: 사진 모음 --%>
    <c:if test="${ct.contentType eq 'GALLERY' and not empty images}">
      <div class="gallery-grid">
        <c:forEach var="img" items="${images}">
          <a href="<iw:media value="${img.url}"/>" target="_blank" rel="noopener">
            <img src="<iw:media value="${img.url}"/>" alt="<c:out value='${img.originalName}'/>" loading="lazy">
          </a>
        </c:forEach>
      </div>
    </c:if>

    <%-- 본문 --%>
    <c:if test="${not empty ct.body}">
      <div class="prose">
        ${ct.body}
      </div>
    </c:if>

    <%-- 링크 (외부자료) --%>
    <c:if test="${ct.contentType eq 'LINK' and not empty ct.links}">
      <div class="source-box" style="margin-top:0">
        <strong>원문 링크</strong>
        <c:forEach var="l" items="${ct.links}">
          <c:if test="${l.linkType eq 'EXTERNAL' and not empty l.safeUrl}">
            <p style="margin:6px 0">
              <a href="<c:out value='${l.safeUrl}'/>" target="_blank" rel="noopener noreferrer nofollow"><c:out value="${l.displayTitle}"/></a>
              <span style="color:var(--muted);font-size:12px"> &middot; <c:out value="${l.domain}"/></span>
            </p>
          </c:if>
        </c:forEach>
      </div>
    </c:if>

    <%-- 문서 다운로드 --%>
    <c:if test="${not empty documents}">
      <ul class="file-list">
        <c:forEach var="f" items="${documents}">
          <li>
            <span class="name"><span class="ext"><c:out value="${f.extension}"/></span><span><c:out value="${f.originalName}"/></span></span>
            <a class="btn btn-sm" href="<iw:media value="${f.url}"/>" download>내려받기 <span class="size">(<c:out value="${f.sizeText}"/>)</span></a>
          </li>
        </c:forEach>
      </ul>
    </c:if>

    <%-- 출처 --%>
    <c:if test="${not empty ct.sourceName}">
      <div class="source-box">
        <strong>출처</strong>
        <c:choose>
          <c:when test="${not empty ct.sourceUrl}">
            <a href="<c:out value='${ct.sourceUrl}'/>" target="_blank" rel="noopener noreferrer nofollow"><c:out value="${ct.sourceName}"/></a>
          </c:when>
          <c:otherwise><c:out value="${ct.sourceName}"/></c:otherwise>
        </c:choose>
        <span style="color:var(--muted);font-size:12px"> &middot; 최종 갱신 <c:out value="${ct.updatedText}"/></span>
      </div>
    </c:if>

    <%-- 태그 --%>
    <c:if test="${not empty ct.tags}">
      <div class="tag-row">
        <c:forEach var="t" items="${ct.tags}">
          <a href="<c:out value='${ctx}'/>/search?q=<c:out value='${t.tagName}'/>" rel="tag">#<c:out value="${t.tagName}"/></a>
        </c:forEach>
      </div>
    </c:if>
  </article>

  <%-- 이전/다음 --%>
  <nav class="article-nav" aria-label="이전 다음 글">
    <c:choose>
      <c:when test="${not empty prev}">
        <a href="<c:out value='${ctx}'/>/content/${prev.contentId}">
          <span class="label">이전 기록</span>
          <c:out value="${prev.title}"/>
        </a>
      </c:when>
      <c:otherwise><span class="is-empty"><span class="label">이전 기록</span>없음</span></c:otherwise>
    </c:choose>
    <c:choose>
      <c:when test="${not empty next}">
        <a href="<c:out value='${ctx}'/>/content/${next.contentId}">
          <span class="label">다음 기록</span>
          <c:out value="${next.title}"/>
        </a>
      </c:when>
      <c:otherwise><span class="is-empty"><span class="label">다음 기록</span>없음</span></c:otherwise>
    </c:choose>
  </nav>

  <%-- 변경 이력 --%>
  <c:if test="${not empty history}">
    <section class="related-block" id="content-history">
      <h2>이 기록의 변경 이력</h2>
      <ul class="timeline">
        <c:forEach var="h" items="${history}">
          <li>
            <div class="when"><c:out value="${h.createdText}"/></div>
            <div class="what">
              <span class="tag-type"><c:out value="${h.changeLabel}"/></span>
              <c:choose>
                <c:when test="${h.titleChanged}"><span style="color:var(--muted);font-weight:400">제목 변경</span></c:when>
                <c:when test="${h.changeType eq 'STATUS'}"><span style="color:var(--muted);font-weight:400"><c:out value="${h.oldTitle}"/> &rarr; <c:out value="${h.newTitle}"/></span></c:when>
                <c:otherwise><span style="color:var(--muted);font-weight:400">내용 갱신</span></c:otherwise>
              </c:choose>
            </div>
            <div class="who"><c:out value="${h.adminName}"/></div>
          </li>
        </c:forEach>
      </ul>
    </section>
  </c:if>

  <%-- 관련 콘텐츠 --%>
  <c:if test="${not empty related}">
    <section class="related-block" id="related">
      <h2>관련 기록</h2>
      <div class="grid-2">
        <c:forEach var="r" items="${related}">
          <article class="card">
            <c:if test="${r.hasThumb}">
              <div class="card-media">
                <a href="<c:out value='${ctx}'/>/content/${r.contentId}">
                  <img src="<iw:media value="${r.thumbUrl}"/>" alt="<c:out value='${r.title}'/>" loading="lazy">
                </a>
              </div>
            </c:if>
            <h3 style="font-size:15.5px"><a href="<c:out value='${ctx}'/>/content/${r.contentId}"><c:out value="${r.title}"/></a></h3>
            <div class="card-meta"><span><c:out value="${r.publishedText}"/></span></div>
          </article>
        </c:forEach>
      </div>
    </section>
  </c:if>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
