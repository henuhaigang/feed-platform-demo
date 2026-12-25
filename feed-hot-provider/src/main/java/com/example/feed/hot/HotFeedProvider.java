package com.example.feed.hot;

import com.example.feed.api.FeedDataProvider;
import com.example.feed.api.FeedItem;
import com.example.feed.api.FeedRequest;
import com.example.feed.api.FeedResponse;
import org.apache.dubbo.config.annotation.DubboService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

@DubboService(group = "feed-hot", version = "1.0.0", timeout = 250, retries = 0)
public class HotFeedProvider implements FeedDataProvider {
    private static final Logger LOGGER = LoggerFactory.getLogger(HotFeedProvider.class);

    @Override
    public FeedResponse query(FeedRequest request) {
        LOGGER.info("provider query: userId={}, pageSize={}, traceId={}", request.getUserId(), request.getPageSize(), request.getTraceId());
        FeedResponse response = new FeedResponse();
        response.setTraceId(request.getTraceId());
        response.setHasMore(false);
        List<FeedItem> items = new ArrayList<FeedItem>();
        int size = Math.min(request.getPageSize(), 5);
        for (int i = 0; i < size; i++) {
            FeedItem item = new FeedItem();
            item.setId("hot-" + request.getUserId() + "-" + i);
            item.setTitle("热门内容 #" + (i + 1));
            item.setContent("来自热门流服务的示例内容");
            item.setSource("hot");
            item.setPublishTime(System.currentTimeMillis() - i * 1000L);
            item.setScore(100.0D - i);
            items.add(item);
        }
        response.setItems(items);
        return response;
    }
}
