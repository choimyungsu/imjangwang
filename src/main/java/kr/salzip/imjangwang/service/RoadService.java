package kr.salzip.imjangwang.service;

import kr.salzip.imjangwang.dao.RoadDao;
import kr.salzip.imjangwang.model.Road;
import kr.salzip.imjangwang.model.RoadPhoto;
import kr.salzip.imjangwang.model.RoadPoint;
import kr.salzip.imjangwang.model.RoadSite;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 도로(공사 노선) 서비스 — 검증과 JSON 생성을 담당합니다.
 *
 * <p>전철노선({@link MetroService})과 같은 컨셉입니다.</p>
 */
public class RoadService {

    private static final Pattern CODE_PATTERN = Pattern.compile("^[a-z0-9][a-z0-9-]{1,58}[a-z0-9]$");
    private static final Pattern COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    /** 한 도로의 최대 선형 점 수. */
    public static final int MAX_POINTS = 400;
    /** 한 지점의 최대 사진 장수. */
    public static final int MAX_PHOTOS_PER_SITE = 60;

    private final RoadDao dao = new RoadDao();

    // ------------------------------------------------------------------
    //  조회
    // ------------------------------------------------------------------

    /** 공개 도로 목록. */
    public List<Road> publicRoads() {
        return dao.findAll(true);
    }

    /** 관리자 도로 목록 (비공개 포함). */
    public List<Road> adminRoads() {
        return dao.findAll(false);
    }

    /** 공개 상세. 비공개·삭제면 null. */
    public Road findPublic(long roadId) {
        return dao.findById(roadId, true);
    }

    /** 관리자 상세 (비공개 포함). */
    public Road findById(long roadId) {
        return dao.findById(roadId, false);
    }

    /** 코드로 공개 상세 조회. */
    public Road findPublicByCode(String code) {
        return dao.findByCode(code, true);
    }

    public boolean isCodeTaken(String code, long excludeId) {
        return dao.isCodeTaken(code, excludeId);
    }

    public int countAll() {
        return dao.countAll();
    }

    /** 다음 정렬 순서. */
    public int nextSortOrder() {
        return dao.maxSortOrder() + 10;
    }

    // ------------------------------------------------------------------
    //  저장
    // ------------------------------------------------------------------

    /**
     * 도로를 저장합니다 (신규/수정).
     *
     * <p>메타(도로명·공사기간·접속도로)만 저장하고, 선형·지점·사진은
     * 건드리지 않습니다. 선형은 {@link #savePoints(long, List)} 로 따로 저장합니다.</p>
     *
     * @return 저장된 road_id
     */
    public long save(Road road) {
        normalize(road);
        return dao.save(road);
    }

    /** 소프트 삭제. */
    public void delete(long roadId) {
        if (roadId <= 0L) {
            throw new IllegalArgumentException("도로를 지정하세요.");
        }
        dao.softDelete(roadId);
    }

    /**
     * 검증 + 기본값 채우기.
     *
     * <p>지도에서 바로 만들 때는 코드·짧은이름이 비어 있을 수 있으므로
     * 자동으로 만들어 줍니다.</p>
     */
    private void normalize(Road road) {
        String code = trim(road.getRoadCode()).toLowerCase();
        if (code.isEmpty()) {
            code = slugify(road.getRoadName());
        }
        if (!CODE_PATTERN.matcher(code).matches()) {
            code = slugify(code);
        }
        road.setRoadCode(code);

        String name = trim(road.getRoadName());
        if (name.isEmpty()) {
            throw new IllegalArgumentException("도로명을 입력하세요.");
        }
        road.setRoadName(name);

        String shortName = trim(road.getShortName());
        if (shortName.isEmpty()) {
            shortName = name.length() > 20 ? name.substring(0, 20) : name;
        }
        road.setShortName(shortName);

        String color = trim(road.getColor());
        if (color.isEmpty()) {
            color = "#1D4ED8";
        }
        if (!COLOR_PATTERN.matcher(color).matches()) {
            throw new IllegalArgumentException("도로 색은 #RRGGBB 형식으로 입력하세요. (예: #1D4ED8)");
        }
        road.setColor(color.toUpperCase());

        String colorDark = trim(road.getColorDark());
        if (!colorDark.isEmpty() && !COLOR_PATTERN.matcher(colorDark).matches()) {
            throw new IllegalArgumentException("진한 색은 #RRGGBB 형식으로 입력하세요.");
        }
        road.setColorDark(colorDark.isEmpty() ? null : colorDark.toUpperCase());

        // 공사기간: 시작 > 종료면 바꿔서 저장합니다 (사용자 실수 방지).
        LocalDate s = road.getWorkStart();
        LocalDate e = road.getWorkEnd();
        if (s != null && e != null && s.isAfter(e)) {
            road.setWorkStart(e);
            road.setWorkEnd(s);
        }

        if (trim(road.getDescription()).isEmpty()) {
            road.setDescription(null);
        }
        if (trim(road.getConnectRoad()).isEmpty()) {
            road.setConnectRoad(null);
        }
        if (trim(road.getContractor()).isEmpty()) {
            road.setContractor(null);
        }
    }

