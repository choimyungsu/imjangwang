<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div class="btn-row" style="margin-bottom:18px">
  <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/metro/new">+ 전철노선 추가</a>
  <a class="btn" href="<c:out value='${ctx}'/>/network" target="_blank" rel="noopener">전철노선보기 화면 &#8599;</a>
  <span style="font-size:12.5px;color:var(--muted)">
    총 <strong>${lineCount}</strong>개 노선. 공개 노선만 사용자 화면에 표시됩니다.
  </span>
</div>

<section class="panel">
  <div class="panel-head">
    <h2>전철노선 목록</h2>
    <span style="font-size:12px;color:var(--muted)">정렬 순서가 작을수록 먼저 표시됩니다.</span>
  </div>
  <div class="panel-body">

    <c:choose>
      <c:when test="${empty lines}">
        <div class="empty-state">
          <strong>등록된 전철노선이 없습니다</strong>
          <p>노선을 추가하면 사용자 화면(전철노선보기)에 바로 나타납니다.</p>
          <div class="btn-row" style="justify-content:center;margin-top:14px">
            <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/metro/new">+ 첫 노선 등록하기</a>
          </div>
        </div>
      </c:when>
      <c:otherwise>
        <form method="post" action="<c:out value='${ctx}'/>/admin/metro/sort" id="sort-form">
          <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
          <table class="data-table metro-table">
            <thead>
              <tr>
                <th style="width:56px">순서</th>
                <th>노선</th>
                <th style="width:80px">코드</th>
                <th style="width:70px">역 수</th>
                <th>구간</th>
                <th style="width:80px">상태</th>
                <th style="width:210px">관리</th>
              </tr>
            </thead>
            <tbody>
              <c:forEach var="line" items="${lines}" varStatus="st">
                <tr>
                  <td class="num">
                    <input type="hidden" name="sortIds" value="${line.lineId}">
                    <input class="input sort-input" type="number" name="sortOrder_${line.lineId}"
                           value="${line.sortOrder}" min="0" max="99999" title="정렬 순서">
                  </td>
                  <td>
                    <div class="metro-name-cell">
                      <span class="metro-badge" style="background:${line.color};"><c:out value="${line.badgeOrFirst}"/></span>
                      <div>
                        <strong><c:out value="${line.lineName}"/></strong>
                        <span class="metro-sub"><c:out value="${line.shortNameOrName}"/></span>
                      </div>
                    </div>
                  </td>
                  <td><code class="metro-code"><c:out value="${line.lineCode}"/></code></td>
                  <td class="num">${line.stationCount}</td>
                  <td class="metro-span">
                    <c:choose>
                      <c:when test="${line.stationCount >= 2}">
                        <c:out value="${line.firstStationName}"/> &#8594; <c:out value="${line.lastStationName}"/>
                        <c:if test="${line.branched}">
                          <br>
                          <span class="metro-branch-tag">분기 ${line.routeCount}개</span>
                          <span class="metro-branch-sub"><c:out value="${line.routeSummary}"/></span>
                        </c:if>
                      </c:when>
                      <c:otherwise><span style="color:#b91c1c">역 부족</span></c:otherwise>
                    </c:choose>
                  </td>
                  <td>
                    <c:choose>
                      <c:when test="${line.active}"><span class="flag on">공개</span></c:when>
                      <c:otherwise><span class="flag">비공개</span></c:otherwise>
                    </c:choose>
                  </td>
                  <td>
                    <div class="btn-row">
                      <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/metro/edit?id=${line.lineId}">수정</a>
                      <button class="btn btn-sm" type="submit" form="toggle-${line.lineId}">
                        <c:out value="${line.active ? '비공개' : '공개'}"/>
                      </button>
                      <button class="btn btn-sm btn-danger" type="submit" form="del-${line.lineId}"
                              onclick="return confirm('<c:out value="${line.lineName}"/> 노선을 삭제할까요?\n역·환승·구간 정보도 함께 삭제됩니다.');">삭제</button>
                    </div>
                  </td>
                </tr>
              </c:forEach>
            </tbody>
          </table>

          <div class="btn-row" style="margin-top:16px">
            <button class="btn btn-primary" type="submit">순서 저장</button>
            <span class="form-row help" style="margin:0">아래 「순서 저장」을 눌러야 정렬이 반영됩니다.</span>
          </div>
        </form>

        <%-- 행별 개별 폼 (중첩 form 을 피하려고 밖에 둡니다) --%>
        <c:forEach var="line" items="${lines}">
          <form id="toggle-${line.lineId}" method="post" action="<c:out value='${ctx}'/>/admin/metro/toggle" style="display:none">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="lineId" value="${line.lineId}">
          </form>
          <form id="del-${line.lineId}" method="post" action="<c:out value='${ctx}'/>/admin/metro/delete" style="display:none">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="lineId" value="${line.lineId}">
          </form>
        </c:forEach>
      </c:otherwise>
    </c:choose>

  </div>
</section>

<section class="panel" style="margin-top:22px">
  <div class="panel-head"><h2>안내</h2></div>
  <div class="panel-body metro-guide">
    <ul>
      <li><strong>공개</strong> 상태인 노선만 사용자 화면(<code>/network</code>)에 표시됩니다.</li>
      <li>사용자는 화면에서 <strong>전체 노선을 한 번에</strong> 보거나 <strong>원하는 노선만 선택</strong>해서 볼 수 있습니다.</li>
      <li>역이 <strong>2개 미만</strong>이면 노선이 그려지지 않으므로 저장이 차단됩니다.</li>
      <li>노선 코드는 URL·저장 키로 쓰이므로 <strong>영문 소문자·숫자·하이픈</strong>만 사용합니다. (예: <code>daegang-hongdae</code>)</li>
      <li>삭제는 <strong>소프트 삭제</strong>이며, 같은 코드로 다시 등록할 수 있습니다.</li>
    </ul>
  </div>
</section>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
