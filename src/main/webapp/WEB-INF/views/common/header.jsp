<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="isAdmin" value="${not empty loginAdmin}" />
<%--
  canonical / og:url 용 경로.
  JSP 로 forward 된 뒤에는 requestURI 가 "/WEB-INF/views/..." 를 가리키므로
  컨테이너가 forward 시점에 심어 둔 원래 요청 URI 를 우선 사용합니다.
--%>
<c:set var="canonicalPath" value="${requestScope['javax.servlet.forward.request_uri']}" />
<c:if test="${empty canonicalPath}"><c:set var="canonicalPath" value="${pageContext.request.requestURI}" /></c:if>
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title><c:choose><c:when test="${not empty pageTitle}"><c:out value="${pageTitle}"/> : <c:out value="${siteName}"/></c:when><c:otherwise><c:out value="${siteName}"/> : <c:out value="${siteTagline}"/></c:otherwise></c:choose></title>
<meta name="description" content="<c:out value="${empty pageDescription ? siteDescription : pageDescription}"/>">
<meta property="og:type" content="website">
<meta property="og:site_name" content="<c:out value='${siteName}'/>">
<meta property="og:title" content="<c:out value='${empty pageTitle ? siteName : pageTitle}'/>">
<meta property="og:description" content="<c:out value='${empty pageDescription ? siteDescription : pageDescription}'/>">
<meta property="og:url" content="<c:out value='${siteBaseUrl}'/>${canonicalPath}">
<c:if test="${not empty ogImage}">
<%-- og:image 는 절대 URL 이어야 하므로 siteBaseUrl + 컨텍스트 + 경로로 조립 --%>
<meta property="og:image" content="<c:choose><c:when test="${fn:startsWith(ogImage, 'http')}"><c:out value="${ogImage}"/></c:when><c:otherwise><c:out value="${siteBaseUrl}"/><c:out value="${ctx}"/><c:out value="${ogImage}"/></c:otherwise></c:choose>">
</c:if>
<c:if test="${noindex}"><meta name="robots" content="noindex, nofollow"></c:if>
<link rel="canonical" href="<c:out value='${siteBaseUrl}'/>${canonicalPath}">
<%-- 파비콘: 임장왕 왕관 아이콘 (현장 답사의 왕) --%>
<link rel="icon" href="<c:out value='${ctx}'/>/assets/icons/favicon.ico" sizes="any">
<link rel="icon" type="image/svg+xml" href="<c:out value='${ctx}'/>/assets/icons/favicon.svg">
<link rel="icon" type="image/png" sizes="32x32" href="<c:out value='${ctx}'/>/assets/icons/favicon-32.png">
<link rel="icon" type="image/png" sizes="16x16" href="<c:out value='${ctx}'/>/assets/icons/favicon-16.png">
<link rel="apple-touch-icon" sizes="180x180" href="<c:out value='${ctx}'/>/assets/icons/favicon-180.png">
<link rel="manifest" href="<c:out value='${ctx}'/>/assets/icons/site.webmanifest">
<meta name="theme-color" content="#b3121b">
<meta name="msapplication-TileColor" content="#b3121b">
<meta name="apple-mobile-web-app-title" content="<c:out value='${siteName}'/>">
<link rel="stylesheet" href="<c:out value='${ctx}'/>/assets/css/style.css?v=${assetVer}">
<link rel="alternate" type="application/xml" title="사이트맵" href="<c:out value='${ctx}'/>/sitemap.xml">
<%-- 자료 폴더 트리(jsTree) — 이 화면에서만 로드 --%>
<c:if test="${not empty docsTreeJson}">
<link rel="stylesheet" href="<c:out value='${ctx}'/>/assets/vendor/jstree/themes/default/style.min.css?v=${assetVer}">
<script src="<c:out value='${ctx}'/>/assets/vendor/jquery-3.7.1.min.js?v=${assetVer}"></script>
<script src="<c:out value='${ctx}'/>/assets/vendor/jstree/jstree.min.js?v=${assetVer}"></script>
<script src="<c:out value='${ctx}'/>/assets/js/docs-jstree.js?v=${assetVer}"></script>
</c:if>
<c:if test="${not empty siteConfig['site.analytics.id']}">
<script async src="https://www.googletagmanager.com/gtag/js?id=<c:out value='${siteConfig["site.analytics.id"]}'/>"></script>
</c:if>
</head>
<body>
<a class="skip-link" href="#main-content">본문 바로가기</a>

