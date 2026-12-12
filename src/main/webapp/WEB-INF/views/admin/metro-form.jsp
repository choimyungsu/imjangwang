<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<section class="panel">
  <div class="panel-head">
    <h2><c:out value="${isEdit ? '전철노선 수정' : '전철노선 등록'}"/></h2>
    <a class="btn btn-sm" href="<c:out value='${ctx}'/>/admin/metro">목록으로</a>
  </div>
  <div class="panel-body">

    <form method="post" action="<c:out value='${ctx}'/>/admin/metro/save" id="metro-form">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="lineId" value="${line.lineId}">

      <h3 class="metro-form-sec">기본 정보</h3>
      <div class="form-grid">

        <div class="form-row">
          <label class="lbl" for="lineName">노선 이름 <span class="req">*</span></label>
          <input class="input" type="text" id="lineName" name="lineName" required maxlength="120"
                 value="<c:out value='${line.lineName}'/>"
                 placeholder="예) 대장홍대선 (대장지구~홍대입구)">
          <div class="help">사용자 화면·관리자 목록에 표시되는 정식 이름입니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="shortName">짧은 이름</label>
          <input class="input" type="text" id="shortName" name="shortName" maxlength="60"
                 value="<c:out value='${line.shortName}'/>"
                 placeholder="예) 대장홍대선">
          <div class="help">탭·전광판에 쓰입니다. 비우면 노선 이름을 사용합니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="lineCode">노선 코드 <span class="req">*</span></label>
          <input class="input" type="text" id="lineCode" name="lineCode" maxlength="60"
                 value="<c:out value='${line.lineCode}'/>"
                 placeholder="예) daegang-hongdae">
          <div class="help">
            영문 소문자·숫자·하이픈 3~60자. URL·저장 키로 쓰이므로 <strong>수정 시 신중히</strong> 변경하세요.
            비우면 이름으로 자동 생성합니다.
          </div>
        </div>

        <div class="form-row">
          <label class="lbl" for="sortOrder">정렬 순서</label>
          <input class="input" type="number" id="sortOrder" name="sortOrder" min="0" max="99999"
                 value="${line.sortOrder}">
          <div class="help">숫자가 작을수록 먼저 표시됩니다. (10·20·30 처럼 띄워 쓰면 사이에 끼워 넣기 편합니다)</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="badge">배지 글자</label>
          <input class="input" type="text" id="badge" name="badge" maxlength="4"
                 value="<c:out value='${line.badge}'/>" placeholder="예) 대">
          <div class="help">노선 목록 왼쪽 원형 배지에 들어갈 1~2글자입니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="color">대표색</label>
          <div style="display:flex;gap:8px;align-items:center">
            <input class="input" type="color" id="color-picker" style="width:52px;padding:3px;flex:0 0 auto"
                   value="<c:out value='${empty line.color ? "#0E7490" : line.color}'/>">
            <input class="input" type="text" id="color" name="color" maxlength="9"
                   value="<c:out value='${line.color}'/>" placeholder="#0E7490">
          </div>
          <div class="help">노선 선·배지·라벨에 사용됩니다. (#RRGGBB)</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="colorDark">진한 색 (테두리)</label>
          <div style="display:flex;gap:8px;align-items:center">
            <input class="input" type="color" id="colorDark-picker" style="width:52px;padding:3px;flex:0 0 auto"
                   value="<c:out value='${empty line.colorDark ? "#0b5563" : line.colorDark}'/>">
            <input class="input" type="text" id="colorDark" name="colorDark" maxlength="9"
                   value="<c:out value='${line.colorDark}'/>" placeholder="비우면 대표색 사용">
          </div>
          <div class="help">환승역 테두리에 쓰입니다. 비워 두면 대표색을 그대로 씁니다.</div>
        </div>

        <div class="form-row is-wide">
          <label class="lbl" for="description">설명</label>
          <textarea class="textarea" id="description" name="description" maxlength="300"
                    style="min-height:70px"
                    placeholder="노선 개요·환승 정보 등 관리자 메모"><c:out value="${line.description}"/></textarea>
        </div>
      </div>

      <h3 class="metro-form-sec">방향 표기 · 연장 구간</h3>
      <div class="form-grid">
        <div class="form-row">
          <label class="lbl" for="dirLabelForward">정방향 표기</label>
          <input class="input" type="text" id="dirLabelForward" name="dirLabelForward" maxlength="60"
                 value="<c:out value='${line.dirLabelForward}'/>" placeholder="예) 하행 · 홍대입구행">
          <div class="help">비우면 「종점역이름 + 행」으로 자동 표기합니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="dirLabelBackward">역방향 표기</label>
          <input class="input" type="text" id="dirLabelBackward" name="dirLabelBackward" maxlength="60"
                 value="<c:out value='${line.dirLabelBackward}'/>" placeholder="예) 상행 · 대장지구행">
          <div class="help">비우면 「기점역이름 + 행」으로 자동 표기합니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="stubDLat">기점 스텁 위도 오프셋</label>
          <input class="input" type="text" id="stubDLat" name="stubDLat" maxlength="20"
                 value="${line.stubDLat}" placeholder="예) -0.0042">
          <div class="help">기점 역 앞쪽으로 짧게 뻗는 선의 오프셋입니다. 0 이면 표시하지 않습니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="stubDLng">기점 스텁 경도 오프셋</label>
          <input class="input" type="text" id="stubDLng" name="stubDLng" maxlength="20"
                 value="${line.stubDLng}" placeholder="예) -0.0038">
          <div class="help">위 오프셋과 함께 씁니다.</div>
        </div>

        <div class="form-row">
          <label class="lbl" for="futureLabel">장래 연장 라벨</label>
          <input class="input" type="text" id="futureLabel" name="futureLabel" maxlength="80"
                 value="<c:out value='${line.futureLabel}'/>" placeholder="예) 대장지구 북측 · 장래연장">
          <div class="help">비우면 연장 점선을 그리지 않습니다.</div>
        </div>
        <div class="form-row">
          <label class="lbl" for="futureAnchor">연장 기준점</label>
          <select class="select" id="futureAnchor" name="futureAnchor">
            <option value="first" ${line.futureAnchor eq 'last' ? '' : 'selected'}>기점(first) 방향</option>
            <option value="last" ${line.futureAnchor eq 'last' ? 'selected' : ''}>종점(last) 방향</option>
          </select>
          <div class="help">점선을 기점 쪽으로 뻗을지, 종점 쪽으로 뻗을지 정합니다.</div>
        </div>
      </div>

      <h3 class="metro-form-sec">
        역 목록
        <span class="metro-form-hint"><c:out value="${stationHelp}"/></span>
      </h3>
      <div class="form-row">
        <textarea class="textarea is-code" id="stationText" name="stationText" rows="14"
                  spellcheck="false" placeholder="D01|대장지구|37.5452|126.7848|0|0|부천시 오정구 대장동 · 대장지구 중심|부천 대장지구(택지지구)#0E7490
D02|오정|37.5330|126.7965|0|0|부천시 오정구 오정동 · 오정구청 인근|
D04|화곡|37.5416|126.8403|1|0|서울 강서구 화곡동 · 5호선 화곡역 환승|5호선 화곡역#996CAC"><c:out value="${stationText}"/></textarea>
        <div class="help">
          <strong>한 줄에 한 역</strong>이며 위에서 아래 순서대로 노선이 이어집니다.
          <br>
          칸 순서:
          <code>역코드</code>|<code>역이름</code>|<code>위도</code>|<code>경도</code>|<code>환승여부(1/0)</code>|<code>예정여부(1/0)</code>|<code>위치설명</code>|<code>환승정보</code>
          <br>
          환승정보는 <code>이름#색</code> 형태이고, 여러 개면 <code>;</code> 로 구분합니다.
          <br>
          <span id="station-count" class="metro-count">0개 역</span>
          &#183; <span id="station-warn" class="metro-warn"></span>
        </div>
      </div>

      <h3 class="metro-form-sec">
        운행 계통 (분기) <span class="metro-form-hint">선택. Y자 노선이면 여기에 갈래를 적습니다</span>
      </h3>
      <div class="form-row">
        <textarea class="textarea is-code" id="routesText" name="routesText" rows="5"
                  spellcheck="false" placeholder="a|인천공항~하남|D00,D02,D03,D04
b|김포~하남|D01,D02,D03,D04"><c:out value="${routesText}"/></textarea>
        <div class="help">
          <strong>비우면 단일 직선 노선</strong>으로 그려집니다. 위 <em>역 목록</em>의 역코드를 순서대로 적으면 됩니다.
          <br>
          칸 순서: <code>계통코드</code>|<code>계통이름</code>|<code>역코드,역코드,...</code>|<code>배지(선택)</code>
          <br>
          같은 역을 여러 계통에 함께 적으면 그 역에서 갈래가 합쳐집니다(예: 김포공항).
          <br>
          <span id="route-count" class="metro-count">0개 계통</span>
          &#183; <span id="route-warn" class="metro-warn"></span>
        </div>
      </div>

      <h3 class="metro-form-sec">
        장래 연장 좌표 <span class="metro-form-hint">선택. 한 줄에 하나: 위도오프셋|경도오프셋</span>
      </h3>
      <div class="form-row">
        <textarea class="textarea is-code" id="futureText" name="futureText" rows="4"
                  spellcheck="false" placeholder="0|0
0.0075|0.0012
0.0148|0.0030"><c:out value="${futureText}"/></textarea>
        <div class="help">비우면 기존 연장 좌표를 그대로 둡니다. 새로 그리려면 2줄 이상 입력하세요.</div>
      </div>

      <div class="form-row">
        <label class="lbl">공개 상태</label>
        <div class="check-row" style="padding-top:6px">
          <label><input type="checkbox" name="isActive" value="1" ${line.active ? 'checked' : ''}> 사용자 화면에 공개</label>
        </div>
        <div class="help">체크를 해제하면 관리자만 볼 수 있습니다.</div>
      </div>

      <div class="btn-row" style="margin-top:22px">
        <button class="btn btn-primary" type="submit"><c:out value="${isEdit ? '수정 저장' : '등록'}"/></button>
        <a class="btn" href="<c:out value='${ctx}'/>/admin/metro">취소</a>
        <c:if test="${isEdit}">
          <a class="btn" href="<c:out value='${ctx}'/>/network" target="_blank" rel="noopener">전철노선보기 화면 &#8599;</a>
        </c:if>
      </div>
    </form>
  </div>
</section>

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

  // 역 수 실시간 표시
  var ta = document.getElementById('stationText');
  var cnt = document.getElementById('station-count');
  var warn = document.getElementById('station-warn');

  function updateCount() {
    if (!ta) { return; }
    var n = 0;
    var bad = 0;
    var rows = ta.value.replace(/\r\n/g, '\n').split('\n');
    for (var i = 0; i < rows.length; i++) {
      var row = rows[i].trim();
      if (!row || row.charAt(0) === '#') { continue; }
      n++;
      var f = row.split('|');
      if (f.length < 4) { bad++; }
    }
    if (cnt) { cnt.textContent = n + '개 역'; }
    if (warn) {
      if (bad > 0) {
        warn.innerHTML = '<strong style="color:#b91c1c">' + bad + '개 줄의 칸이 부족합니다 (4칸 이상 필요)</strong>';
      } else if (n < 2) {
        warn.innerHTML = '<strong style="color:#b91c1c">역이 2개 이상이어야 노선이 그려집니다</strong>';
      } else {
        warn.textContent = '';
      }
    }
  }
  if (ta) {
    ta.addEventListener('input', updateCount);
    updateCount();
  }

  // 계통(분기) 수 실시간 표시
  var rta = document.getElementById('routesText');
  var rcnt = document.getElementById('route-count');
  var rwarn = document.getElementById('route-warn');

  function updateRouteCount() {
    if (!rta) { return; }
    // 역코드 목록
    var codes = {};
    if (ta) {
      var srows = ta.value.replace(/\r\n/g, '\n').split('\n');
      for (var i = 0; i < srows.length; i++) {
        var srow = srows[i].trim();
        if (!srow || srow.charAt(0) === '#') { continue; }
        var sf = srow.split('|');
        if (sf.length >= 2) { codes[sf[0].trim()] = true; }
      }
    }

    var n = 0;
    var badFields = 0;
    var unknown = [];
    var tooShort = 0;
    var rrows = rta.value.replace(/\r\n/g, '\n').split('\n');
    for (var j = 0; j < rrows.length; j++) {
      var rrow = rrows[j].trim();
      if (!rrow || rrow.charAt(0) === '#') { continue; }
      n++;
      var rf = rrow.split('|');
      if (rf.length < 3) { badFields++; continue; }
      var list = rf[2].split(',');
      var cnt = 0;
      for (var k = 0; k < list.length; k++) {
        var c = list[k].trim();
        if (!c) { continue; }
        cnt++;
        if (!codes[c]) { unknown.push(c); }
      }
      if (cnt < 2) { tooShort++; }
    }

    if (rcnt) { rcnt.textContent = n + '개 계통'; }
    if (rwarn) {
      if (badFields > 0) {
        rwarn.innerHTML = '<strong style="color:#b91c1c">' + badFields + '개 줄의 칸이 부족합니다 (3칸 이상 필요)</strong>';
      } else if (unknown.length) {
        rwarn.innerHTML = '<strong style="color:#b91c1c">역 목록에 없는 코드: ' + unknown.join(', ') + '</strong>';
      } else if (tooShort > 0) {
        rwarn.innerHTML = '<strong style="color:#b91c1c">' + tooShort + '개 계통의 역이 2개 미만입니다</strong>';
      } else if (n > 0) {
        rwarn.innerHTML = '<span style="color:#1f7a44">저장하면 계통 ' + n + '개로 갈라집니다</span>';
      } else {
        rwarn.textContent = '';
      }
    }
  }
  if (rta) {
    rta.addEventListener('input', updateRouteCount);
    updateRouteCount();
  }
  if (ta) {
    ta.addEventListener('input', updateRouteCount);
  }

  // 이름 → 코드 자동 생성 (신규 등록 시에만)
  var nameEl = document.getElementById('lineName');
  var codeEl = document.getElementById('lineCode');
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
