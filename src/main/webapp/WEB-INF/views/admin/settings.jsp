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
      <div class="panel-head"><h2>카카오 지도 API 키</h2></div>
      <div class="panel-body" style="font-size:12.5px;line-height:1.8;color:var(--muted)">
        지도 API 키 등록·변경·삭제는
        <a href="<c:out value='${ctx}'/>/admin/metro" style="font-weight:700;color:var(--accent)">전철노선 관리</a>
        화면에서 한 곳에서 관리합니다.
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
