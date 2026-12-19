<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a><span class="sep">/</span>
    <span class="current">사이트맵</span>
  </nav>

  <div class="page-head">
    <h1>사이트맵</h1>
    <p class="desc">
      임장왕의 모든 지면을 한눈에 정리했습니다. 분야(주제)를 누르면 해당 지면으로 이동하고,
      오른쪽 숫자는 연결된 공개 콘텐츠 수입니다.
    </p>
  </div>

  <div class="page-body">
    <div class="layout-main">
      <div>

        <%-- ===== 분야별 지면 ===== --%>
        <div class="section-head">
          <h2>분야별 지면</h2>
          <span class="more">하위 주제 포함</span>
        </div>

        <c:choose>
          <c:when test="${empty sitemapTree}">
            <div class="empty-state">
              <strong>등록된 분야가 없습니다</strong>
              <p>관리자 화면에서 분야를 만들면 여기에 나타납니다.</p>
            </div>
          </c:when>
          <c:otherwise>
            <ul class="sitemap-tree" aria-label="분야별 지면 목록">
              <c:forEach var="node" items="${sitemapTree}">
                <li class="sitemap-node sitemap-lv${node.level}${node.monitoring ? ' is-topic' : ''}">
                  <a href="<c:out value='${ctx}'/>${node.url}">
                    <span class="sitemap-name">
                      <c:if test="${node.monitoring}"><span class="live-dot" aria-hidden="true"></span></c:if>
                      <c:out value="${node.name}"/>
                    </span>
                    <span class="sitemap-meta">
                      <c:if test="${node.monitoring}"><span class="sitemap-tag">모니터링</span></c:if>
                      <span class="sitemap-count">
                        <c:choose>
                          <c:when test="${node.totalCount gt node.ownCount}"><fmt:formatNumber value="${node.totalCount}"/>건</c:when>
                          <c:otherwise><fmt:formatNumber value="${node.ownCount}"/>건</c:otherwise>
                        </c:choose>
                      </span>
                    </span>
                  </a>
                </li>
              </c:forEach>
            </ul>
          </c:otherwise>
        </c:choose>

        <%-- ===== 최근 콘텐츠 ===== --%>
        <c:if test="${not empty latest.items}">
          <div class="section-head" style="margin-top:34px">
            <h2>최근 콘텐츠</h2>
            <a class="more" href="<c:out value='${ctx}'/>/news">전체 소식 &rsaquo;</a>
          </div>
          <ul class="sitemap-latest" aria-label="최근 콘텐츠 목록">
            <c:forEach var="it" items="${latest.items}">
              <li>
                <a href="<c:out value='${ctx}'/>/content/${it.contentId}">
                  <span class="tag-type t-${fn:toLowerCase(it.contentType)}"><c:out value="${it.typeLabel}"/></span>
                  <span class="t"><c:out value="${it.title}"/></span>
                </a>
                <span class="d"><c:out value="${it.publishedText}"/></span>
              </li>
            </c:forEach>
          </ul>
          <p class="sitemap-more">
            <a class="chip" href="<c:out value='${ctx}'/>/news">전체 소식 더 보기 &rsaquo;</a>
          </p>
        </c:if>

      </div>

      <aside class="sidebar">
        <section class="side-panel">
          <h2>바로가기</h2>
          <ul>
            <li><a href="<c:out value='${ctx}'/>/"><span>홈</span><span class="n">&rsaquo;</span></a></li>
            <li><a href="<c:out value='${ctx}'/>/news"><span>전체 소식</span><span class="n">&rsaquo;</span></a></li>
            <li><a href="<c:out value='${ctx}'/>/apt"><span>시세</span><span class="n">&rsaquo;</span></a></li>
            <li><a href="<c:out value='${ctx}'/>/network"><span>전철노선보기</span><span class="n">&rsaquo;</span></a></li>
            <li><a href="<c:out value='${ctx}'/>/road"><span>도로보기</span><span class="n">&rsaquo;</span></a></li>
            <li><a href="<c:out value='${ctx}'/>/search"><span>통합검색</span><span class="n">&rsaquo;</span></a></li>
          </ul>
        </section>

        <section class="side-panel">
          <h2>검색엔진용 사이트맵</h2>
          <p style="font-size:13px;color:var(--muted);margin:0 0 10px">
            검색 로봇이 읽는 XML 형식의 사이트맵도 함께 제공합니다.
          </p>
          <a class="chip" href="<c:out value='${ctx}'/>/sitemap.xml" target="_blank" rel="noopener">/sitemap.xml <span class="n">&#8599;</span></a>
        </section>
      </aside>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
