<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap wrap-narrow">
  <div class="page-body" style="text-align:center;padding:70px 0 90px">
    <p style="font-family:var(--serif);font-size:56px;font-weight:800;color:var(--accent);margin:0 0 10px;letter-spacing:-0.04em">404</p>
    <h1 style="font-size:22px">페이지를 찾을 수 없습니다</h1>
    <p style="color:var(--muted);font-size:14px;margin:12px 0 26px">
      <c:out value="${empty errorMessage ? '주소가 변경되었거나 삭제된 콘텐츠입니다.' : errorMessage}"/>
    </p>
    <div class="btn-row" style="justify-content:center">
      <a class="btn btn-primary" href="<c:out value='${ctx}'/>/">메인으로</a>
      <a class="btn" href="<c:out value='${ctx}'/>/search">통합검색</a>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
