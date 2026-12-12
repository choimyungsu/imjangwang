<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div class="btn-row" style="margin-bottom:18px">
  <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/metro/new">+ 전철노선 추가</a>
  <a class="btn" href="<c:out value='${ctx}'/>/network" target="_blank" rel="noopener">전철노선보기 화면 &#8599;</a>
  <span style="font-size:12.5px;color:var(--muted)">지도에서 편집: 로그인 상태로 위 화면을 열면 역 편집 도구가 나타납니다.</span>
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
  <div class="panel-head">
    <h2>카카오 지도 API 키</h2>
    <span style="font-size:12px;color:var(--muted)">전철노선보기(<code>/network</code>) 화면의 지도에 사용됩니다.</span>
  </div>
  <div class="panel-body">
    <div style="margin-bottom:14px;font-size:13px;line-height:1.85;color:var(--muted)">
      <c:choose>
        <c:when test="${not empty kakaoKey}">
          <span class="key-state on">&#10003; 등록됨</span>
          <div class="key-masked" style="margin-top:6px"><c:out value="${kakaoKey}"/></div>
        </c:when>
        <c:otherwise>
          <span class="key-state off">&#10007; 미등록</span>
          <div style="margin-top:6px">키가 없으면 지도 화면에서 지도 대신 키 입력창이 뜹니다.</div>
        </c:otherwise>
      </c:choose>
      <c:if test="${not empty kakaoKeySource}">
        <div style="margin-top:6px;font-size:11.5px">
          읽은 위치: <code><c:out value="${kakaoKeySource}"/></code>
          <c:if test="${fn:startsWith(kakaoKeySource, 'db:')}">&#183; 이 화면에서 저장한 값</c:if>
        </div>
      </c:if>
    </div>

    <form method="post" action="<c:out value='${ctx}'/>/admin/metro/kakao" autocomplete="off">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <div class="form-row">
        <label class="lbl" for="kakaoKey">카카오 JavaScript 키</label>
        <input class="input" type="text" id="kakaoKey" name="kakaoKey" maxlength="80"
               placeholder="카카오 Developers &#8594; 내 애플리케이션 &#8594; 앱 키 &#8594; JavaScript 키"
               value="<c:out value='${kakaoKey}'/>">
        <div class="help">
          카카오 Developers 의 <b>JavaScript 키</b>를 붙여넣으세요. (REST API 키가 아닙니다)
          <br>
          저장하면 <b>서버 재시작 없이</b> 지도 화면에 바로 반영됩니다.
          키는 DB(<code>iw_site_config</code>)에만 저장되고 소스·WAR 파일에는 남지 않습니다.
          <br>
          카카오 콘솔 &#8594; <b>플랫폼 &#8594; Web &#8594; 사이트 도메인</b>에
          <code>https://salzip.kr</code> 이 등록되어 있어야 지도가 뜹니다.
        </div>
      </div>
      <div class="btn-row">
        <button class="btn btn-primary" type="submit">키 저장</button>
        <button class="btn btn-danger" type="submit" name="mode" value="clear"
                onclick="return confirm('저장된 카카오 키를 삭제할까요? 지도가 표시되지 않습니다.');">키 삭제</button>
      </div>
    </form>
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
      <li><strong>지도에서 직접 편집</strong>은 관리자로 로그인한 상태에서만 됩니다. 지도 화면에서 역 <strong>위치·이름 변경, 추가, 삭제, 분기(합쳐짐) 지정</strong>이 가능하며, 권한이 없으면 편집 버튼이 보이지 않습니다.</li>
    </ul>
  </div>
</section>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
