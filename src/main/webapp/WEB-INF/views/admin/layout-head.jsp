<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex, nofollow, noarchive">
<title><c:out value="${pageTitle}"/> : 관리자 : <c:out value="${siteName}"/></title>
<link rel="icon" href="<c:out value='${ctx}'/>/assets/icons/favicon.ico" sizes="any">
<link rel="icon" type="image/svg+xml" href="<c:out value='${ctx}'/>/assets/icons/favicon.svg">
<link rel="icon" type="image/png" sizes="32x32" href="<c:out value='${ctx}'/>/assets/icons/favicon-32.png">
<link rel="apple-touch-icon" sizes="180x180" href="<c:out value='${ctx}'/>/assets/icons/favicon-180.png">
<meta name="theme-color" content="#b3121b">
<link rel="stylesheet" href="<c:out value='${ctx}'/>/assets/css/style.css?v=${assetVer}">
<%-- 자료 폴더 트리(jsTree) — 이 화면에서만 로드 --%>
<c:if test="${not empty docsTreeJson}">
<link rel="stylesheet" href="<c:out value='${ctx}'/>/assets/vendor/jstree/themes/default/style.min.css?v=${assetVer}">
<script src="<c:out value='${ctx}'/>/assets/vendor/jquery-3.7.1.min.js?v=${assetVer}"></script>
<script src="<c:out value='${ctx}'/>/assets/vendor/jstree/jstree.min.js?v=${assetVer}"></script>
<script src="<c:out value='${ctx}'/>/assets/js/docs-jstree.js?v=${assetVer}"></script>
</c:if>
</head>
<body class="admin-body">
<div class="admin-shell">

  <aside class="admin-side">
    <a class="brand" href="<c:out value='${ctx}'/>/admin/dashboard">
      <c:out value="${siteName}"/>
      <span>CONTENT ADMIN</span>
    </a>
    <nav aria-label="관리자 메뉴">
      <a href="<c:out value='${ctx}'/>/admin/dashboard" class="${activeMenu eq 'dashboard' ? 'is-active' : ''}">대시보드</a>
      <a href="<c:out value='${ctx}'/>/admin/contents" class="${activeMenu eq 'contents' ? 'is-active' : ''}">콘텐츠 관리</a>
      <a href="<c:out value='${ctx}'/>/admin/categories" class="${activeMenu eq 'categories' ? 'is-active' : ''}">카테고리 관리</a>
      <a href="<c:out value='${ctx}'/>/admin/metro" class="${activeMenu eq 'metro' ? 'is-active' : ''}">전철노선 관리</a>
      <a href="<c:out value='${ctx}'/>/admin/road" class="${activeMenu eq 'road' ? 'is-active' : ''}">도로 관리</a>
      <a href="<c:out value='${ctx}'/>/admin/docs" class="${activeMenu eq 'docs' ? 'is-active' : ''}">자료 관리</a>
      <a href="<c:out value='${ctx}'/>/admin/settings" class="${activeMenu eq 'settings' ? 'is-active' : ''}">사이트 설정</a>
      <a href="<c:out value='${ctx}'/>/" target="_blank" rel="noopener">사이트 보기 &#8599;</a>
      <a href="<c:out value='${ctx}'/>/admin/logout">로그아웃</a>
    </nav>
    <div class="side-foot">
      임장왕 CMS<br>JSP / Servlet / MySQL
    </div>
  </aside>

  <div class="admin-main">
    <header class="admin-top">
      <h1><c:out value="${pageTitle}"/></h1>
      <div class="who">
        <span><c:out value="${loginAdmin.adminName}"/> (<c:out value="${loginAdmin.loginId}"/>)</span>
        <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/logout">로그아웃</a>
      </div>
    </header>

    <div class="admin-content">
      <c:if test="${not empty flashMessage}">
        <div class="flash flash-ok" role="status"><c:out value="${flashMessage}"/></div>
      </c:if>
      <c:if test="${not empty flashError}">
        <div class="flash flash-err" role="alert"><c:out value="${flashError}"/></div>
      </c:if>