<header class="site-header" id="site-header">
  <div class="wrap header-top">
    <div class="brand">
      <%--
        사이트 로고.
        iw_site_config 의 site.logo 값이 있으면 이미지로, 없으면 사이트명 텍스트로 출력합니다.
        header.jsp 는 error/404·403·500.jsp 에서도 include 되므로 iw 태그 사용 없이
        경로를 직접 조립합니다(외부 URL / 컨텍스트 상대경로 모두 지원).
      --%>
      <a class="brand-logo${not empty logoPath ? ' has-img' : ''}" href="<c:out value='${ctx}'/>/">
        <c:choose>
          <c:when test="${not empty logoPath}">
            <img src="<c:choose><c:when test="${fn:startsWith(logoPath, 'http://') or fn:startsWith(logoPath, 'https://')}"><c:out value='${logoPath}'/></c:when><c:otherwise><c:out value='${ctx}'/><c:out value='${logoPath}'/></c:otherwise></c:choose>"
                 alt="<c:out value='${siteName}'/> — 지역 개발 정보 아카이브" width="480" height="223" decoding="async">
          </c:when>
          <c:otherwise><c:out value="${siteName}"/></c:otherwise>
        </c:choose>
      </a>
      <span class="brand-tagline"><c:out value="${siteTagline}"/></span>
    </div>
    <div class="header-tools">
      <form class="search-form" action="<c:out value='${ctx}'/>/search" method="get" role="search">
        <label for="top-search" class="skip-link">검색어</label>
        <input type="search" id="top-search" name="q" value="<c:out value='${currentQuery}'/>" placeholder="지역·주제 검색" maxlength="100">
        <button type="submit">검색</button>
      </form>
      <button type="button" class="menu-toggle" id="menu-toggle" aria-expanded="false" aria-controls="main-nav">메뉴</button>
    </div>
  </div>

  <nav class="main-nav" id="main-nav" aria-label="주요 메뉴">
    <div class="wrap">
      <ul>
        <li class="${fn:endsWith(currentPath, '/') or fn:endsWith(currentPath, '/home') ? 'is-active' : ''}">
          <a href="<c:out value='${ctx}'/>/">홈</a>
        </li>
        <c:forEach var="root" items="${navRoots}">
          <li class="${fn:contains(currentPath, '/category/') and fn:contains(currentPath, root.categorySlug) ? 'is-active' : ''}">
            <a href="<c:out value='${ctx}'/>/category/<c:out value='${root.categorySlug}'/>"><c:out value="${root.categoryName}"/></a>
            <c:if test="${not empty root.children}">
              <div class="nav-sub">
                <c:forEach var="child" items="${root.children}">
                  <a href="<c:out value='${ctx}'/>/category/<c:out value='${child.categorySlug}'/>"><c:out value="${child.categoryName}"/></a>
                </c:forEach>
              </div>
            </c:if>
          </li>
        </c:forEach>
        <li class="${fn:contains(currentPath, '/news') ? 'is-active' : ''}">
          <a href="<c:out value='${ctx}'/>/news">전체 소식</a>
        </li>
        <li class="${fn:startsWith(currentPath, '/apt') ? 'is-active' : ''}">
          <a href="<c:out value='${ctx}'/>/apt">시세</a>
        </li>
        <li class="${fn:startsWith(currentPath, '/network') ? 'is-active' : ''}">
          <a href="<c:out value='${ctx}'/>/network">전철노선보기</a>
        </li>
        <li class="${fn:startsWith(currentPath, '/road') ? 'is-active' : ''}">
          <a href="<c:out value='${ctx}'/>/road">도로보기</a>
        </li>
        <li class="${fn:startsWith(currentPath, '/archive') ? 'is-active' : ''}">
          <a href="<c:out value='${ctx}'/>/archive">자료</a>
        </li>
      </ul>
    </div>
  </nav>
</header>

<main id="main-content">
