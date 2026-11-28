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

    /**
     * 실제 저장 루트 디렉터리. 없으면 만들고, 만들 수 없으면 <b>사유를 담아</b> 예외를 던집니다.
     */
    public File baseDir() throws IOException {
        File dir = configuredDir();
        ensureUsable(dir);
        return dir;
    }

    /** 화면 표시용 경로 (예외를 던지지 않음). */
    public String describeBaseDir() {
        return configuredDir().getAbsolutePath();
    }

    /** 업로드 가능한 상태인지 미리 확인합니다 (업로드 요청 처리 전 사전 점검). */
    public void ensureWritable() throws IOException {
        ensureUsable(configuredDir());
    }

    /**
     * 설정된 업로드 경로를 계산합니다.
     * <ol>
     *   <li>upload.base.dir</li>
     *   <li>$CATALINA_BASE/imjangwang-upload</li>
     *   <li>java.io.tmpdir/imjangwang-upload</li>
     * </ol>
     */
    private File configuredDir() {
        String configured = AppConfig.uploadBaseDir();
        if (configured != null && !configured.isEmpty()) {
            return new File(configured);
        }
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isEmpty()) {
            return new File(catalinaBase, "imjangwang-upload");
        }
        String real = System.getProperty("imjangwang.upload.dir");
        return real != null ? new File(real)
                : new File(System.getProperty("java.io.tmpdir"), "imjangwang-upload");
    }

    /**
     * 디렉터리를 사용 가능한 상태로 만듭니다.
     * 실패하면 <b>무엇이 문제인지</b>를 한 줄에 담아 예외를 던집니다
     * (권한 없음 / 상위 폴더 없음 / 경로가 파일임 / 오타).
     */
    private void ensureUsable(File dir) throws IOException {
        if (dir.exists()) {
            if (!dir.isDirectory()) {
                throw new IOException("업로드 경로가 폴더가 아니라 파일입니다: " + dir.getAbsolutePath()
                        + " · upload.base.dir 값을 확인하세요.");
            }
            if (!dir.canWrite()) {
                throw new IOException("업로드 폴더에 쓰기 권한이 없습니다: " + dir.getAbsolutePath()
                        + " · 톰캣 실행 계정에 쓰기 권한을 주세요 (예: chmod 755).");
            }
            return;
        }
        if (dir.mkdirs()) {
            return;
        }
        throw new IOException(buildCreateFailure(dir));
    }

    private String buildCreateFailure(File dir) {
        StringBuilder sb = new StringBuilder();
        sb.append("업로드 디렉터리를 만들 수 없습니다: ").append(dir.getAbsolutePath());

        File parent = dir.getParentFile();
        File existing = parent;
        while (existing != null && !existing.exists()) {
            existing = existing.getParentFile();
        }
        if (parent != null && !parent.exists()) {
            sb.append(" · 상위 폴더가 없습니다: ").append(parent.getAbsolutePath());
        }
        if (existing == null) {
            sb.append(" · 경로가 최상위부터 존재하지 않습니다(오타 가능성).");
        } else {
            sb.append(" · 만들 수 있는 가장 가까운 기존 폴더: ").append(existing.getAbsolutePath());
            sb.append(existing.canWrite() ? " (쓰기 가능)" : " (쓰기 권한 없음)");
        }
        sb.append(" · upload.base.dir 을 비우면 ").append(defaultDirHint())
                .append(" 를 자동으로 사용합니다.");
        return sb.toString();
    }

    private String defaultDirHint() {
        String catalinaBase = System.getProperty("catalina.base");
        return (catalinaBase != null && !catalinaBase.isEmpty())
                ? catalinaBase + "/imjangwang-upload"
                : "$CATALINA_BASE/imjangwang-upload";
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

    /**
     * 등록된 상대경로를 실제 파일로 해석 (path traversal 방지).
     *
     * <p>읽기 전용 경로이므로 <b>디렉터리를 만들지 않습니다</b>. 업로드 폴더가
     * 없거나 만들 수 없는 상태여도 예외를 던지지 않고 null 을 돌려주어
     * 이미지 요청이 500 이 아니라 404 로 처리되게 합니다.</p>
     */
    public File resolve(String relativePath) {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            return null;
        }
        String rel = relativePath.replace('\\', '/');
        if (rel.contains("..")) {
            return null;
        }
        try {
            File root = configuredDir();
            File f = new File(root, rel);
            String canonicalRoot = root.getCanonicalPath();
            String canonicalFile = f.getCanonicalPath();
            if (!canonicalFile.startsWith(canonicalRoot)) {
                return null;
            }
            return f.isFile() ? f : null;
        } catch (IOException e) {
            return null;
        }
    }

    public void deletePhysical(String relativePath) {
        File f = resolve(relativePath);
        if (f != null && f.isFile()) {
            //noinspection ResultUnused
            f.delete();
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
