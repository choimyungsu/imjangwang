package kr.salzip.imjangwang.util;

import java.util.List;

/**
 * 페이지네이션 계산 + HTML 렌더링.
 */
public class Pager {

    private final int page;
    private final int size;
    private final long total;
    private final int blockSize;

    public Pager(int page, int size, long total) {
        this(page, size, total, 5);
    }

    public Pager(int page, int size, long total, int blockSize) {
        this.size = size <= 0 ? 10 : Math.min(size, 100);
        this.total = Math.max(total, 0);
        this.blockSize = blockSize <= 0 ? 5 : blockSize;
        int max = Math.max(getTotalPages(), 1);
        this.page = Math.min(Math.max(page, 1), max);
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotal() {
        return total;
    }

    public int getOffset() {
        return (page - 1) * size;
    }

    public int getTotalPages() {
        return (int) Math.ceil((double) total / size);
    }

    public boolean isHasPrev() {
        return page > 1;
    }

    public boolean isHasNext() {
        return page < getTotalPages();
    }

    public int getStartPage() {
        int start = ((page - 1) / blockSize) * blockSize + 1;
        return Math.max(start, 1);
    }

    public int getEndPage() {
        return Math.min(getStartPage() + blockSize - 1, Math.max(getTotalPages(), 1));
    }

    public int getPrevPage() {
        return Math.max(page - 1, 1);
    }

    public int getNextPage() {
        return Math.min(page + 1, Math.max(getTotalPages(), 1));
    }

    /**
     * 페이지 링크 HTML. baseUrl 은 이미 "?" 또는 "&amp;" 로 끝나야 합니다.
     */
    public String html(String baseUrl) {
        if (getTotalPages() <= 1) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<nav class=\"pager\" aria-label=\"페이지 이동\">");
        if (isHasPrev()) {
            sb.append("<a class=\"pager-btn\" href=\"").append(baseUrl).append("page=1\" aria-label=\"처음\">&laquo;</a>");
            sb.append("<a class=\"pager-btn\" href=\"").append(baseUrl).append("page=").append(getPrevPage())
              .append("\" aria-label=\"이전\">이전</a>");
        }
        for (int i = getStartPage(); i <= getEndPage(); i++) {
            if (i == page) {
                sb.append("<span class=\"pager-btn is-current\" aria-current=\"page\">").append(i).append("</span>");
            } else {
                sb.append("<a class=\"pager-btn\" href=\"").append(baseUrl).append("page=").append(i).append("\">")
                  .append(i).append("</a>");
            }
        }
        if (isHasNext()) {
            sb.append("<a class=\"pager-btn\" href=\"").append(baseUrl).append("page=").append(getNextPage())
              .append("\" aria-label=\"다음\">다음</a>");
            sb.append("<a class=\"pager-btn\" href=\"").append(baseUrl).append("page=").append(getTotalPages())
              .append("\" aria-label=\"끝\">&raquo;</a>");
        }
        sb.append("</nav>");
        return sb.toString();
    }

    /** 목록 번호 (최신 글이 큰 번호). */
    public long rowNumber(int index) {
        return total - getOffset() - index;
    }

    public static <T> List<T> page(List<T> list) {
        return list;
    }
}
