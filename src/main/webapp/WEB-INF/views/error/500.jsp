<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" %>
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap wrap-narrow">
  <div class="page-body" style="text-align:center;padding:70px 0 90px">
    <p style="font-family:var(--serif);font-size:56px;font-weight:800;color:var(--accent);margin:0 0 10px;letter-spacing:-0.04em">500</p>
    <h1 style="font-size:22px">일시적인 오류가 발생했습니다</h1>
    <p style="color:var(--muted);font-size:14px;margin:12px 0 26px">
      잠시 후 다시 시도해 주세요. 문제가 계속되면 운영자에게 알려 주세요.
    </p>
    <c:if test="${not empty pageContext.exception}">
      <p style="font-size:12px;color:var(--muted-light);word-break:break-all">
        <c:out value="${pageContext.exception.message}"/>
      </p>
    </c:if>
    <div class="btn-row" style="justify-content:center;margin-top:20px">
      <a class="btn btn-primary" href="<c:out value='${ctx}'/>/">메인으로</a>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
