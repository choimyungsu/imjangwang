<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div class="stat-grid">
  <div class="stat-card is-accent">
    <div class="label">전체 콘텐츠</div>
    <div class="value"><fmt:formatNumber value="${data.totalContents}"/><span class="unit">건</span></div>
  </div>
  <div class="stat-card">
    <div class="label">이번 달 등록</div>
    <div class="value"><fmt:formatNumber value="${data.monthContents}"/><span class="unit">건</span></div>
  </div>
  <div class="stat-card">
    <div class="label">모니터링 주제</div>
    <div class="value"><fmt:formatNumber value="${data.monitoringCount}"/><span class="unit">개</span></div>
  </div>
  <div class="stat-card">
    <div class="label">임시저장</div>
    <div class="value"><fmt:formatNumber value="${data.draftContents}"/><span class="unit">건</span></div>
  </div>
  <div class="stat-card">
    <div class="label">누적 조회</div>
    <div class="value"><fmt:formatNumber value="${data.totalViews}"/><span class="unit">회</span></div>
  </div>
</div>

<div class="btn-row" style="margin-bottom:20px">
  <a class="btn btn-primary" href="<c:out value='${ctx}'/>/admin/contents/new">+ 새 콘텐츠 등록</a>
  <a class="btn" href="<c:out value='${ctx}'/>/admin/categories/new">+ 카테고리 추가</a>
  <a class="btn" href="<c:out value='${ctx}'/>/admin/contents?status=DRAFT">임시저장 보기</a>
</div>

<div style="display:grid;grid-template-columns:minmax(0,1.5fr) minmax(0,1fr);gap:20px" class="dash-grid">
  <section class="panel">
    <div class="panel-head">
      <h2>최근 업데이트</h2>
      <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/contents">전체</a>
    </div>
    <div class="panel-body is-flush">
      <table class="data-table">
        <thead>
          <tr><th>ID</th><th>제목</th><th class="hide-sm">유형</th><th class="hide-sm">상태</th><th class="hide-sm">등록일</th></tr>
        </thead>
        <tbody>
          <c:forEach var="c" items="${data.recent}">
            <tr>
              <td class="num">${c.contentId}</td>
              <td class="title-cell">
                <a href="<c:out value='${ctx}'/>/admin/contents/edit?id=${c.contentId}"><c:out value="${c.title}"/></a>
              </td>
              <td class="hide-sm"><span class="tag-type t-${fn:toLowerCase(c.contentType)}"><c:out value="${c.typeLabel}"/></span></td>
              <td class="hide-sm"><span class="badge badge-${fn:toLowerCase(c.status)}"><c:out value="${c.statusLabel}"/></span></td>
              <td class="hide-sm" style="white-space:nowrap;color:var(--muted)"><c:out value="${c.publishedText}"/></td>
            </tr>
          </c:forEach>
          <c:if test="${empty data.recent}">
            <tr><td colspan="5" class="empty-row">등록된 콘텐츠가 없습니다.</td></tr>
          </c:if>
        </tbody>
      </table>
    </div>
  </section>

  <div>
    <section class="panel">
      <div class="panel-head"><h2>모니터링 주제</h2></div>
      <div class="panel-body is-flush">
        <table class="data-table">
          <tbody>
            <c:forEach var="m" items="${data.monitoring}">
              <tr>
                <td>
                  <a href="<c:out value='${ctx}'/>/admin/contents?categoryId=${m.categoryId}"><c:out value="${m.categoryName}"/></a>
                  <div style="font-size:11px;color:var(--muted-light)"><c:out value="${m.categorySlug}"/></div>
                </td>
                <td style="text-align:right;color:var(--muted);white-space:nowrap">${m.contentCount}건</td>
              </tr>
            </c:forEach>
            <c:if test="${empty data.monitoring}">
              <tr><td class="empty-row">모니터링 주제가 없습니다.</td></tr>
            </c:if>
          </tbody>
        </table>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head"><h2>인기 콘텐츠</h2></div>
      <div class="panel-body is-flush">
        <table class="data-table">
          <tbody>
            <c:forEach var="p" items="${data.popular}">
              <tr>
                <td><a href="<c:out value='${ctx}'/>/admin/contents/edit?id=${p.contentId}"><c:out value="${p.title}"/></a></td>
                <td style="text-align:right;color:var(--muted);white-space:nowrap"><fmt:formatNumber value="${p.viewCount}"/></td>
              </tr>
            </c:forEach>
            <c:if test="${empty data.popular}">
              <tr><td class="empty-row">데이터가 없습니다.</td></tr>
            </c:if>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</div>

<section class="panel">
  <div class="panel-head">
    <h2>최근 작업 로그</h2>
    <span style="font-size:12px;color:var(--muted)">오늘 <fmt:formatNumber value="${data.logCountToday}"/>건</span>
  </div>
  <div class="panel-body is-flush">
    <table class="data-table">
      <thead><tr><th>시각</th><th>관리자</th><th>작업</th><th>내용</th><th class="hide-sm">IP</th></tr></thead>
      <tbody>
        <c:forEach var="l" items="${data.logs}">
          <tr>
            <td style="white-space:nowrap;color:var(--muted)"><c:out value="${l.createdText}"/></td>
            <td><c:out value="${l.adminName}"/></td>
            <td><span class="badge badge-draft"><c:out value="${l.actionType}"/></span></td>
            <td><c:out value="${l.description}"/></td>
            <td class="hide-sm" style="color:var(--muted-light)"><c:out value="${l.ipAddress}"/></td>
          </tr>
        </c:forEach>
        <c:if test="${empty data.logs}">
          <tr><td colspan="5" class="empty-row">로그가 없습니다.</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</section>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
