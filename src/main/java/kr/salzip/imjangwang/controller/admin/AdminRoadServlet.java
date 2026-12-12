package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.dao.AdminLogDao;
import kr.salzip.imjangwang.model.Road;
import kr.salzip.imjangwang.service.RoadService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * 도로(공사 노선) 관리 (관리자 전용).
 *
 * <pre>
 * GET  /admin/road             목록
 * GET  /admin/road/new         신규 등록 폼
 * GET  /admin/road/edit?id=    수정 폼
 * POST /admin/road/save        저장 (신규/수정)
 * POST /admin/road/delete      삭제 (소프트)
 * POST /admin/road/toggle      공개/비공개 전환
 * </pre>
 *
 * <p>지도에서 직접 그리기·사진 올리기는 {@code /road} 화면(관리자 로그인)에서
 * 합니다. 이 화면은 <b>도로명·공사기간·접속도로</b> 같은 서지 정보와
 * 지도 화면으로 가는 길을 제공합니다.</p>
 */
@WebServlet(name = "AdminRoadServlet", urlPatterns = {"/admin/road/*"})
public class AdminRoadServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private static final String MENU = "road";

    private final RoadService roadService = new RoadService();
    private final AdminLogDao logDao = new AdminLogDao();

    // ------------------------------------------------------------------
    //  GET
    // ------------------------------------------------------------------
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/new".equals(path) || "/edit".equals(path)) {
            long id = longVal(req, "id", 0L);
            Road road;
            if (id > 0L) {
                road = roadService.findById(id);
                if (road == null) {
                    flashError(req, "도로를 찾을 수 없습니다.");
                    redirect(req, resp, "/admin/road");
                    return;
                }
            } else {
                road = new Road();
                road.setColor("#1D4ED8");
                road.setActive(true);
                road.setSortOrder(roadService.nextSortOrder());
            }

            req.setAttribute("pageTitle", id > 0L ? "도로 수정" : "도로 등록");
            req.setAttribute("road", road);
            req.setAttribute("isEdit", id > 0L);
            adminRender(req, resp, "road-form", MENU);
            return;
        }

        List<Road> roads = roadService.adminRoads();
        req.setAttribute("pageTitle", "도로 관리");
        req.setAttribute("roads", roads);
        req.setAttribute("roadCount", roads.size());
        adminRender(req, resp, "road-list", MENU);
    }

    // ------------------------------------------------------------------
    //  POST
    // ------------------------------------------------------------------
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String path = path(req);

        if ("/save".equals(path)) {
            save(req, resp);
        } else if ("/delete".equals(path)) {
            delete(req, resp);
        } else if ("/toggle".equals(path)) {
            toggle(req, resp);
        } else {
            redirect(req, resp, "/admin/road");
        }
    }

    private void save(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "roadId", 0L);

        Road form = new Road();
        form.setRoadId(id);
        form.setRoadCode(str(req, "roadCode"));
        form.setRoadName(str(req, "roadName"));
        form.setShortName(str(req, "shortName"));
        form.setColor(str(req, "color"));
        form.setColorDark(str(req, "colorDark"));
        form.setDescription(str(req, "description"));
        form.setWorkStart(parseDate(str(req, "workStart")));
        form.setWorkEnd(parseDate(str(req, "workEnd")));
        form.setWorkPeriod(str(req, "workPeriod"));
        form.setConnectRoad(str(req, "connectRoad"));
        form.setContractor(str(req, "contractor"));
        form.setSortOrder(intVal(req, "sortOrder", 0));
        form.setActive(bool(req, "isActive"));

        if (id <= 0L) {
            // 신규: 코드가 비어 있으면 이름으로 자동 생성
            String base = RoadService.slugify(form.getRoadName());
            String code = base;
            int n = 2;
            while (roadService.isCodeTaken(code, 0L) && n < 900) {
                code = base + "-" + n;
                n++;
            }
            form.setRoadCode(code);
        }

        if (roadService.isCodeTaken(form.getRoadCode(), id)) {
            flashError(req, "이미 사용 중인 도로 코드입니다: " + form.getRoadCode());
            redirect(req, resp, id > 0L ? "/admin/road/edit?id=" + id : "/admin/road/new");
            return;
        }

        long savedId;
        try {
            savedId = roadService.save(form);
        } catch (IllegalArgumentException e) {
            flashError(req, e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/road/edit?id=" + id : "/admin/road/new");
            return;
        } catch (RuntimeException e) {
            flashError(req, "저장 중 오류가 발생했습니다: " + e.getMessage());
            redirect(req, resp, id > 0L ? "/admin/road/edit?id=" + id : "/admin/road/new");
            return;
        }

        logDao.write(adminId(req), id > 0L ? "UPDATE" : "CREATE", "ROAD", savedId,
                (id > 0L ? "도로 수정: " : "도로 등록: ") + form.getRoadName()
                        + " / 공사기간 " + form.getWorkPeriodText(),
                WebUtil.clientIp(req));

        if (id <= 0L) {
            // 신규는 지도에서 바로 그릴 수 있도록 지도 화면으로 안내합니다.
            flash(req, "도로가 등록되었습니다. 지도 화면에서 [도로 그리기]로 노선을 그려 주세요.");
        } else {
            flash(req, "도로 정보가 저장되었습니다.");
        }
        redirect(req, resp, "/admin/road");
    }

    private void delete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "roadId", 0L);
        Road road = roadService.findById(id);
        if (road == null) {
            flashError(req, "도로를 찾을 수 없습니다.");
            redirect(req, resp, "/admin/road");
            return;
        }
        roadService.delete(id);
        logDao.write(adminId(req), "DELETE", "ROAD", id,
                "도로 삭제: " + road.getRoadName(), WebUtil.clientIp(req));
        flash(req, "도로가 삭제되었습니다.");
        redirect(req, resp, "/admin/road");
    }

    private void toggle(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = longVal(req, "roadId", 0L);
        Road road = roadService.findById(id);
        if (road == null) {
            flashError(req, "도로를 찾을 수 없습니다.");
            redirect(req, resp, "/admin/road");
            return;
        }
        road.setActive(!road.isActive());
        roadService.save(road);
        logDao.write(adminId(req), "UPDATE", "ROAD", id,
                "도로 공개상태 변경: " + road.getRoadName() + " → " + road.getActiveText(),
                WebUtil.clientIp(req));
        flash(req, "\"" + road.getRoadName() + "\" 도로를 " + road.getActiveText() + " 상태로 바꿨습니다.");
        redirect(req, resp, "/admin/road");
    }

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------
    private String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return p == null ? "/" : p;
    }

    /** "2026-01-05" / "2026.01.05" → LocalDate (빈 값은 null). */
    private static LocalDate parseDate(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) {
            return null;
        }
        s = s.replace('.', '-').replace('/', '-');
        try {
            return s.length() == 7 ? LocalDate.parse(s + "-01") : LocalDate.parse(s);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
