package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.service.CategoryService;
import kr.salzip.imjangwang.service.ContentService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * 관리자 대시보드. /admin, /admin/dashboard
 */
@WebServlet(name = "AdminDashboardServlet", urlPatterns = {"/admin", "/admin/dashboard"})
public class AdminDashboardServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final ContentService contentService = new ContentService();
    private final CategoryService categoryService = new CategoryService();
    private final AdminLogDao logDao = new AdminLogDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Map<String, Object> data = contentService.dashboardData();
        data.put("monitoring", categoryService.monitoring(6));
        data.put("logs", logDao.findRecent(8));
        data.put("logCountToday", logDao.countToday());

        req.setAttribute("pageTitle", "대시보드");
        req.setAttribute("data", data);
        adminRender(req, resp, "dashboard", "dashboard");
    }
}
