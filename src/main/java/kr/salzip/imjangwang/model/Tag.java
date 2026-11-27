package kr.salzip.imjangwang.model;

import java.io.Serializable;

/**
 * 검색 태그.
 */
public class Tag implements Serializable {

    private static final long serialVersionUID = 1L;

    private long tagId;
    private String tagName;
    private int useCount;

    public long getTagId() {
        return tagId;
    }

    public void setTagId(long tagId) {
        this.tagId = tagId;
    }

    public String getTagName() {
        return tagName;
    }

    public void setTagName(String tagName) {
        this.tagName = tagName;
    }

    public int getUseCount() {
        return useCount;
    }

    public void setUseCount(int useCount) {
        this.useCount = useCount;
    }
}
