package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.dao.SiteConfigDao;
import kr.salzip.imjangwang.service.CategoryService;
import kr.salzip.imjangwang.util.AppConfig;
import kr.salzip.imjangwang.util.CsrfUtil;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 공개 화면 공통 부모. 뷰 렌더링·공통 모델 주입을 담당합니다.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    protected static final String VIEW = "/WEB-INF/views/";

    /**
     * 정적 에셋(style.css / app.js / docs-jstree.js ...) 캐시 무효화용 버전 문자열.
     *
     * <p>서버(애플리케이션)가 기동할 때의 시각을 초 단위로 박아 둡니다. 재배포 = 재기동이므로
     * WAR 를 새로 올릴 때마다 값이 바뀌고, 브라우저가 예전 CSS/JS 를 캐시에서 물고 있어
     * 화면이 안 바뀌는 문제를 막습니다.</p>
     */
    private static final String ASSET_VERSION = String.valueOf(System.currentTimeMillis() / 1000L);

    private final SiteConfigDao configDao = new SiteConfigDao();
    private final CategoryService categoryService = new CategoryService();

    /** JSP 뷰 렌더링. 공통 모델(사이트 설정, 내비게이션)을 먼저 주입합니다. */
    protected void render(HttpServletRequest req, HttpServletResponse resp, String viewPath)
            throws ServletException, IOException {
        injectCommon(req);
        resp.setContentType("text/html; charset=UTF-8");
        req.getRequestDispatcher(VIEW + viewPath + ".jsp").forward(req, resp);
    }

    /** 404 페이지 렌더링. */
    protected void notFound(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        injectCommon(req);
        req.setAttribute("errorMessage", "요청하신 페이지를 찾을 수 없습니다.");
        req.getRequestDispatcher("/WEB-INF/views/error/404.jsp").forward(req, resp);
    }

    private void injectCommon(HttpServletRequest req) {
        Map<String, String> config = configDao.loadAll();
        req.setAttribute("siteConfig", config);
        req.setAttribute("siteName", config.get("site.name"));
        req.setAttribute("siteTagline", config.get("site.tagline"));
        req.setAttribute("siteDescription", config.get("site.description"));
        req.setAttribute("siteBaseUrl", AppConfig.siteBaseUrl());
        req.setAttribute("logoPath", WebUtil.mediaUrl(config.get("site.logo")));

        // 정적 에셋(style.css 등) 캐시 무효화용 버전 — JSP 에서 ?v=${assetVer} 로 붙입니다.
        req.setAttribute("assetVer", ASSET_VERSION);

        // 상단 내비게이션: 루트 카테고리 + 하위 2단계
        List<kr.salzip.imjangwang.model.Category> navRoots = categoryService.roots(true);
        for (kr.salzip.imjangwang.model.Category root : navRoots) {
            root.setChildren(categoryService.findByParent(root.getCategoryId(), true));
        }
        req.setAttribute("navRoots", navRoots);

        // 검색어 유지
        req.setAttribute("currentPath", req.getRequestURI());
        req.setAttribute("currentQuery", req.getParameter("q"));

        // canonical / og:url 용 현재 페이지 경로 (컨텍스트 포함, 예: /salzip/content/1)
        // JSP 로 forward 된 뒤에는 getRequestURI() 가 "/WEB-INF/views/..." 를 돌려주므로
        // forward 직전 URI(javax.servlet.forward.request_uri)를 우선 사용합니다.
        String canonicalPath = null;
        Object forwardedUri = req.getAttribute("javax.servlet.forward.request_uri");
        if (forwardedUri instanceof String && !((String) forwardedUri).isEmpty()) {
            canonicalPath = (String) forwardedUri;
        }
        if (canonicalPath == null) {
            canonicalPath = req.getRequestURI();
        }
        req.setAttribute("canonicalPath", canonicalPath);

        // 오늘 날짜 (신문형 지면 표기)
        java.time.LocalDate today = java.time.LocalDate.now();
        String[] week = {"월", "화", "수", "목", "금", "토", "일"};
        req.setAttribute("todayText", today.format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd"))
                + " (" + week[today.getDayOfWeek().getValue() - 1] + ")");

        // CSRF 토큰 (관리자 폼용으로도 사용)
        req.setAttribute("csrfToken", CsrfUtil.token(req));

        /*
         * 관리자 세션 노출.
         * AdminAuthFilter 는 /admin/* 에만 매핑되어 있어서 공개 화면에는
         * loginAdmin 요청 속성이 없습니다. 그런데 공개 기사 화면에서도
         * "관리자로 로그인했으면 바로 수정" 버튼을 보여줘야 하므로,
         * 세션에 관리자가 있으면 공개 요청에도 속성을 심어 줍니다.
         * (권한 판단이 아니라 표시 여부 판단용이며, 실제 수정 화면 접근은
         *  AdminAuthFilter 가 다시 검사합니다.)
         */
        HttpSession publicSession = req.getSession(false);
        if (publicSession != null) {
            Object loggedInAdmin = publicSession.getAttribute("loginAdmin");
            if (loggedInAdmin != null) {
                req.setAttribute("loginAdmin", loggedInAdmin);
            }
        }
    }

    /** 페이지 번호 파싱 (1 이상). */
    protected int page(HttpServletRequest req) {
        int p = WebUtil.intParam(req, "page", 1);
        return p < 1 ? 1 : p;
    }

    protected void cache(HttpServletResponse resp, int seconds) {
        resp.setHeader("Cache-Control", "public, max-age=" + seconds);
    }
}
