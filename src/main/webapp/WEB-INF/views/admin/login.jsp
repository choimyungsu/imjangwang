<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex, nofollow, noarchive">
<title>관리자 로그인 : <c:out value="${siteName}"/></title>
<link rel="stylesheet" href="<c:out value='${ctx}'/>/assets/css/style.css?v=${assetVer}">
</head>
<body class="admin-body">
<div class="admin-login-wrap">
  <div class="admin-login-card">
    <a class="brand-logo" href="<c:out value='${ctx}'/>/"><c:out value="${siteName}"/></a>
    <h1>관리자 로그인</h1>
    <p class="hint">콘텐츠·카테고리 관리 화면입니다. 인가된 관리자만 접근할 수 있습니다.</p>

    <c:if test="${required}">
      <div class="flash flash-err" role="alert">로그인이 필요합니다.</div>
    </c:if>
    <c:if test="${not empty errorMessage}">
      <div class="flash flash-err" role="alert"><c:out value="${errorMessage}"/></div>
    </c:if>

    <form method="post" action="<c:out value='${ctx}'/>/admin/login" autocomplete="off">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <div class="form-row">
        <label class="lbl" for="loginId">아이디</label>
        <input class="input" type="text" id="loginId" name="loginId" value="<c:out value='${loginId}'/>"
               required maxlength="50" autocapitalize="off" spellcheck="false">
      </div>
      <div class="form-row">
        <label class="lbl" for="password">비밀번호</label>
        <input class="input" type="password" id="password" name="password" required maxlength="100">
      </div>
      <div class="btn-row" style="margin-top:20px">
        <button class="btn btn-primary" type="submit" style="width:100%">로그인</button>
      </div>
    </form>

    <p class="hint" style="margin:18px 0 0;font-size:11.5px">
      보안을 위해 5회 실패 시 10분간 잠깁니다. 세션은 30분 후 자동 종료됩니다.
    </p>
  </div>
</div>
</body>
</html>
