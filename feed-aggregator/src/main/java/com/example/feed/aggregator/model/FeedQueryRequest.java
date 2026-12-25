package com.example.feed.aggregator.model;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.List;

public class FeedQueryRequest {
    @NotBlank
    private String userId;
    @NotEmpty
    @Size(max = 10)
    private List<@NotBlank String> bizTypes;
    private String cursor;
    @Min(1) @Max(100)
    private int pageSize = 20;

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public List<String> getBizTypes() { return bizTypes; }
    public void setBizTypes(List<String> bizTypes) { this.bizTypes = bizTypes; }
    public String getCursor() { return cursor; }
    public void setCursor(String cursor) { this.cursor = cursor; }
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
}
