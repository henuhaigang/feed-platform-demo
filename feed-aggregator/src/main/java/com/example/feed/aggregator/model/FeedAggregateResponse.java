package com.example.feed.aggregator.model;

import com.example.feed.api.FeedResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FeedAggregateResponse {
    private String traceId;
    private long elapsedMs;
    private List<FeedResponse> feeds = new ArrayList<FeedResponse>();
    private Map<String, String> errors = new LinkedHashMap<String, String>();

    public String getTraceId() { return traceId; }
    public void setTraceId(String traceId) { this.traceId = traceId; }
    public long getElapsedMs() { return elapsedMs; }
    public void setElapsedMs(long elapsedMs) { this.elapsedMs = elapsedMs; }
    public List<FeedResponse> getFeeds() { return feeds; }
    public void setFeeds(List<FeedResponse> feeds) { this.feeds = feeds; }
    public Map<String, String> getErrors() { return errors; }
    public void setErrors(Map<String, String> errors) { this.errors = errors; }
}
