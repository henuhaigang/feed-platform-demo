package com.example.feed.api;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class FeedResponse implements Serializable {
    private static final long serialVersionUID = 1L;
    private String bizType;
    private String traceId;
    private List<FeedItem> items = new ArrayList<FeedItem>();
    private String nextCursor;
    private boolean hasMore;
    private boolean degraded;
    private String degradedReason;

    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public List<FeedItem> getItems() { return items; }
    public void setItems(List<FeedItem> items) { this.items = items; }
    public String getNextCursor() { return nextCursor; }
    public void setNextCursor(String nextCursor) { this.nextCursor = nextCursor; }
    public boolean isHasMore() { return hasMore; }
    public void setHasMore(boolean hasMore) { this.hasMore = hasMore; }
    public boolean isDegraded() { return degraded; }
    public void setDegraded(boolean degraded) { this.degraded = degraded; }
    public String getDegradedReason() { return degradedReason; }
    public void setDegradedReason(String degradedReason) { this.degradedReason = degradedReason; }

    public static FeedResponse empty(String bizType, String traceId, String reason) {
        FeedResponse response = new FeedResponse();
        response.setBizType(bizType);
        response.setTraceId(traceId);
        response.setDegraded(true);
        response.setDegradedReason(reason);
        return response;
    }
}
