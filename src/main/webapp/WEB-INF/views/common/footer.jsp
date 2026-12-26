</main>

<footer class="site-footer">
  <div class="wrap">
    <div class="footer-main">
      <div class="footer-brand">
        <div class="logo"><c:out value="${siteName}"/></div>
        <p><c:out value="${siteConfig['site.footer.text']}"/></p>
      </div>
      <div class="footer-col">
        <h3>분야</h3>
        <ul>
          <c:forEach var="root" items="${navRoots}" varStatus="s">
            <c:if test="${s.index < 5}">
              <li><a href="<c:out value='${ctx}'/>/category/<c:out value='${root.categorySlug}'/>"><c:out value="${root.categoryName}"/></a></li>
            </c:if>
          </c:forEach>
        </ul>
      </div>
      <div class="footer-col">
        <h3>채널 · 운영</h3>
        <ul>
          <c:if test="${not empty siteConfig['site.youtube.channel']}">
            <li><a href="<c:out value='${siteConfig["site.youtube.channel"]}'/>" target="_blank" rel="noopener noreferrer">유튜브 채널</a></li>
          </c:if>
          <c:if test="${not empty siteConfig['site.cafe.url']}">
            <li><a href="<c:out value='${siteConfig["site.cafe.url"]}'/>" target="_blank" rel="noopener noreferrer">카페</a></li>
          </c:if>
          <li><a href="<c:out value='${ctx}'/>/news">전체 소식</a></li>
          <li><a href="<c:out value='${ctx}'/>/archive">자료</a></li>
          <li><a href="<c:out value='${ctx}'/>/sitemap">사이트맵</a></li>
          <li><a href="<c:out value='${ctx}'/>/admin/login" rel="nofollow">관리자</a></li>
        </ul>
      </div>
    </div>
    <div class="footer-bottom">
      <span>&copy; <c:out value="${siteName}"/>. 지역 개발 정보 아카이브.</span>
      <span>본 사이트의 콘텐츠는 출처와 함께 기록됩니다.</span>
    </div>
  </div>
</footer>

<script src="<c:out value='${ctx}'/>/assets/js/app.js?v=${assetVer}"></script>
</body>
</html>
