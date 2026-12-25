package com.example.feed.aggregator.datasource;

import com.example.feed.api.FeedRequest;
import com.example.feed.api.FeedResponse;

public interface FeedRouteInvoker {
    FeedResponse query(FeedRequest request);
    void close();
}
