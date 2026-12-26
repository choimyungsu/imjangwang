<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="iw" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="apt" value="${data.complex}" />
<%@ include file="/WEB-INF/views/common/header.jsp" %>

<div class="wrap">
  <nav class="breadcrumb" aria-label="위치">
    <a href="<c:out value='${ctx}'/>/">홈</a><span class="sep">/</span>
    <a href="<c:out value='${ctx}'/>/apt">시세</a><span class="sep">/</span>
    <span class="current"><c:out value="${apt.complexName}"/></span>
  </nav>

  <div class="page-head">
    <h1><c:out value="${apt.complexName}"/></h1>
    <p class="desc">
      <c:out value="${apt.regionText}"/>
      <c:if test="${not empty apt.address}"> · <c:out value="${apt.address}"/></c:if>
      <c:if test="${not empty apt.builder}"> · 시공 <c:out value="${apt.builder}"/></c:if>
    </p>
  </div>

  <div class="page-body">
    <%-- ============ 요약 ============ --%>
    <section class="apt-hero" aria-label="최근 시세 요약">
      <div class="apt-hero-main">
        <span class="apt-hero-label">최근 매매 실거래</span>
        <c:choose>
          <c:when test="${data.hasLatest}">
            <strong class="apt-hero-price"><c:out value="${data.latest.priceText}"/></strong>
            <span class="apt-hero-meta">
              <c:out value="${data.latest.areaText}"/> · <c:out value="${data.latest.dealText}"/>
              <c:if test="${not empty data.latest.floor}"> · <c:out value="${data.latest.floor}"/>층</c:if>
            </span>
          </c:when>
          <c:otherwise>
            <strong class="apt-hero-price">-</strong>
            <span class="apt-hero-meta">표본 기간 내 매매 실거래가 없습니다.</span>
          </c:otherwise>
        </c:choose>
      </div>
      <div class="apt-hero-chips">
        <div class="apt-kpi">
          <span class="apt-kpi-label">직전 거래 대비</span>
          <span class="apt-kpi-value ${data.changeMonthUp ? 'is-up' : 'is-down'}">
            <c:out value="${data.changeMonthText}"/>
          </span>
        </div>
        <div class="apt-kpi">
          <span class="apt-kpi-label">1년 전 대비</span>
          <span class="apt-kpi-value ${data.changeYearUp ? 'is-up' : 'is-down'}">
            <c:out value="${data.changeYearText}"/>
          </span>
        </div>
        <div class="apt-kpi">
          <span class="apt-kpi-label">전세가율</span>
          <span class="apt-kpi-value"><c:out value="${data.jeonseRatioText}"/></span>
        </div>
      </div>
    </section>

    <%-- ============ 차트 ============ --%>
    <section class="panel apt-chart-panel">
      <div class="panel-head">
        <h2>거래 동향 <span class="apt-legend"><i class="dot dot-trade"></i>매매 <i class="dot dot-jeonse"></i>전세</span></h2>
        <span class="apt-range">최근 24개월 · 월평균가</span>
      </div>
      <div class="panel-body">
        <div class="apt-chart-wrap">
          <canvas id="chart-trend" data-h="280" role="img"
                  aria-label="최근 24개월 매매·전세 월평균가 추이 차트"></canvas>
        </div>
        <div class="apt-chart-wrap apt-chart-volume">
          <canvas id="chart-volume" data-h="110" role="img"
                  aria-label="최근 24개월 매매 거래 건수 차트"></canvas>
        </div>
      </div>
    </section>

    <%-- ============ 통계 ============ --%>
    <div class="apt-stat-grid">
      <section class="panel">
        <div class="panel-head"><h2>매매 (최근 12개월)</h2></div>
        <div class="panel-body">
          <table class="data-table apt-mini-table">
            <caption class="skip-link">최근 12개월 매매 통계</caption>
            <tbody>
              <tr><th scope="row">거래 건수</th><td><c:out value="${data.trade12CountText}"/></td></tr>
              <tr><th scope="row">평균가</th><td><strong><c:out value="${data.trade12AvgText}"/></strong></td></tr>
              <tr><th scope="row">최저가</th><td><c:out value="${data.trade12MinText}"/></td></tr>
              <tr><th scope="row">최고가</th><td><c:out value="${data.trade12MaxText}"/></td></tr>
            </tbody>
          </table>
        </div>
      </section>
      <section class="panel">
        <div class="panel-head"><h2>전세 (최근 12개월)</h2></div>
        <div class="panel-body">
          <table class="data-table apt-mini-table">
            <caption class="skip-link">최근 12개월 전세 통계</caption>
            <tbody>
              <tr><th scope="row">거래 건수</th><td><c:out value="${data.jeonse12CountText}"/></td></tr>
              <tr><th scope="row">평균가</th><td><strong><c:out value="${data.jeonse12AvgText}"/></strong></td></tr>
              <tr><th scope="row">최저가</th><td><c:out value="${data.jeonse12MinText}"/></td></tr>
              <tr><th scope="row">최고가</th><td><c:out value="${data.jeonse12MaxText}"/></td></tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <%-- ============ 분석 ============ --%>
    <section class="panel apt-insight-panel">
      <div class="panel-head"><h2>시세 분석</h2></div>
      <div class="panel-body">
        <c:choose>
          <c:when test="${empty data.insights}">
            <p class="apt-muted">분석할 거래 표본이 부족합니다.</p>
          </c:when>
          <c:otherwise>
            <ol class="apt-insights">
              <c:forEach var="line" items="${data.insights}">
                <li><c:out value="${line}"/></li>
              </c:forEach>
            </ol>
          </c:otherwise>
        </c:choose>
        <p class="apt-note">
          ※ 본 분석은 등록된 실거래 표본을 단순 집계한 참고 자료이며, 투자 권유나 감정평가가 아닙니다.
        </p>
      </div>
    </section>

    <%-- ============ 평형별 ============ --%>
    <section class="panel">
      <div class="panel-head"><h2>평형별 시세</h2></div>
      <div class="panel-body is-flush">
        <c:choose>
          <c:when test="${empty data.areaRows}">
            <p class="apt-muted apt-pad">평형별 표본이 없습니다.</p>
          </c:when>
          <c:otherwise>
            <table class="data-table apt-table">
              <caption class="skip-link">평형별 매매 시세</caption>
              <thead>
                <tr>
                  <th scope="col">타입(전용면적)</th>
                  <th scope="col">평형</th>
                  <th scope="col">평균 매매가</th>
                  <th scope="col">최고가</th>
                  <th scope="col">거래</th>
                  <th scope="col" class="hide-sm">최근 거래일</th>
                </tr>
              </thead>
              <tbody>
                <c:forEach var="row" items="${data.areaRows}">
                  <tr>
                    <td><strong><c:out value="${row.areaM2Text}"/>㎡</strong></td>
                    <td><span class="apt-area"><c:out value="${row.pyeongText}"/>평</span></td>
                    <td><span class="apt-price"><c:out value="${row.avgText}"/></span></td>
                    <td><c:out value="${row.maxText}"/></td>
                    <td class="num"><c:out value="${row.countText}"/>건</td>
                    <td class="num hide-sm"><c:out value="${row.lastDateText}"/></td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </c:otherwise>
        </c:choose>
      </div>
    </section>

    <%-- ============ 최근 매매 ============ --%>
    <section class="panel">
      <div class="panel-head">
        <h2>최근 매매 실거래</h2>
        <span class="apt-range">누적 <c:out value="${data.tradeTotalText}"/>건 · 최신 60건</span>
      </div>
      <div class="panel-body is-flush">
        <c:choose>
          <c:when test="${empty data.trades}">
            <p class="apt-muted apt-pad">등록된 매매 실거래가 없습니다.</p>
          </c:when>
          <c:otherwise>
            <table class="data-table apt-table">
              <caption class="skip-link">최근 매매 실거래 목록</caption>
              <thead>
                <tr>
                  <th scope="col">거래일자</th>
                  <th scope="col">거래금액</th>
                  <th scope="col">타입(평형)</th>
                  <th scope="col">전용면적</th>
                  <th scope="col" class="hide-sm">층</th>
                  <th scope="col" class="hide-sm">평당가</th>
                </tr>
              </thead>
              <tbody>
                <c:forEach var="t" items="${data.trades}">
                  <tr>
                    <td class="num"><c:out value="${t.dealText}"/></td>
                    <td><span class="apt-price"><c:out value="${t.priceText}"/></span></td>
                    <td><span class="apt-area"><c:out value="${t.areaText}"/></span></td>
                    <td class="num"><c:out value="${t.areaM2Text}"/></td>
                    <td class="num hide-sm"><c:out value="${t.floor}"/></td>
                    <td class="num hide-sm"><c:out value="${t.pricePerPyeongText}"/></td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </c:otherwise>
        </c:choose>
      </div>
    </section>

    <%-- ============ 최근 전세 ============ --%>
    <section class="panel">
      <div class="panel-head">
        <h2>최근 전세 실거래</h2>
        <span class="apt-range">누적 <c:out value="${data.jeonseTotalText}"/>건 · 최신 30건</span>
      </div>
      <div class="panel-body is-flush">
        <c:choose>
          <c:when test="${empty data.jeonses}">
            <p class="apt-muted apt-pad">등록된 전세 실거래가 없습니다.</p>
          </c:when>
          <c:otherwise>
            <table class="data-table apt-table">
              <caption class="skip-link">최근 전세 실거래 목록</caption>
              <thead>
                <tr>
                  <th scope="col">거래일자</th>
                  <th scope="col">전세금</th>
                  <th scope="col">타입(평형)</th>
                  <th scope="col">전용면적</th>
                  <th scope="col" class="hide-sm">층</th>
                </tr>
              </thead>
              <tbody>
                <c:forEach var="t" items="${data.jeonses}">
                  <tr>
                    <td class="num"><c:out value="${t.dealText}"/></td>
                    <td><span class="apt-price"><c:out value="${t.priceText}"/></span></td>
                    <td><span class="apt-area"><c:out value="${t.areaText}"/></span></td>
                    <td class="num"><c:out value="${t.areaM2Text}"/></td>
                    <td class="num hide-sm"><c:out value="${t.floor}"/></td>
                  </tr>
                </c:forEach>
              </tbody>
            </table>
          </c:otherwise>
        </c:choose>
      </div>
    </section>

    <div class="apt-foot-actions">
      <a class="apt-back" href="<c:out value='${ctx}'/>/apt">
        &larr; <c:out value="${apt.regionSigungu}"/> 아파트 목록
      </a>
    </div>
  </div>
</div>

<%-- 차트 데이터: 서버가 조립한 JSON (외부 라이브러리 없이 직접 렌더링) --%>
<script type="application/json" id="apt-chart-data">${data.chartJson}</script>
<script src="<c:out value='${ctx}'/>/assets/js/apt.js?v=${assetVer}"></script>

<%@ include file="/WEB-INF/views/common/footer.jsp" %>
