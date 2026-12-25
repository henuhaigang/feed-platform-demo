package com.example.feed.aggregator.route;

import com.example.feed.aggregator.config.FeedRouteConfigRepository;
import com.example.feed.aggregator.datasource.FeedDataSourceRegistry;
import com.example.feed.aggregator.datasource.FeedRouteInvoker;
import com.example.feed.aggregator.model.FeedRouteConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class FeedRouteManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(FeedRouteManager.class);
    private final FeedRouteConfigRepository repository;
    private final FeedDataSourceRegistry registry;
    private final int minTimeoutMs;
    private final int maxTimeoutMs;
    private final AtomicReference<Map<String, RouteRuntime>> current =
            new AtomicReference<Map<String, RouteRuntime>>(Collections.<String, RouteRuntime>emptyMap());

    public FeedRouteManager(FeedRouteConfigRepository repository, FeedDataSourceRegistry registry,
                            @Value("${feed.route.min-timeout-ms:50}") int minTimeoutMs,
                            @Value("${feed.route.max-timeout-ms:5000}") int maxTimeoutMs) {
        this.repository = repository;
        this.registry = registry;
        this.minTimeoutMs = minTimeoutMs;
        this.maxTimeoutMs = maxTimeoutMs;
    }

    @PostConstruct
    public void initialize() {
        refreshNow(true);
    }

    @Scheduled(fixedDelayString = "${feed.config.refresh-ms:10000}")
    public void refreshScheduled() {
        try { refreshNow(false); }
        catch (Exception e) { LOGGER.error("Feed route refresh failed; keep last known good snapshot", e); }
    }

    public synchronized void refreshNow(boolean startup) {
        List<FeedRouteConfig> configs = repository.findEnabledRoutes();
        Map<String, RouteRuntime> oldSnapshot = current.get();
        if (configs.isEmpty() && !oldSnapshot.isEmpty()) {
            throw new IllegalStateException("DB returned zero enabled routes; refusing to replace a non-empty last-known-good snapshot");
        }
        Map<String, RouteRuntime> newSnapshot = new LinkedHashMap<String, RouteRuntime>();
        List<RouteRuntime> created = new ArrayList<RouteRuntime>();
        try {
            for (FeedRouteConfig config : configs) {
                validate(config);
                String bizType = normalizeBizType(config.getBizType());
                if (newSnapshot.containsKey(bizType)) throw new IllegalStateException("Duplicate biz_type: " + bizType);
                RouteRuntime oldRoute = oldSnapshot.get(bizType);
                if (oldRoute != null && oldRoute.getConfig().sameRuntimeConfig(config)) {
                    newSnapshot.put(bizType, oldRoute);
                } else {
                    FeedRouteInvoker invoker = registry.get(config.normalizedProtocol()).createInvoker(config);
                    RouteRuntime newRoute = new RouteRuntime(config, invoker);
                    newSnapshot.put(bizType, newRoute);
                    created.add(newRoute);
                }
            }
        } catch (Exception e) {
            for (RouteRuntime route : created) route.retire();
            if (startup) throw new IllegalStateException("Cannot build initial feed route snapshot", e);
            throw e;
        }

        // Atomic publication: every request sees either the old complete map or the new complete map.
        current.set(Collections.unmodifiableMap(newSnapshot));
        for (Map.Entry<String, RouteRuntime> entry : oldSnapshot.entrySet()) {
            if (newSnapshot.get(entry.getKey()) != entry.getValue()) entry.getValue().retire();
        }
        LOGGER.info("Feed route snapshot refreshed: routeCount={}, configVersions={}",
                newSnapshot.size(), summarizeVersions(configs));
    }

    public RouteRuntime.Lease acquire(String bizType) {
        String key = normalizeBizType(bizType);
        for (int attempt = 0; attempt < 2; attempt++) {
            RouteRuntime route = current.get().get(key);
            if (route == null) return null;
            RouteRuntime.Lease lease = route.tryAcquire();
            if (lease != null) return lease;
            // A config switch may have retired the route between snapshot lookup and acquire.
        }
        return null;
    }

    @PreDestroy
    public void shutdown() {
        for (RouteRuntime route : current.get().values()) route.retire();
    }

    private void validate(FeedRouteConfig config) {
        if (config.getBizType() == null || config.getBizType().trim().isEmpty())
            throw new IllegalArgumentException("biz_type is required");
        if (config.getTimeoutMs() < minTimeoutMs || config.getTimeoutMs() > maxTimeoutMs)
            throw new IllegalArgumentException("timeout_ms out of allowed range for " + config.getBizType());
        if (config.getRetries() < 0 || config.getRetries() > 2)
            throw new IllegalArgumentException("retries must be between 0 and 2 for " + config.getBizType());
        if (config.getMaxInFlight() <= 0 || config.getMaxInFlight() > 10000)
            throw new IllegalArgumentException("max_in_flight out of allowed range for " + config.getBizType());
        String protocol = config.normalizedProtocol();
        if (!"RPC".equals(protocol) && !"HTTP".equals(protocol))
            throw new IllegalArgumentException("Unsupported protocol: " + protocol);
    }

    private String normalizeBizType(String bizType) {
        return bizType == null ? "" : bizType.trim().toUpperCase(Locale.ROOT);
    }

    private String summarizeVersions(List<FeedRouteConfig> configs) {
        StringBuilder builder = new StringBuilder();
        for (FeedRouteConfig config : configs) {
            if (builder.length() > 0) builder.append(',');
            builder.append(config.getBizType()).append(':').append(config.getConfigVersion());
        }
        return builder.toString();
    }
}
