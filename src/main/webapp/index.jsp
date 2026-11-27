<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%--
    웰컴 파일. 루트(/) 요청은 HomeServlet 매핑이 없으므로 이 JSP 가 진입점이 되어
    HomeServlet(/home) 으로 포워딩합니다.
--%>
<jsp:forward page="/home" />
