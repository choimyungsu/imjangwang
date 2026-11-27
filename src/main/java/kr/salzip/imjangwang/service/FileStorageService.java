package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.ContentFileDao;
import kr.salzip.imjangwang.model.ContentFile;
import kr.salzip.imjangwang.util.AppConfig;
import kr.salzip.imjangwang.util.MultipartUtil;

import javax.servlet.http.Part;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

/**
 * 업로드 파일 저장소.
 *
 * <p>저장 위치 우선순위</p>
 * <ol>
 *   <li>설정 upload.base.dir (절대경로, 웹루트 밖 권장)</li>
 *   <li>시스템 프로퍼티 catalina.base + /imjangwang-upload</li>
 *   <li>웹애플리케이션 /upload (개발용 최후 수단)</li>
 * </ol>
 * <p>DB 에는 상대경로(예: 2026/11/uuid.jpg)만 저장하고 실제 경로는 여기서 계산합니다.</p>
 */
public class FileStorageService {

    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy/MM");

    private final ContentFileDao fileDao = new ContentFileDao();

    /** 실제 저장 루트 디렉터리. */
    public File baseDir() throws IOException {
        String configured = AppConfig.uploadBaseDir();
        File dir;
        if (configured != null && !configured.isEmpty()) {
            dir = new File(configured);
        } else {
            String catalinaBase = System.getProperty("catalina.base");
            if (catalinaBase != null && !catalinaBase.isEmpty()) {
                dir = new File(catalinaBase, "imjangwang-upload");
            } else {
                String real = System.getProperty("imjangwang.upload.dir");
                dir = real != null ? new File(real) : new File(System.getProperty("java.io.tmpdir"), "imjangwang-upload");
            }
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("업로드 디렉터리를 만들 수 없습니다: " + dir.getAbsolutePath());
        }
        return dir;
    }

    public static boolean allowedExtension(String filename) {
        if (filename == null) {
            return false;
        }
        int i = filename.lastIndexOf('.');
        if (i < 0) {
            return false;
        }
        String ext = filename.substring(i + 1).toLowerCase(Locale.ROOT);
        String[] allowed = AppConfig.allowedExtensions();
        return Arrays.asList(allowed).contains(ext);
    }

    /**
     * Part 를 저장하고 DB 레코드를 만듭니다 (content_id = 0 임시).
     *
     * @return 저장된 ContentFile (fileId 채워짐)
     */
    public ContentFile store(Part part) throws IOException {
        // Servlet 3.1 의 Part.getSubmittedFileName() 대신 자체 파서 사용 (Servlet 3.0 호환)
        String submitted = MultipartUtil.getSubmittedFileName(part);
        if (submitted == null || submitted.trim().isEmpty()) {
            return null;
        }
        // 브라우저별 전체경로 제거
        String original = MultipartUtil.stripPath(submitted);
        if (!allowedExtension(original)) {
            throw new IOException("허용되지 않는 파일 형식입니다: " + original);
        }
        if (part.getSize() > AppConfig.uploadMaxSize()) {
            throw new IOException("파일 용량이 너무 큽니다 (최대 "
                    + (AppConfig.uploadMaxSize() / (1024 * 1024)) + "MB): " + original);
        }

        String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String subDir = LocalDate.now().format(YM);
        String stored = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        File root = baseDir();
        File targetDir = new File(root, subDir);
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw new IOException("하위 디렉터리 생성 실패: " + targetDir.getAbsolutePath());
        }
        File target = new File(targetDir, stored);
        try (InputStream in = part.getInputStream()) {
            Path tmp = Files.createTempFile(targetDir.toPath(), "upload-", ".tmp");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        String mime = part.getContentType();
        String relative = subDir + "/" + stored;

        ContentFile cf = new ContentFile();
        cf.setContentId(0L);
        cf.setOriginalName(original);
        cf.setStoredName(stored);
        cf.setFilePath(relative);
        cf.setMimeType(mime);
        cf.setFileSize(target.length());
        cf.setFileType((mime != null && mime.toLowerCase(Locale.ROOT).startsWith("image/")) ? "IMAGE" : "DOCUMENT");
        cf.setSortOrder(0);

        long id = fileDao.insert(cf);
        cf.setFileId(id);
        return cf;
    }

    /** 등록된 상대경로를 실제 파일로 해석 (path traversal 방지). */
    public File resolve(String relativePath) throws IOException {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            return null;
        }
        String rel = relativePath.replace('\\', '/');
        if (rel.contains("..")) {
            return null;
        }
        File root = baseDir();
        File f = new File(root, rel);
        String canonicalRoot = root.getCanonicalPath();
        String canonicalFile = f.getCanonicalPath();
        if (!canonicalFile.startsWith(canonicalRoot)) {
            return null;
        }
        return f.exists() ? f : null;
    }

    public void deletePhysical(String relativePath) {
        try {
            File f = resolve(relativePath);
            if (f != null && f.isFile()) {
                //noinspection ResultUnused
                f.delete();
            }
        } catch (IOException ignore) {
            // 파일이 없어도 무시
        }
    }

    public String detectContentType(String filename) {
        String n = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        if (n.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (n.endsWith(".png")) {
            return "image/png";
        }
        if (n.endsWith(".gif")) {
            return "image/gif";
        }
        if (n.endsWith(".webp")) {
            return "image/webp";
        }
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return "application/octet-stream";
    }
}
