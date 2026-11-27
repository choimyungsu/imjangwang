<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div class="btn-row" style="margin-bottom:18px">
  <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/categories/new">+ 카테고리 추가</a>
  <span style="font-size:12.5px;color:var(--muted)">최대 3단계 운용(DB는 N단계 수용). 순서는 숫자가 작을수록 먼저 노출됩니다.</span>
</div>

<section class="panel">
  <div class="panel-head">
    <h2>카테고리 구조</h2>
    <span style="font-size:12px;color:var(--muted)">총 ${fn:length(flat)}개</span>
  </div>
  <div class="panel-body">
    <c:choose>
      <c:when test="${empty tree}">
        <div class="empty-state">
          <strong>카테고리가 없습니다</strong>
          <p>먼저 분야 카테고리를 만들어 주세요.</p>
        </div>
      </c:when>
      <c:otherwise>
        <ul class="tree-list">
          <c:forEach var="root" items="${tree}">
            <li>
              <div class="tree-row">
                <span class="name"><c:out value="${root.categoryName}"/></span>
                <span class="slug"><c:out value="${root.categorySlug}"/></span>
                <span class="flags">
                  <c:if test="${root.monitoring}"><span class="flag on">모니터링</span></c:if>
                  <c:if test="${root.main}"><span class="flag on">메인</span></c:if>
                  <c:if test="${not root.active}"><span class="flag">숨김</span></c:if>
                </span>
                <span class="btn-row" style="margin-left:12px">
                  <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/categories/edit?id=${root.categoryId}">수정</a>
                  <form method="post" action="<c:out value='${ctx}'/>/admin/categories/delete" style="display:inline"
                        onsubmit="return confirm('이 카테고리를 삭제할까요? 하위 카테고리나 연결 콘텐츠가 있으면 삭제되지 않습니다.');">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="categoryId" value="${root.categoryId}">
                    <button class="btn btn-sm btn-danger" type="submit">삭제</button>
                  </form>
                </span>
              </div>
              <c:if test="${not empty root.children}">
                <ul>
                  <c:forEach var="lv2" items="${root.children}">
                    <li>
                      <div class="tree-row">
                        <span class="name"><c:out value="${lv2.categoryName}"/></span>
                        <span class="slug"><c:out value="${lv2.categorySlug}"/></span>
                        <span class="flags">
                          <c:if test="${lv2.monitoring}"><span class="flag on">모니터링</span></c:if>
                          <c:if test="${not lv2.active}"><span class="flag">숨김</span></c:if>
                        </span>
                        <span class="btn-row" style="margin-left:12px">
                          <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/categories/edit?id=${lv2.categoryId}">수정</a>
                          <form method="post" action="<c:out value='${ctx}'/>/admin/categories/delete" style="display:inline"
                                onsubmit="return confirm('이 카테고리를 삭제할까요?');">
                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                            <input type="hidden" name="categoryId" value="${lv2.categoryId}">
                            <button class="btn btn-sm btn-danger" type="submit">삭제</button>
                          </form>
                        </span>
                      </div>
                      <c:if test="${not empty lv2.children}">
                        <ul>
                          <c:forEach var="lv3" items="${lv2.children}">
                            <li>
                              <div class="tree-row">
                                <span class="name"><c:out value="${lv3.categoryName}"/></span>
                                <span class="slug"><c:out value="${lv3.categorySlug}"/></span>
                                <span class="flags">
                                  <c:if test="${lv3.monitoring}"><span class="flag on">모니터링</span></c:if>
                                  <c:if test="${not lv3.active}"><span class="flag">숨김</span></c:if>
                                </span>
                                <span class="btn-row" style="margin-left:12px">
                                  <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/categories/edit?id=${lv3.categoryId}">수정</a>
                                  <form method="post" action="<c:out value='${ctx}'/>/admin/categories/delete" style="display:inline"
                                        onsubmit="return confirm('이 카테고리를 삭제할까요?');">
                                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="categoryId" value="${lv3.categoryId}">
                                    <button class="btn btn-sm btn-danger" type="submit">삭제</button>
                                  </form>
                                </span>
                              </div>
                            </li>
                          </c:forEach>
                        </ul>
                      </c:if>
                    </li>
                  </c:forEach>
                </ul>
              </c:if>
            </li>
          </c:forEach>
        </ul>
      </c:otherwise>
    </c:choose>
  </div>
</section>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
