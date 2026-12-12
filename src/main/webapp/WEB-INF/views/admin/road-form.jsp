<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<section class="panel">
  <div class="panel-head">
    <h2><c:out value="${isEdit ? '도로 수정' : '도로 등록'}"/></h2>
    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/road">목록으로</a>
  </div>
  <div class="panel-body">

    <form method="post" action="<c:out value='${ctx}'/>/admin/road/save" id="road-form">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="roadId" value="${road.roadId}">

      <h3 class="metro-form-sec">기본 정보</h3>
      <div class="form-grid">

        <div class="form-row">
          <label class="lbl" for="roadName">도로명 <span class="req">*</span></label>
          <input class="input" type="text" id="roadName" name="roadName" required maxlength="120"
                 value="<c:out value='${road.roadName}'/>"
                 placeholder="예) 대장~신월 지하차도 건설공사">
          <div class="help">사용자 화면·관리자 목록에 표시되는 정식 명칭입니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="shortName">짧은 이름</label>
          <input class="input" type="text" id="shortName" name="shortName" maxlength="60"
                 value="<c:out value='${road.shortName}'/>"
                 placeholder="예) 대장지하차도">
          <div class="help">지도 상단 목록·라벨에 쓰입니다. 비우면 도로명을 사용합니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="roadCode">도로 코드</label>
          <input class="input" type="text" id="roadCode" name="roadCode" maxlength="60"
                 value="<c:out value='${road.roadCode}'/>"
                 placeholder="비우면 도로명으로 자동 생성">
          <div class="help">
            영문 소문자·숫자·하이픈. URL 키로 쓰이므로 <strong>수정 시 신중히</strong> 변경하세요.
          </div>
        </div>

        <div class="form-row">
          <label class="lbl" for="sortOrder">정렬 순서</label>
          <input class="input" type="number" id="sortOrder" name="sortOrder" min="0" max="99999"
                 value="${road.sortOrder}">
          <div class="help">숫자가 작을수록 먼저 표시됩니다. (10·20·30 처럼 띄워 쓰면 끼워 넣기 편합니다)</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="color">노선 대표색</label>
          <div style="display:flex;gap:8px;align-items:center">
            <input class="input" type="color" id="color-picker" style="width:52px;padding:3px;flex:0 0 auto"
                   value="<c:out value='${empty road.color ? "#1D4ED8" : road.color}'/>">
            <input class="input" type="text" id="color" name="color" maxlength="9"
                   value="<c:out value='${road.color}'/>" placeholder="#1D4ED8">
          </div>
          <div class="help">지도에 그려지는 도로 선의 색입니다. (#RRGGBB)</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="colorDark">테두리 진한 색</label>
          <div style="display:flex;gap:8px;align-items:center">
            <input class="input" type="color" id="colorDark-picker" style="width:52px;padding:3px;flex:0 0 auto"
                   value="<c:out value='${empty road.colorDark ? "#1e3a8a" : road.colorDark}'/>">
            <input class="input" type="text" id="colorDark" name="colorDark" maxlength="9"
                   value="<c:out value='${road.colorDark}'/>" placeholder="비우면 대표색 사용">
          </div>
          <div class="help">도로 선 바깥 테두리에 쓰입니다. 비워 두면 대표색을 그대로 씁니다.</div>
        </div>
      </div>

      <h3 class="metro-form-sec">공사 정보</h3>
      <div class="form-grid">

        <div class="form-row">
          <label class="lbl" for="workStart">공사 시작일</label>
          <input class="input" type="date" id="workStart" name="workStart"
                 value="${road.workStart}">
          <div class="help">날짜를 넣으면 목록·지도에 <b>2026.03.01 ~ 2027.12.31</b> 처럼 표시됩니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="workEnd">공사 종료일</label>
          <input class="input" type="date" id="workEnd" name="workEnd"
                 value="${road.workEnd}">
          <div class="help">시작일보다 빠르면 자동으로 서로 바꿔 저장합니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="workPeriod">공사기간 표기 (직접 입력)</label>
          <input class="input" type="text" id="workPeriod" name="workPeriod" maxlength="60"
                 value="<c:out value='${road.workPeriod}'/>"
                 placeholder="예) 2026.03 ~ 2027.12 / 1단계 2026년">
          <div class="help">
            위 날짜 대신 <b>이 문구가 우선</b> 표시됩니다. 「1단계·2단계」처럼 나눠 적을 때 편합니다.
            비우면 날짜로 자동 표기하고, 둘 다 없으면 「미정」으로 나옵니다.
          </div>
        </div>

        <div class="form-row">
          <label class="lbl" for="contractor">시행사 / 발주처</label>
          <input class="input" type="text" id="contractor" name="contractor" maxlength="120"
                 value="<c:out value='${road.contractor}'/>"
                 placeholder="예) 부천시 · LH">
          <div class="help">선택 사항입니다. 지도 정보 패널에 표시됩니다.</div>
        </div>

        <div class="form-row is-wide">
          <label class="lbl" for="connectRoad">접속도로</label>
          <input class="input" type="text" id="connectRoad" name="connectRoad" maxlength="200"
                 value="<c:out value='${road.connectRoad}'/>"
                 placeholder="예) 서부간선도로 ~ 신월IC">
          <div class="help">이 도로가 이어지는 기존 도로입니다. 목록·지도 정보 패널에 표시됩니다.</div>
        </div>

        <div class="form-row is-wide">
          <label class="lbl" for="description">설명</label>
          <textarea class="textarea" id="description" name="description" maxlength="300"
                    style="min-height:78px"
                    placeholder="공사 개요·구간·차로 수 등 사용자에게 보여줄 설명"><c:out value="${road.description}"/></textarea>
          <div class="help">지도 정보 패널에 그대로 표시됩니다. (최대 300자)</div>
        </div>
      </div>

      <div class="form-row">
        <label class="lbl">공개 상태</label>
        <div class="check-row" style="padding-top:6px">
          <label><input type="checkbox" name="isActive" value="1" ${road.active ? 'checked' : ''}> 사용자 화면에 공개</label>
        </div>
        <div class="help">체크를 해제하면 관리자만 볼 수 있습니다.</div>
      </div>

      <div class="btn-row" style="margin-top:22px">
        <button class="btn btn-primary" type="submit"><c:out value="${isEdit ? '수정 저장' : '등록'}"/></button>
        <a class="btn" href="<c:out value='${ctx}'/>/admin/road">취소</a>
        <c:if test="${isEdit}">
          <a class="btn" href="<c:out value='${ctx}'/>/road/${road.roadId}" target="_blank" rel="noopener">지도에서 열기 &#8599;</a>
        </c:if>
      </div>
    </form>
  </div>
</section>

<c:if test="${isEdit}">
<section class="panel" style="margin-top:22px">
  <div class="panel-head">
    <h2>선형 · 사진 지점</h2>
    <span style="font-size:12px;color:var(--muted)">
      선형 ${road.pointCount}점 · 사진 지점 ${road.siteCount}개 · 사진 ${road.photoCount}장
    </span>
  </div>
  <div class="panel-body">
    <div style="font-size:13px;line-height:1.9;color:var(--muted);margin-bottom:14px">
      도로 <b>선형(파란 선)</b>과 <b>사진 지점</b>은 지도에서 직접 그립니다.
      지도 화면에서 도로를 선택하면 「정보 수정 / 선형 다시 그리기 / 도로 삭제」 도구가 나타납니다.
    </div>
    <div class="btn-row">
      <a class="btn btn-primary" href="<c:out value='${ctx}'/>/road/${road.roadId}" target="_blank" rel="noopener">
        지도에서 선형·사진 편집하기 &#8599;
      </a>
    </div>

    <c:choose>
      <c:when test="${not road.drawable}">
        <div class="empty-state" style="margin-top:16px">
          <strong>아직 도로 선형이 없습니다</strong>
          <p>지도 화면에서 [도로 그리기]를 눌러 도로를 따라 클릭한 뒤 저장하세요.</p>
        </div>
      </c:when>
      <c:otherwise>
        <table class="data-table" style="margin-top:16px">
          <thead>
            <tr>
              <th style="width:70px">코드</th>
              <th>지점 이름</th>
              <th style="width:120px">좌표</th>
              <th style="width:190px">주소 / 접속도로</th>
              <th style="width:190px">기간대</th>
              <th style="width:70px">사진</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="site" items="${road.sites}">
              <tr>
                <td><code style="font-size:11.5px;color:#475569"><c:out value="${site.siteCode}"/></code></td>
                <td><strong><c:out value="${site.siteNameOrCode}"/></strong></td>
                <td style="font-size:11px;color:var(--muted)">
                  ${site.latText}<br>${site.lngText}
                </td>
                <td style="font-size:12px">
                  <c:out value="${site.address}"/>
                  <c:if test="${not empty site.connectRoad}">
                    <br><span style="color:var(--muted)">접속: <c:out value="${site.connectRoad}"/></span>
                  </c:if>
                </td>
                <td style="font-size:12px">
                  <c:choose>
                    <c:when test="${empty site.periodLabels}">
                      <span style="color:#9aa3af">-</span>
                    </c:when>
                    <c:otherwise>
                      <c:forEach var="pl" items="${site.periodLabels}" varStatus="ps">
                        <c:if test="${ps.index > 0}"> · </c:if><c:out value="${pl}"/>
                      </c:forEach>
                    </c:otherwise>
                  </c:choose>
                </td>
                <td class="num"><strong>${site.photoCount}</strong></td>
              </tr>
            </c:forEach>
            <c:if test="${empty road.sites}">
              <tr>
                <td colspan="6" style="text-align:center;color:var(--muted);padding:22px 0">
                  아직 사진 지점이 없습니다. 지도에서 [사진 지점]을 눌러 추가하세요.
                </td>
              </tr>
            </c:if>
          </tbody>
        </table>
      </c:otherwise>
    </c:choose>
  </div>
</section>
</c:if>

<script>
(function () {
  // 색 선택기 ↔ 텍스트 동기화
  function bindColor(pickerId, textId) {
    var p = document.getElementById(pickerId);
    var t = document.getElementById(textId);
    if (!p || !t) { return; }
    p.addEventListener('input', function () { t.value = p.value.toUpperCase(); });
    t.addEventListener('input', function () {
      if (/^#[0-9A-Fa-f]{6}$/.test(t.value.trim())) { p.value = t.value.trim(); }
    });
  }
  bindColor('color-picker', 'color');
  bindColor('colorDark-picker', 'colorDark');

  // 이름 → 코드 자동 생성 (신규 등록 시에만)
  var nameEl = document.getElementById('roadName');
  var codeEl = document.getElementById('roadCode');
  var editing = <c:out value="${isEdit ? 'true' : 'false'}"/>;
  if (nameEl && codeEl) {
    nameEl.addEventListener('input', function () {
      if (editing || codeEl.dataset.touched) { return; }
      var s = nameEl.value.trim().toLowerCase()
        .replace(/[^0-9a-z\s-]/g, '')
        .replace(/\s+/g, '-').replace(/-{2,}/g, '-').replace(/^-|-$/g, '');
      codeEl.value = s;
    });
    codeEl.addEventListener('input', function () { codeEl.dataset.touched = '1'; });
  }
})();
</script>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