    // ------------------------------------------------------------------
    //  선형 좌표 (지도에서 그린 선)
    // ------------------------------------------------------------------

    /**
     * 지도에서 그린 선형 좌표를 저장합니다.
     *
     * <p>기존 좌표는 통째로 교체됩니다. 지점(site)과 사진은 그대로 남습니다.</p>
     *
     * @param roadId 도로 ID
     * @param points 위경도 배열 목록 ([lat, lng] 형태)
     * @return 저장된 점 개수
     */
    public int savePoints(long roadId, List<double[]> points) {
        if (roadId <= 0L) {
            throw new IllegalArgumentException("도로를 지정하세요.");
        }
        if (dao.findById(roadId, false) == null) {
            throw new IllegalArgumentException("도로를 찾을 수 없습니다.");
        }

        List<RoadPoint> list = new ArrayList<RoadPoint>();
        if (points != null) {
            if (points.size() > MAX_POINTS) {
                throw new IllegalArgumentException("한 도로의 선형 점은 " + MAX_POINTS + "개까지 저장할 수 있습니다.");
            }
            for (double[] latlng : points) {
                if (latlng == null || latlng.length < 2) {
                    continue;
                }
                checkLatLng(latlng[0], latlng[1]);
                RoadPoint p = new RoadPoint();
                p.setRoadId(roadId);
                p.setLat(round6(latlng[0]));
                p.setLng(round6(latlng[1]));
                list.add(p);
            }
        }

        dao.replacePoints(roadId, list);
        return list.size();
    }

    // ------------------------------------------------------------------
    //  사진 매핑 지점
    // ------------------------------------------------------------------

    /**
     * 지점을 추가합니다.
     *
     * <p>{@code roadId <= 0} 이면 <b>도로에 속하지 않는 독립 지점</b>으로 저장합니다.
     * 독립 지점에도 도로 지점과 똑같이 사진을 올릴 수 있습니다.</p>
     *
     * @return 추가된 지점 (siteId 채워짐)
     */
    public RoadSite addSite(long roadId, String name, double lat, double lng,
                            String address, String connectRoad) {
        if (roadId > 0L && dao.findById(roadId, false) == null) {
            throw new IllegalArgumentException("도로를 찾을 수 없습니다.");
        }
        if (roadId < 0L) {
            roadId = 0L;   /* 0 = 독립 지점 */
        }
        checkLatLng(lat, lng);

        String n = trim(name);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("지점 이름을 입력하세요.");
        }

        RoadSite s = new RoadSite();
        s.setRoadId(roadId);
        s.setSiteCode(dao.nextSiteCode(roadId));
        s.setSiteName(n);
        s.setLat(round6(lat));
        s.setLng(round6(lng));
        s.setAddress(trim(address));
        s.setConnectRoad(trim(connectRoad));
        s.setSortOrder(dao.nextSiteSort(roadId));

