package com.example.feed.aggregator.service;

import com.example.feed.api.FeedRequest;
import com.example.feed.api.FeedResponse;
import com.example.feed.aggregator.model.FeedRouteConfig;
import com.example.feed.aggregator.route.FeedRouteManager;
import com.example.feed.aggregator.route.RouteRuntime;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import java.util.Locale;

@Service
public class FeedBusinessManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(FeedBusinessManager.class);
    private final FeedRouteManager routeManager;
    private final MeterRegistry meterRegistry;

    public FeedBusinessManager(FeedRouteManager routeManager, MeterRegistry meterRegistry) {
        this.routeManager = routeManager;
        this.meterRegistry = meterRegistry;
    }

    public FeedResponse query(String bizType, FeedRequest request) {
        String normalizedBizType = bizType == null ? "" : bizType.trim().toUpperCase(Locale.ROOT);
        Timer.Sample sample = Timer.start(meterRegistry);
        meterRegistry.counter("feed.business.requests", "bizType", normalizedBizType).increment();
        RouteRuntime.Lease lease = routeManager.acquire(normalizedBizType);
        if (lease == null) {
            meterRegistry.counter("feed.business.route_unavailable", "bizType", normalizedBizType).increment();
            throw new FeedBusinessException("No available route or route is overloaded: " + normalizedBizType);
        }
        FeedRouteConfig config = lease.getConfig();
        try {
            FeedResponse response = lease.getInvoker().query(request);
            if (response == null) throw new IllegalStateException("Provider returned null response");
            response.setBizType(normalizedBizType);
            response.setTraceId(request.getTraceId());
            meterRegistry.counter("feed.business.success", "bizType", normalizedBizType).increment();
            return response;
        } catch (Exception e) {
            meterRegistry.counter("feed.business.failure", "bizType", normalizedBizType).increment();
            LOGGER.warn("Feed provider call failed: bizType={}, traceId={}, configVersion={}",
                    normalizedBizType, request.getTraceId(), config.getConfigVersion(), e);
            if (config.isFallbackEnabled()) {
                meterRegistry.counter("feed.business.degraded", "bizType", normalizedBizType).increment();
                return FeedResponse.empty(normalizedBizType, request.getTraceId(), "UPSTREAM_UNAVAILABLE");
            }
            throw new FeedBusinessException("Feed provider call failed: " + normalizedBizType, e);
        } finally {
            sample.stop(meterRegistry.timer("feed.business.latency", "bizType", normalizedBizType));
            lease.close();
        }
    }
}
