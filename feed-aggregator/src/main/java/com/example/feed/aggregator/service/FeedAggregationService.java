package com.example.feed.aggregator.service;

import com.example.feed.api.FeedRequest;
import com.example.feed.api.FeedResponse;
import com.example.feed.aggregator.model.FeedAggregateResponse;
import com.example.feed.aggregator.model.FeedQueryRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class FeedAggregationService {
    private final FeedBusinessManager businessManager;
    private final ExecutorService executor;
    private final long aggregateTimeoutMs;

    public FeedAggregationService(FeedBusinessManager businessManager, ExecutorService feedQueryExecutor,
                                  @Value("${feed.aggregate.timeout-ms:700}") long aggregateTimeoutMs) {
        this.businessManager = businessManager;
        this.executor = feedQueryExecutor;
        this.aggregateTimeoutMs = aggregateTimeoutMs;
    }

    public FeedAggregateResponse query(FeedQueryRequest input, String traceId) {
        long start = System.nanoTime();
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(aggregateTimeoutMs);
        FeedRequest request = new FeedRequest();
        request.setUserId(input.getUserId());
        request.setCursor(input.getCursor());
        request.setPageSize(input.getPageSize());
        request.setTraceId(traceId);

        Set<String> uniqueBizTypes = new LinkedHashSet<String>();
        for (String bizType : input.getBizTypes()) uniqueBizTypes.add(bizType.trim().toUpperCase(Locale.ROOT));
        Map<String, Future<FeedResponse>> futures = new LinkedHashMap<String, Future<FeedResponse>>();
        Map<String, String> errors = new LinkedHashMap<String, String>();
        List<FeedResponse> feeds = new ArrayList<FeedResponse>();

        for (final String bizType : uniqueBizTypes) {
            try {
                futures.put(bizType, executor.submit(() -> businessManager.query(bizType, request)));
            } catch (RejectedExecutionException rejected) {
                errors.put(bizType, "AGGREGATOR_OVERLOADED");
            }
        }

        Map<String, FeedResponse> resultByBizType = new LinkedHashMap<String, FeedResponse>();
        for (Map.Entry<String, Future<FeedResponse>> entry : futures.entrySet()) {
            String bizType = entry.getKey();
            long remainingNanos = deadline - System.nanoTime();
            if (!entry.getValue().isDone() && remainingNanos <= 0) {
                entry.getValue().cancel(true);
                errors.put(bizType, "AGGREGATE_TIMEOUT");
                continue;
            }
            try {
                FeedResponse response = entry.getValue().isDone()
                        ? entry.getValue().get()
                        : entry.getValue().get(remainingNanos, TimeUnit.NANOSECONDS);
                resultByBizType.put(bizType, response);
            } catch (TimeoutException e) {
                entry.getValue().cancel(true);
                errors.put(bizType, "AGGREGATE_TIMEOUT");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                errors.put(bizType, "REQUEST_INTERRUPTED");
            } catch (ExecutionException e) {
                errors.put(bizType, "BUSINESS_CALL_FAILED");
            }
        }
        for (String bizType : uniqueBizTypes) {
            FeedResponse response = resultByBizType.get(bizType);
            if (response != null) feeds.add(response);
        }

        FeedAggregateResponse output = new FeedAggregateResponse();
        output.setTraceId(traceId);
        output.setFeeds(feeds);
        output.setErrors(errors);
        output.setElapsedMs(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
        return output;
    }
}
