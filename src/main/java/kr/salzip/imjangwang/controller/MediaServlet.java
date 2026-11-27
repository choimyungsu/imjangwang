package kr.salzip.imjangwang.controller;

import kr.salzip.imjangwang.service.FileStorageService;
import kr.salzip.imjangwang.util.AppConfig;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.file.Files;

/**
 * 업로드 파일 서빙. 웹루트 밖에 저장된 파일을 안전하게 내보냅니다.
 * URL: /media/{yyyy}/{MM}/{file}
 *
 * <p>Range 요청(PDF 뷰어 대응)과 캐시 헤더를 지원합니다.</p>
 *
 * <p><b>Servlet 3.0 호환</b>: {@code setContentLengthLong(long)} 은 Servlet 3.1 API 이므로
 * 사용하지 않고, int 범위를 넘는 파일은 Content-Length 를 생략한 채 청크 전송합니다
 * (HTTP/1.1 에서는 연결 종료 또는 chunked 로 정상 처리됩니다).</p>
 */
@WebServlet(name = "MediaServlet", urlPatterns = {"/media/*"})
public class MediaServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final FileStorageService storage = new FileStorageService();

    /**
     * Servlet 3.0 호환 Content-Length 설정.
     * int 범위를 넘으면 헤더를 생략하고 false 를 반환합니다.
     */
    private static boolean setLength(HttpServletResponse resp, long length) {
        if (length < 0) {
            return false;
        }
        if (length > Integer.MAX_VALUE) {
            return false; // 2GB 초과: Content-Length 생략 (chunked/stream)
        }
        resp.setContentLength((int) length);
        return true;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String relative = pathInfo.substring(1);
        File file = storage.resolve(relative);
        if (file == null || !file.isFile()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String contentType = storage.detectContentType(file.getName());
        resp.setContentType(contentType);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Cache-Control", "public, max-age=2592000");

        // PDF 는 inline 표시, 그 외 다운로드 강제하지 않음
        if (!"application/pdf".equals(contentType)) {
            resp.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
        }

        long length = file.length();
        String range = req.getHeader("Range");
        if (range != null && range.startsWith("bytes=") && length > 0) {
            serveRange(resp, file, length, range);
            return;
        }

        setLength(resp, length);
        try (OutputStream out = resp.getOutputStream()) {
            Files.copy(file.toPath(), out);
        }
    }

    private void serveRange(HttpServletResponse resp, File file, long length, String range) throws IOException {
        String spec = range.substring("bytes=".length());
        String[] parts = spec.split("-", 2);
        long start;
        long end;
        try {
            start = parts[0].isEmpty() ? 0 : Long.parseLong(parts[0].trim());
            end = (parts.length < 2 || parts[1].isEmpty()) ? length - 1 : Long.parseLong(parts[1].trim());
        } catch (NumberFormatException e) {
            resp.setHeader("Content-Range", "bytes */" + length);
            resp.sendError(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
            return;
        }
        if (start < 0 || end >= length || start > end) {
            resp.setHeader("Content-Range", "bytes */" + length);
            resp.sendError(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
            return;
        }
        long contentLength = end - start + 1;
        resp.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
        resp.setHeader("Accept-Ranges", "bytes");
        resp.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + length);
        setLength(resp, contentLength);
        try (RandomAccessFile raf = new RandomAccessFile(file, "r");
             OutputStream out = resp.getOutputStream()) {
            raf.seek(start);
            byte[] buffer = new byte[8192];
            long remaining = contentLength;
            while (remaining > 0) {
                int read = raf.read(buffer, 0, (int) Math.min(buffer.length, remaining));
                if (read < 0) {
                    break;
                }
                out.write(buffer, 0, read);
                remaining -= read;
            }
        }
    }

    @Override
    protected void doHead(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        File file = storage.resolve(pathInfo.substring(1));
        if (file == null || !file.isFile()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        resp.setContentType(storage.detectContentType(file.getName()));
        setLength(resp, file.length());
        resp.setHeader("Accept-Ranges", "bytes");
    }
}
