package com.example.feed.aggregator.datasource;

import com.example.feed.aggregator.model.FeedRouteConfig;

public interface FeedDataSource {
    String protocol();
    FeedRouteInvoker createInvoker(FeedRouteConfig config);
}
