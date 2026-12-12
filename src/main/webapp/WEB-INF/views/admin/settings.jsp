<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ include file="/WEB-INF/views/admin/layout-head.jsp" %>

<div style="display:grid;grid-template-columns:minmax(0,1.4fr) minmax(0,1fr);gap:20px" class="settings-grid">

  <section class="panel">
    <div class="panel-head"><h2>사이트 설정</h2></div>
    <div class="panel-body">
      <form method="post" action="<c:out value='${ctx}'/>/admin/settings/config">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <div class="form-row">
          <label class="lbl" for="siteName">사이트명</label>
          <input class="input" type="text" id="siteName" name="siteName" maxlength="60" value="<c:out value='${config["site.name"]}'/>">
        </div>
        <div class="form-row">
          <label class="lbl" for="siteTagline">한 줄 소개 (로고 옆)</label>
          <input class="input" type="text" id="siteTagline" name="siteTagline" maxlength="80" value="<c:out value='${config["site.tagline"]}'/>">
        </div>
        <div class="form-row">
          <label class="lbl" for="siteDescription">사이트 설명 (meta description)</label>
          <textarea class="textarea" id="siteDescription" name="siteDescription" maxlength="300" style="min-height:74px"><c:out value="${config['site.description']}"/></textarea>
        </div>
        <div class="form-row">
          <label class="lbl" for="siteLogo">로고 이미지 경로</label>
          <input class="input" type="text" id="siteLogo" name="siteLogo" maxlength="500" value="<c:out value='${config["site.logo"]}'/>" placeholder="비우면 텍스트 로고 사용">
        </div>
        <div class="form-row">
          <label class="lbl" for="youtubeChannel">유튜브 채널 URL</label>
          <input class="input" type="url" id="youtubeChannel" name="youtubeChannel" maxlength="500" value="<c:out value='${config["site.youtube.channel"]}'/>">
        </div>
        <div class="form-row">
          <label class="lbl" for="cafeUrl">카페 URL</label>
          <input class="input" type="url" id="cafeUrl" name="cafeUrl" maxlength="500" value="<c:out value='${config["site.cafe.url"]}'/>">
        </div>
        <div class="form-row">
          <label class="lbl" for="footerText">푸터 문구</label>
          <textarea class="textarea" id="footerText" name="footerText" maxlength="300" style="min-height:64px"><c:out value="${config['site.footer.text']}"/></textarea>
        </div>
        <button class="btn btn-primary" type="submit">설정 저장</button>
      </form>
    </div>
  </section>

  <div>
    <section class="panel">
      <div class="panel-head"><h2>비밀번호 변경</h2></div>
      <div class="panel-body">
        <form method="post" action="<c:out value='${ctx}'/>/admin/settings/password" autocomplete="off">
          <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
          <div class="form-row">
            <label class="lbl" for="oldPassword">현재 비밀번호</label>
            <input class="input" type="password" id="oldPassword" name="oldPassword" required maxlength="100">
          </div>
          <div class="form-row">
            <label class="lbl" for="newPassword">새 비밀번호 (8자 이상)</label>
            <input class="input" type="password" id="newPassword" name="newPassword" required minlength="8" maxlength="100">
          </div>
          <div class="form-row">
            <label class="lbl" for="confirmPassword">새 비밀번호 확인</label>
            <input class="input" type="password" id="confirmPassword" name="confirmPassword" required minlength="8" maxlength="100">
          </div>
          <button class="btn btn-primary" type="submit">변경 후 재로그인</button>
        </form>
      </div>
    </section>

    <section class="panel">
      <div class="panel-head"><h2>카카오 지도 키 (전철노선보기)</h2></div>
      <div class="panel-body">
        <div style="margin-bottom:12px;font-size:12.5px;line-height:1.8;color:var(--muted)">
          <c:choose>
            <c:when test="${not empty kakaoKey}">
              <span class="key-state on">&#10003; 등록됨</span>
              <div class="key-masked" style="margin-top:6px"><c:out value="${kakaoKey}"/></div>
            </c:when>
            <c:otherwise>
              <span class="key-state off">&#10007; 미등록</span>
              <div style="margin-top:6px">
                키가 없으면 <b>전철노선보기</b> 화면에서 지도 대신 키 입력창이 뜹니다.
              </div>
            </c:otherwise>
          </c:choose>
          <c:if test="${not empty kakaoKeySource}">
            <div style="margin-top:6px;font-size:11.5px">
              읽은 위치: <code><c:out value="${kakaoKeySource}"/></code>
              <c:if test="${fn:startsWith(kakaoKeySource, 'db:')}">&#183; 관리자 화면에서 저장한 값</c:if>
            </div>
          </c:if>
        </div>

        <form method="post" action="<c:out value='${ctx}'/>/admin/settings/kakao" autocomplete="off">
          <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
          <div class="form-row">
            <label class="lbl" for="kakaoKey">JavaScript 키</label>
            <input class="input" type="text" id="kakaoKey" name="kakaoKey" maxlength="80"
                   placeholder="카카오 Developers &#8594; 앱 &#8594; 앱 키 &#8594; JavaScript 키"
                   value="<c:out value='${kakaoKey}'/>">
            <div class="help">
              카카오 Developers 의 <b>JavaScript 키</b>를 붙여넣으세요. (REST API 키가 아닙니다)
              <br>
              저장하면 <b>서버 재시작 없이</b> 바로 반영됩니다. 키는 DB(<code>iw_site_config</code>)에만 저장되고
              소스·WAR 파일에는 남지 않습니다.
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

    <section class="panel">
      <div class="panel-head"><h2>운영 정보</h2></div>
      <div class="panel-body" style="font-size:13px;color:var(--muted);line-height:1.9">
        <div>서버: Cafe24 Tomcat (JSP / Servlet)</div>
        <div>DB: MySQL (utf8mb4)</div>
        <div>
          업로드 경로:
          <c:choose>
            <c:when test="${uploadDirOk}">
              <code><c:out value="${uploadDir}"/></code>
              <span style="color:#1f7a44;font-weight:600">· 사용 가능</span>
            </c:when>
            <c:otherwise>
              <code><c:out value="${uploadDir}"/></code>
              <span style="color:#c0392b;font-weight:600">· 사용 불가</span>
              <div style="margin-top:6px;padding:8px 10px;background:#fff6f5;border:1px solid #f2c9c4;border-radius:5px;color:#a5342a;word-break:break-all">
                <c:out value="${uploadDirError}"/>
              </div>
              <div style="margin-top:6px">
                <code>upload.base.dir</code> 을 <b>비우면</b>
                <code>$CATALINA_BASE/imjangwang-upload</code> 를 자동으로 만들어 사용합니다.
              </div>
            </c:otherwise>
          </c:choose>
        </div>
        <div>세션 만료: 30분</div>
        <div>관리자 영역은 검색엔진에 노출되지 않습니다.</div>
      </div>
    </section>
  </div>
</div>

<%@ include file="/WEB-INF/views/admin/layout-foot.jsp" %>
