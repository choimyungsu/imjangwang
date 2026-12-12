<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div class="btn-row" style="margin-bottom:18px">
  <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/road/new">+ 도로 등록</a>
  <a class="btn" href="<c:out value='${ctx}'/>/road" target="_blank" rel="noopener">도로보기 화면 &#8599;</a>
  <span style="font-size:12.5px;color:var(--muted)">
    총 <strong>${roadCount}</strong>개 도로. 공개 도로만 사용자 화면에 표시됩니다.
  </span>
</div>

<section class="panel">
  <div class="panel-head">
    <h2>도로 목록</h2>
    <span style="font-size:12px;color:var(--muted)">정렬 순서가 작을수록 먼저 표시됩니다.</span>
  </div>
  <div class="panel-body">

    <c:choose>
      <c:when test="${empty roads}">
        <div class="empty-state">
          <strong>등록된 도로가 없습니다</strong>
          <p>도로를 등록한 뒤 <b>도로보기</b> 화면에서 지도에 노선을 그리면 사용자에게 바로 공개됩니다.</p>
          <div class="btn-row" style="justify-content:center;margin-top:14px">
            <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/road/new">+ 첫 도로 등록하기</a>
          </div>
        </div>
      </c:when>
      <c:otherwise>
        <table class="data-table">
          <thead>
            <tr>
              <th style="width:64px">순서</th>
              <th>도로</th>
              <th style="width:130px">도로 코드</th>
              <th style="width:170px">공사기간</th>
              <th style="width:150px">접속도로</th>
              <th style="width:96px">지점 / 사진</th>
              <th style="width:88px">선형</th>
              <th style="width:76px">상태</th>
              <th style="width:240px">관리</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="road" items="${roads}" varStatus="st">
              <tr>
                <td class="num">${road.sortOrder}</td>
                <td>
                  <div style="display:flex;align-items:center;gap:9px;min-width:0">
                    <span style="flex:0 0 auto;width:12px;height:12px;border-radius:4px;background:${road.color};border:1px solid ${road.colorDark}"></span>
                    <div style="min-width:0">
                      <strong><c:out value="${road.roadName}"/></strong>
                      <c:if test="${not empty road.shortName and road.shortName ne road.roadName}">
                        <span style="display:block;font-size:11.5px;color:var(--muted);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">
                          <c:out value="${road.shortName}"/>
                        </span>
                      </c:if>
                    </div>
                  </div>
                </td>
                <td><code style="font-size:11.5px;color:#475569"><c:out value="${road.roadCode}"/></code></td>
                <td style="font-size:12.5px">
                  <c:choose>
                    <c:when test="${empty road.workPeriodText or road.workPeriodText eq '미정'}">
                      <span style="color:#9aa3af">미정</span>
                    </c:when>
                    <c:otherwise><c:out value="${road.workPeriodText}"/></c:otherwise>
                  </c:choose>
                </td>
                <td style="font-size:12.5px"><c:out value="${road.connectRoad}"/></td>
                <td class="num" style="font-size:12.5px">
                  ${road.siteCount}지점 / <strong>${road.photoCount}</strong>장
                </td>
                <td style="font-size:12px">
                  <c:choose>
                    <c:when test="${road.drawable}">
                      <span style="color:#1f7a44;font-weight:700">${road.pointCount}점</span>
                    </c:when>
                    <c:otherwise>
                      <span style="color:#b91c1c;font-weight:700">미작성</span>
                    </c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <c:choose>
                    <c:when test="${road.active}"><span class="flag on">공개</span></c:when>
                    <c:otherwise><span class="flag">비공개</span></c:otherwise>
                  </c:choose>
                </td>
                <td>
                  <div class="btn-row">
                    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/road/edit?id=${road.roadId}">수정</a>
                    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/road/${road.roadId}" target="_blank" rel="noopener">지도</a>
                    <button class="btn btn-sm" type="submit" form="road-toggle-${road.roadId}">
                      <c:out value="${road.active ? '비공개' : '공개'}"/>
                    </button>
                    <button class="btn btn-sm btn-danger" type="submit" form="road-del-${road.roadId}"
                            onclick="return confirm('<c:out value="${road.roadName}"/> 도로를 삭제할까요?\n지점·사진도 함께 삭제됩니다.');">삭제</button>
                  </div>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>

        <%-- 행별 개별 폼 (중첩 form 을 피하려고 밖에 둡니다) --%>
        <c:forEach var="road" items="${roads}">
          <form id="road-toggle-${road.roadId}" method="post" action="<c:out value='${ctx}'/>/admin/road/toggle" style="display:none">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="roadId" value="${road.roadId}">
          </form>
          <form id="road-del-${road.roadId}" method="post" action="<c:out value='${ctx}'/>/admin/road/delete" style="display:none">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <input type="hidden" name="roadId" value="${road.roadId}">
          </form>
        </c:forEach>
      </c:otherwise>
    </c:choose>

  </div>
</section>

<section class="panel" style="margin-top:22px">
  <div class="panel-head">
    <h2>사용 방법</h2>
    <span style="font-size:12px;color:var(--muted)">도로는 <b>지도 화면</b>에서 직접 그립니다.</span>
  </div>
  <div class="panel-body">
    <ol style="margin:0;padding-left:20px;font-size:13px;line-height:1.95;color:var(--muted)">
      <li><b>도로 등록</b>에서 도로명·공사기간·접속도로 같은 기본 정보를 먼저 입력합니다.</li>
      <li>목록의 <b>지도</b> 버튼(또는 <a href="<c:out value='${ctx}'/>/road" target="_blank" rel="noopener">도로보기 화면</a>)을 엽니다. 관리자로 로그인되어 있으면 편집 도구가 나타납니다.</li>
      <li>지도에서 <b>[도로 그리기]</b>를 누르고 도로를 따라 클릭 → <b>저장</b>. (기존 도로는 정보 패널의 「선형 다시 그리기」로 교체)</li>
      <li>도로를 선택한 뒤 <b>[사진 지점]</b>을 눌러 지도에 지점을 찍습니다.</li>
      <li>지점 마커를 클릭 → <b>[+ 사진 올리기]</b>. <b>기간대</b>를 적고 사진을 <b>여러 장 한 번에</b> 선택하면 같은 기간대로 묶입니다.</li>
      <li>사용자는 기간대별로 사진을 넘겨 보며, 사진을 누르면 전체 화면으로 크게 볼 수 있습니다(모바일 지원).</li>
    </ol>
  </div>
</section>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
