package com.example.feed.aggregator.datasource;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class FeedDataSourceRegistry {
    private final Map<String, FeedDataSource> dataSources;

    public FeedDataSourceRegistry(List<FeedDataSource> dataSourceList) {
        Map<String, FeedDataSource> map = new HashMap<String, FeedDataSource>();
        for (FeedDataSource dataSource : dataSourceList) {
            String protocol = dataSource.protocol().toUpperCase(Locale.ROOT);
            if (map.put(protocol, dataSource) != null) {
                throw new IllegalStateException("Duplicate FeedDataSource protocol: " + protocol);
            }
        }
        this.dataSources = Collections.unmodifiableMap(map);
    }

    public FeedDataSource get(String protocol) {
        FeedDataSource source = dataSources.get(protocol == null ? "" : protocol.toUpperCase(Locale.ROOT));
        if (source == null) throw new IllegalArgumentException("Unsupported feed protocol: " + protocol);
        return source;
    }
}
