package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.model.AptComplex;
import kr.salzip.imjangwang.service.AptService;
import kr.salzip.imjangwang.util.WebUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;

/**
 * 아파트 시세.
 *
 * <ul>
 *   <li>{@code /apt}        — 시세 목록 (인천광역시 검단구 아파트, 최신 거래순)</li>
 *   <li>{@code /apt/{id}}   — 단지 상세 (거래·전세 동향 차트 + 분석)</li>
 * </ul>
 *
 * <p>기존 콘텐츠(/content) 와는 분리된 화면이며 기존 소스는 건드리지 않습니다.</p>
 */
@WebServlet(name = "AptServlet", urlPatterns = {"/apt", "/apt/*"})
public class AptServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AptService aptService = new AptService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String pathInfo = req.getPathInfo();

        // /apt/{id} → 상세
        if (pathInfo != null && pathInfo.length() > 1) {
            long id = 0L;
            try {
                id = Long.parseLong(pathInfo.substring(1).replaceAll("[^0-9]", ""));
            } catch (NumberFormatException ignore) {
                id = 0L;
            }
            if (id <= 0) {
                notFound(req, resp);
                return;
            }
            Map<String, Object> data = aptService.detailData(id);
            if (data == null) {
                notFound(req, resp);
                return;
            }
            AptComplex complex = (AptComplex) data.get("complex");
            req.setAttribute("pageTitle", complex.getComplexName() + " 시세");
            req.setAttribute("pageDescription", complex.getComplexName() + " "
                    + complex.getRegionText() + " 아파트 매매·전세 실거래 동향과 분석.");
            req.setAttribute("data", data);
            render(req, resp, "apt/detail");
            return;
        }

        // /apt → 목록
        String sigungu = WebUtil.str(req, "sigungu", "");
        Map<String, Object> data = aptService.listData(sigungu);

        String titleRegion = (String) data.get("sigungu");
        req.setAttribute("pageTitle", "시세 · " + titleRegion + " 아파트");
        req.setAttribute("pageDescription", "인천광역시 " + titleRegion
                + " 아파트 매매·전세 실거래 시세를 최신 거래순으로 확인하고 단지별 분석을 볼 수 있습니다.");
        req.setAttribute("data", data);
        render(req, resp, "apt/index");
    }
}
