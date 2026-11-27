<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap wrap-narrow">
  <div class="page-body" style="text-align:center;padding:70px 0 90px">
    <p style="font-family:var(--serif);font-size:56px;font-weight:800;color:var(--accent);margin:0 0 10px;letter-spacing:-0.04em">403</p>
    <h1 style="font-size:22px">접근이 제한되었습니다</h1>
    <p style="color:var(--muted);font-size:14px;margin:12px 0 26px">
      이 페이지를 볼 수 있는 권한이 없습니다. 관리자 로그인이 필요할 수 있습니다.
    </p>
    <div class="btn-row" style="justify-content:center">
      <a class="btn btn-primary" href="<c:out value='${ctx}'/>/">메인으로</a>
      <a class="btn" href="<c:out value='${ctx}'/>/admin/login" rel="nofollow">관리자 로그인</a>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
