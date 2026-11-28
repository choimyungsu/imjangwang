<%-- media.tag: 저장된 경로(/assets/..., /media/...)를 현재 컨텍스트에 맞는 URL로 변환. 출력에 공백이 섞이지 않도록 전체를 한 줄로 유지합니다. --%>
<%@ tag body-content="empty" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="value" required="false" type="java.lang.String" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:choose><c:when test="${empty value}"></c:when><c:when test="${fn:startsWith(value, 'http://') || fn:startsWith(value, 'https://')}"><c:out value="${value}"/></c:when><c:when test="${fn:startsWith(value, '/')}"><c:out value="${pageContext.request.contextPath}"/><c:out value="${value}"/></c:when><c:otherwise><c:out value="${pageContext.request.contextPath}"/>/<c:out value="${value}"/></c:otherwise></c:choose>