        long id = dao.insertSite(s);
        s.setSiteId(id);
        return s;
    }

    /** 도로에 속하지 않는 독립 지점 목록 (사진 포함). */
    public List<RoadSite> standaloneSites() {
        List<RoadSite> sites = dao.findStandaloneSites();
        for (RoadSite s : sites) {
            s.setPhotos(dao.findPhotosBySite(s.getSiteId()));
        }
        return sites;
    }

    /** 지점 정보를 수정합니다 (이름·위치·설명). */
    public void updateSite(long siteId, String name, double lat, double lng,
                           String address, String connectRoad) {
        RoadSite s = dao.findSite(siteId);
        if (s == null) {
            throw new IllegalArgumentException("지점을 찾을 수 없습니다.");
        }
        String n = trim(name);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("지점 이름을 입력하세요.");
        }
        checkLatLng(lat, lng);

        s.setSiteName(n);
        s.setLat(round6(lat));
        s.setLng(round6(lng));
        s.setAddress(trim(address));
        s.setConnectRoad(trim(connectRoad));
        dao.updateSite(s);
    }

    /** 지점을 삭제합니다 (사진 행도 CASCADE). */
    public void deleteSite(long siteId) {
        if (siteId <= 0L) {
            throw new IllegalArgumentException("지점을 지정하세요.");
        }
        dao.deleteSite(siteId);
    }

    public RoadSite findSite(long siteId) {
        return dao.findSite(siteId);
    }

    /** 지점의 사진 목록. */
    public List<RoadPhoto> sitePhotos(long siteId) {
        return dao.findPhotosBySite(siteId);
    }

    // ------------------------------------------------------------------
    //  사진
    // ------------------------------------------------------------------

    /**
     * 사진 1장을 등록합니다 (파일은 이미 저장된 상태).
     *
     * @param siteId      매핑 지점
     * @param periodLabel 기간대 (예: 2026-01)
     * @param takenAt     촬영일 (null 가능)
     * @param caption     설명
     * @param filePath    업로드 폴더 기준 상대경로
     * @param originalName 원본 파일명
     * @param mimeType    MIME
     * @param fileSize    바이트
     * @return 등록된 사진
     */
    public RoadPhoto addPhoto(long siteId, String periodLabel, LocalDate takenAt, String caption,
                              String filePath, String originalName, String mimeType, long fileSize) {
        RoadSite site = dao.findSite(siteId);
        if (site == null) {
            throw new IllegalArgumentException("지점을 찾을 수 없습니다.");
        }
        if (dao.countPhotosBySite(siteId) >= MAX_PHOTOS_PER_SITE) {
            throw new IllegalArgumentException("한 지점에는 사진을 " + MAX_PHOTOS_PER_SITE + "장까지 저장할 수 있습니다.");
        }
        if (trim(filePath).isEmpty()) {
            throw new IllegalArgumentException("사진 파일이 없습니다.");
        }

        RoadPhoto p = new RoadPhoto();
        p.setRoadId(site.getRoadId());
        p.setSiteId(siteId);
        p.setPeriodLabel(normalizePeriod(periodLabel));
        p.setTakenAt(takenAt);
        p.setCaption(trim(caption));
        p.setFilePath(filePath.trim());
        p.setOriginalName(trim(originalName));
        p.setMimeType(mimeType);
        p.setFileSize(fileSize);
        p.setSortOrder(dao.nextPhotoSort(siteId));

        long id = dao.insertPhoto(p);
        p.setPhotoId(id);
        return p;
    }

    /** 사진 설명·기간대를 수정합니다. */
    public void updatePhoto(long photoId, String periodLabel, LocalDate takenAt, String caption) {
        RoadPhoto p = dao.findPhoto(photoId);
        if (p == null) {
            throw new IllegalArgumentException("사진을 찾을 수 없습니다.");
        }
        p.setPeriodLabel(normalizePeriod(periodLabel));
        p.setTakenAt(takenAt);
        p.setCaption(trim(caption));
        dao.updatePhoto(p);
    }

    public RoadPhoto findPhoto(long photoId) {
        return dao.findPhoto(photoId);
    }

    /** 사진 행을 삭제합니다. 지운 파일의 상대경로를 돌려줍니다 (없으면 null). */
    public String deletePhoto(long photoId) {
        RoadPhoto p = dao.findPhoto(photoId);
        if (p == null) {
            return null;
        }
        dao.deletePhoto(photoId);
        return p.getFilePath();
    }

    /**
     * 기간대 문자열을 정리합니다.
     *
     * <p>비어 있으면 "미분류". 너무 길면 40자로 자릅니다(스키마 길이).</p>
     */
    private static String normalizePeriod(String raw) {
        String s = trim(raw);
        if (s.isEmpty()) {
            return "미분류";
        }
        return s.length() > 40 ? s.substring(0, 40) : s;
    }

    // ------------------------------------------------------------------
    //  JSON (지도 화면 · 공개 API)
    // ------------------------------------------------------------------

    /**
     * 지도 화면용 JSON.
     *
     * @param roads 도로 목록 (상세까지 채워진 상태)
     * @param withIds 관리자용이면 true (지점·사진 식별자 포함)
     */
    public String toJson(List<Road> roads, boolean withIds) {
        StringBuilder sb = new StringBuilder(1024);
        sb.append("{\"roads\":[");

        long centerLat = 0L;
        long centerLng = 0L;
        int pointTotal = 0;

        for (int i = 0; i < roads.size(); i++) {
            Road r = roads.get(i);
            if (i > 0) {
                sb.append(',');
            }
            appendRoad(sb, r, withIds);

            for (RoadPoint p : r.getPoints()) {
                centerLat += Math.round(p.getLat() * 1000000d);
                centerLng += Math.round(p.getLng() * 1000000d);
                pointTotal++;
            }
        }

        sb.append("],\"total\":").append(roads.size());

        /* 도로에 속하지 않는 독립 지점 — 최상위 "sites" 로 함께 내려줍니다.
         * (도로 선택과 무관하게 지도에 표시하고, 사진도 똑같이 붙습니다) */
        List<RoadSite> standalone = standaloneSites();
        for (RoadSite s : standalone) {
            centerLat += Math.round(s.getLat() * 1000000d);
            centerLng += Math.round(s.getLng() * 1000000d);
            pointTotal++;
        }
        sb.append(",\"sites\":[");
        for (int i = 0; i < standalone.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendSite(sb, standalone.get(i), withIds);
        }
        sb.append(']');

        if (pointTotal > 0) {
            sb.append(",\"center\":{\"lat\":")
              .append(num(centerLat / (double) pointTotal / 1000000d))
              .append(",\"lng\":")
              .append(num(centerLng / (double) pointTotal / 1000000d))
              .append('}');
        }
        sb.append('}');
        return sb.toString();
    }

    /** 공개 JSON (사진 포함, 식별자 제외). */
    public String publicJson() {
        List<Road> roads = new ArrayList<Road>();
        // 목록이 아니라 상세(선형·지점·사진 포함)로 다시 읽습니다.
        for (Road stub : dao.findAll(true)) {
            Road full = dao.findById(stub.getRoadId(), true);
            if (full != null) {
                roads.add(full);
            }
        }
        return toJson(roads, false);
    }

    /** 관리자 JSON (식별자 포함). */
    public String adminJson() {
        List<Road> roads = new ArrayList<Road>();
        for (Road stub : dao.findAll(false)) {
            Road full = dao.findById(stub.getRoadId(), false);
            if (full != null) {
                roads.add(full);
            }
        }
        return toJson(roads, true);
    }

    private void appendRoad(StringBuilder sb, Road r, boolean withIds) {
        sb.append('{');
        if (withIds) {
            sb.append("\"roadId\":").append(r.getRoadId()).append(',');
        }
        field(sb, "code", r.getRoadCode()).append(',');
        field(sb, "name", r.getRoadName()).append(',');
        field(sb, "shortName", r.getShortNameOrName()).append(',');
        field(sb, "color", r.getColor()).append(',');
        field(sb, "colorDark", r.getColorDark()).append(',');
        field(sb, "description", r.getDescription()).append(',');
        field(sb, "workPeriod", r.getWorkPeriodText()).append(',');
        field(sb, "connectRoad", r.getConnectRoad()).append(',');
        field(sb, "contractor", r.getContractor()).append(',');
        field(sb, "workStart", r.getWorkStart() == null ? "" : r.getWorkStart().toString()).append(',');
        field(sb, "workEnd", r.getWorkEnd() == null ? "" : r.getWorkEnd().toString()).append(',');

        // 선형 좌표 — [[lat,lng], ...]
        sb.append("\"path\":[");
        List<RoadPoint> pts = r.getPoints();
        for (int i = 0; i < pts.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('[').append(num(pts.get(i).getLat())).append(',')
              .append(num(pts.get(i).getLng())).append(']');
        }
        sb.append("],");

        // 지점 + 사진
        sb.append("\"sites\":[");
        List<RoadSite> sites = r.getSites();
        for (int i = 0; i < sites.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendSite(sb, sites.get(i), withIds);
        }
        sb.append("]}");
    }

    private void appendSite(StringBuilder sb, RoadSite s, boolean withIds) {
        sb.append('{');
        if (withIds) {
            sb.append("\"siteId\":").append(s.getSiteId()).append(',');
        }
        field(sb, "code", s.getSiteCode()).append(',');
        field(sb, "name", s.getSiteName()).append(',');
        sb.append("\"lat\":").append(num(s.getLat())).append(',');
        sb.append("\"lng\":").append(num(s.getLng())).append(',');
        field(sb, "address", s.getAddress()).append(',');
        field(sb, "connectRoad", s.getConnectRoad()).append(',');

        sb.append("\"photos\":[");
        List<RoadPhoto> photos = s.getPhotos();
        for (int i = 0; i < photos.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            appendPhoto(sb, photos.get(i), withIds);
        }
        sb.append("]}");
    }

    private void appendPhoto(StringBuilder sb, RoadPhoto p, boolean withIds) {
        sb.append('{');
        if (withIds) {
            sb.append("\"photoId\":").append(p.getPhotoId()).append(',');
        }
        field(sb, "period", p.getPeriodLabel()).append(',');
        field(sb, "takenAt", p.getTakenAtText()).append(',');
        field(sb, "caption", p.getCaption()).append(',');
        field(sb, "url", p.getUrl()).append(',');
        field(sb, "originalName", p.getOriginalName()).append(',');
        sb.append("\"size\":").append(p.getFileSize());
        sb.append('}');
    }

    // ------------------------------------------------------------------
    //  헬퍼
    // ------------------------------------------------------------------

    private static StringBuilder field(StringBuilder sb, String name, String value) {
        sb.append('"').append(name).append("\":\"").append(esc(value)).append('"');
        return sb;
    }

    /** JSON 문자열 이스케이프. */
    public static String esc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 8);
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
                case '&': sb.append("\\u0026"); break;
                case '\u2028': sb.append("\\u2028"); break;
                case '\u2029': sb.append("\\u2029"); break;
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

    private static String num(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15) {
            return String.valueOf((long) v);
        }
        return String.valueOf(v);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** 위경도 범위 검사. */
    private static void checkLatLng(double lat, double lng) {
        if (Double.isNaN(lat) || Double.isNaN(lng) || Double.isInfinite(lat) || Double.isInfinite(lng)) {
            throw new IllegalArgumentException("좌표가 올바르지 않습니다.");
        }
        if (lat < -90d || lat > 90d) {
            throw new IllegalArgumentException("위도 범위를 벗어났습니다. (-90 ~ 90)");
        }
        if (lng < -180d || lng > 180d) {
            throw new IllegalArgumentException("경도 범위를 벗어났습니다. (-180 ~ 180)");
        }
    }

    /** 소수점 6자리 반올림 (DB DECIMAL(9,6)). */
    private static double round6(double v) {
        return Math.round(v * 1000000d) / 1000000d;
    }

    /**
     * 도로명에서 URL 코드를 만듭니다.
     * 한글은 그대로 쓸 수 없으므로 {@code road-<타임스탬프>} 로 대체합니다.
     */
    public static String slugify(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String lower = raw.toLowerCase();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                sb.append(c);
            } else if (c == ' ' || c == '_' || c == '-') {
                if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '-') {
                    sb.append('-');
                }
            }
        }
        String s = sb.toString();
        while (s.startsWith("-")) {
            s = s.substring(1);
        }
        while (s.endsWith("-")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.length() < 3) {
            s = "road-" + (System.currentTimeMillis() % 100000000L);
        }
        if (s.length() > 60) {
            s = s.substring(0, 60);
        }
        return s;
    }
}
