<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a><span class="sep">/</span>
    <span class="current">시세</span>
  </nav>

  <div class="page-head">
    <h1>아파트 시세</h1>
    <p class="desc">
      인천광역시 <c:out value="${data.sigungu}"/> 아파트의 실거래 시세를 <strong>최신 거래순</strong>으로 모았습니다.
      단지를 선택하면 매매·전세 동향 차트와 분석을 볼 수 있습니다.
    </p>
  </div>

  <div class="page-body">
    <div class="layout-main">
      <div>

        <%-- 상단 요약 --%>
        <div class="apt-summary">
          <div class="stat-card is-accent">
            <div class="label">등록 단지</div>
            <div class="value"><c:out value="${data.countText}"/><span class="unit">곳</span></div>
          </div>
          <div class="stat-card">
            <div class="label">최근 매매 평균</div>
            <div class="value"><c:out value="${data.avgPriceText}"/></div>
          </div>
          <div class="stat-card">
            <div class="label">최근 매매 최고</div>
            <div class="value"><c:out value="${data.maxPriceText}"/></div>
          </div>
        </div>

        <%-- 지역 필터 --%>
        <div class="filter-bar" role="group" aria-label="지역 선택">
          <span class="label">지역</span>
          <c:forEach var="r" items="${data.regions}">
            <c:url var="regionUrl" value="/apt">
              <c:param name="sigungu" value="${r.sigungu}"/>
            </c:url>
            <a class="chip ${not data.isAllRegion and data.sigungu eq r.sigungu ? 'is-on' : ''}"
               href="<c:out value='${regionUrl}'/>"><c:out value="${r.sigungu}"/>
              <span class="n"><fmt:formatNumber value="${r.count}"/></span>
            </a>
          </c:forEach>
          <c:url var="allUrl" value="/apt">
            <c:param name="sigungu" value="ALL"/>
          </c:url>
          <a class="chip ${data.isAllRegion ? 'is-on' : ''}" href="<c:out value='${allUrl}'/>">전체</a>
        </div>

        <c:choose>
          <c:when test="${empty data.complexes}">
            <div class="empty-state">
              <strong>등록된 단지가 없습니다</strong>
              <p>다른 지역을 선택해 보세요.</p>
            </div>
          </c:when>
          <c:otherwise>
            <section class="panel">
              <div class="panel-head">
                <h2><c:out value="${data.sigungu}"/> 아파트 <span class="apt-sort">최신 거래순</span></h2>
              </div>
              <div class="panel-body is-flush">
                <table class="data-table apt-table">
                  <caption class="skip-link">아파트 시세 목록</caption>
                  <thead>
                    <tr>
                      <th scope="col">아파트명</th>
                      <th scope="col">최근 매매값</th>
                      <th scope="col">타입(평형)</th>
                      <th scope="col">거래일자</th>
                    </tr>
                  </thead>
                  <tbody>
                    <c:forEach var="apt" items="${data.complexes}">
                      <tr>
                        <td class="apt-name" data-label="아파트명">
                          <a href="<c:out value='${ctx}'/>/apt/${apt.complexId}">
                            <strong><c:out value="${apt.complexName}"/></strong>
                            <span class="apt-sub">
                              <c:out value="${apt.regionText}"/> · <c:out value="${apt.specText}"/>
                            </span>
                          </a>
                        </td>
                        <td data-label="최근 매매값">
                          <c:choose>
                            <c:when test="${apt.hasLatest}">
                              <span class="apt-price"><c:out value="${apt.latestPriceText}"/></span>
                            </c:when>
                            <c:otherwise><span class="apt-no-trade">거래 없음</span></c:otherwise>
                          </c:choose>
                        </td>
                        <td data-label="타입(평형)">
                          <span class="apt-area"><c:out value="${apt.latestAreaText}"/></span>
                        </td>
                        <td data-label="거래일자" class="num">
                          <c:out value="${apt.latestDealText}"/>
                        </td>
                      </tr>
                    </c:forEach>
                  </tbody>
                </table>
              </div>
            </section>
            <p class="apt-caption">
              기준: <c:out value="${data.sigungu}"/> · 단지별 최근 1건 매매 실거래 · 금액 만원 단위 · 평형은 전용면적 3.3058㎡ 기준
            </p>
          </c:otherwise>
        </c:choose>
      </div>

      <aside class="sidebar">
        <section class="side-panel">
          <h2>지역별 시세</h2>
          <ul>
            <c:forEach var="r" items="${data.regions}">
              <c:url var="sideUrl" value="/apt">
                <c:param name="sigungu" value="${r.sigungu}"/>
              </c:url>
              <li>
                <a href="<c:out value='${sideUrl}'/>">
                  <span><c:out value="${r.sigungu}"/></span>
                  <span class="n"><fmt:formatNumber value="${r.count}"/>곳</span>
                </a>
              </li>
            </c:forEach>
          </ul>
        </section>
        <section class="side-panel">
          <h2>분야별 바로가기</h2>
          <ul>
            <c:forEach var="root" items="${navRoots}">
              <li>
                <a href="<c:out value='${ctx}'/>/category/<c:out value='${root.categorySlug}'/>">
                  <span><c:out value="${root.categoryName}"/></span><span class="n">&rsaquo;</span>
                </a>
              </li>
            </c:forEach>
          </ul>
        </section>
      </aside>
    </div>
  </div>
</div>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
