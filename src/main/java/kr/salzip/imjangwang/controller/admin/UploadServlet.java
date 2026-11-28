package kr.salzip.imjangwang.controller.admin;

import kr.salzip.imjangwang.model.ContentFile;
import kr.salzip.imjangwang.service.FileStorageService;
import kr.salzip.imjangwang.util.MultipartUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Collection;

/**
 * 파일 업로드 API (AJAX).
 * POST /admin/upload  (multipart/form-data, field: files)
 * 응답: JSON 배열 [{fileId, originalName, url, size, isImage, mimeType}]
 *
 * <p>업로드 시점에는 content_id = 0 으로 저장되고,
 * 콘텐츠 저장 시 fileIds 로 연결됩니다.</p>
 */
@WebServlet(name = "UploadServlet", urlPatterns = {"/admin/upload"})
@MultipartConfig(fileSizeThreshold = 1024 * 512, maxFileSize = 20L * 1024 * 1024,
        maxRequestSize = 60L * 1024 * 1024)
public class UploadServlet extends AdminBaseServlet {

    private static final long serialVersionUID = 1L;

    private final FileStorageService storage = new FileStorageService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json; charset=UTF-8");
        PrintWriter out = resp.getWriter();
        try {
            Collection<Part> parts = req.getParts();
            StringBuilder json = new StringBuilder("[");
            boolean first = true;
            for (Part part : parts) {
                // Servlet 3.1 의 getSubmittedFileName() 대신 자체 파서 사용 (Servlet 3.0 호환)
                if (MultipartUtil.getSubmittedFileName(part) == null) {
                    continue;
                }
                ContentFile cf = storage.store(part);
                if (cf == null) {
                    continue;
                }
                if (!first) {
                    json.append(',');
                }
                first = false;
                json.append('{');
                json.append("\"fileId\":").append(cf.getFileId()).append(',');
                json.append("\"originalName\":\"").append(js(cf.getOriginalName())).append("\",");
                // 컨텍스트 경로를 붙여야 WAR 파일명(salzip.war 등)과 무관하게 미리보기가 뜬다
                json.append("\"url\":\"").append(js(req.getContextPath() + cf.getUrl())).append("\",");
                json.append("\"path\":\"").append(js(cf.getUrl())).append("\",");
                json.append("\"size\":").append(cf.getFileSize()).append(',');
                json.append("\"sizeText\":\"").append(js(cf.getSizeText())).append("\",");
                json.append("\"isImage\":").append(cf.isImage()).append(',');
                json.append("\"mimeType\":\"").append(js(cf.getMimeType() == null ? "" : cf.getMimeType())).append("\"");
                json.append('}');
            }
            json.append(']');
            out.write(json.toString());
        } catch (IOException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.write("{\"error\":\"" + js(e.getMessage()) + "\"}");
        } catch (IllegalStateException e) {
            resp.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
            out.write("{\"error\":\"파일 용량이 허용치를 초과했습니다.\"}");
        }
    }

    /** JSON 문자열 이스케이프. */
    private String js(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '<': sb.append("\\u003c"); break;
                case '>': sb.append("\\u003e"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
