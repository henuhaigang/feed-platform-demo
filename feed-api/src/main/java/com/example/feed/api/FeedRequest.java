package com.example.feed.api;

import java.io.Serializable;

public class FeedRequest implements Serializable {
    private static final long serialVersionUID = 1L;
    private String userId;
    private String cursor;
    private int pageSize;
    private String traceId;

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getCursor() { return cursor; }
    public void setCursor(String cursor) { this.cursor = cursor; }
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
}
