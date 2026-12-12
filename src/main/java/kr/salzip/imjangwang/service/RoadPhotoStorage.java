package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.util.AppConfig;
import kr.salzip.imjangwang.util.MultipartUtil;

import javax.servlet.http.Part;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/**
 * 도로 사진 전용 파일 저장소.
 *
 * <p>기존 {@link FileStorageService} 는 콘텐츠 첨부용이라
 * {@code iw_content_file} 에 행을 만듭니다. 도로 사진은 그 테이블과 무관하므로
 * <b>파일만 저장</b>하고 경로 정보를 돌려줍니다. 업로드 폴더·확장자·용량 정책은
 * {@link FileStorageService} 와 동일한 설정을 그대로 따릅니다.</p>
 *
 * <p>저장 위치: {@code <upload.base.dir>/road/yyyy/MM/uuid.jpg}</p>
 */
public class RoadPhotoStorage {

    private static final DateTimeFormatter YM = DateTimeFormatter.ofPattern("yyyy/MM");

    private final FileStorageService base = new FileStorageService();

    /** 저장 결과 (DB 기록은 호출한 쪽이 합니다). */
    public static class Stored {
        public String relativePath;   // road/2026/12/abc.jpg
        public String originalName;
        public String mimeType;
        public long size;

        public String getRelativePath() {
            return relativePath;
        }
    }

    /**
     * 업로드된 사진 1장을 저장합니다.
     *
     * @param part multipart 파일 파트
     * @return 저장 결과, 파일 파트가 아니면 null
     * @throws IOException 형식·용량·경로 문제
     */
    public Stored storePhoto(Part part) throws IOException {
        String submitted = MultipartUtil.getSubmittedFileName(part);
        if (submitted == null || submitted.trim().isEmpty()) {
            return null;
        }
        String original = MultipartUtil.stripPath(submitted);
        if (!FileStorageService.allowedExtension(original)) {
            throw new IOException("허용되지 않는 파일 형식입니다: " + original);
        }
        String mime = part.getContentType();
        boolean image = mime != null && mime.toLowerCase(Locale.ROOT).startsWith("image/");
        if (!image) {
            throw new IOException("사진 파일(jpg·png·gif·webp)만 업로드할 수 있습니다: " + original);
        }
        if (part.getSize() > AppConfig.uploadMaxSize()) {
            throw new IOException("파일 용량이 너무 큽니다 (최대 "
                    + (AppConfig.uploadMaxSize() / (1024 * 1024)) + "MB): " + original);
        }

        String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        String subDir = "road/" + LocalDate.now().format(YM);
        String stored = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        // baseDir() 는 폴더가 없으면 만들고, 권한 문제면 사유를 담아 예외를 던집니다.
        File root = base.baseDir();
        File targetDir = new File(root, subDir);
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw new IOException("사진 폴더를 만들 수 없습니다: " + targetDir.getAbsolutePath());
        }
        File target = new File(targetDir, stored);
        try (InputStream in = part.getInputStream()) {
            Path tmp = Files.createTempFile(targetDir.toPath(), "upload-", ".tmp");
            Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
            Files.move(tmp, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }

        Stored s = new Stored();
        s.relativePath = subDir + "/" + stored;
        s.originalName = original;
        s.mimeType = mime;
        s.size = target.length();
        return s;
    }

    /** 실제 파일 삭제 (없으면 무시). */
    public void delete(String relativePath) {
        base.deletePhysical(relativePath);
    }
}
