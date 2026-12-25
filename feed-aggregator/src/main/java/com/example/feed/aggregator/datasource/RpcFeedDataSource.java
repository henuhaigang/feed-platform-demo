package com.example.feed.aggregator.datasource;

import com.example.feed.api.FeedDataProvider;
import com.example.feed.api.FeedRequest;
import com.example.feed.api.FeedResponse;
import com.example.feed.aggregator.model.FeedRouteConfig;
import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.ReferenceConfig;
import org.apache.dubbo.config.RegistryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RpcFeedDataSource implements FeedDataSource {
    private static final Logger LOGGER = LoggerFactory.getLogger(RpcFeedDataSource.class);
    private final String applicationName;

    public RpcFeedDataSource(@Value("${spring.application.name:feed-aggregator}") String applicationName) {
        this.applicationName = applicationName;
    }

    @Override public String protocol() { return "RPC"; }

    @Override
    public FeedRouteInvoker createInvoker(final FeedRouteConfig config) {
        if (isBlank(config.getRegistryAddress()) || isBlank(config.getRpcGroup()) || isBlank(config.getRpcVersion())) {
            throw new IllegalArgumentException("RPC route requires registry_address, rpc_group and rpc_version: " + config);
        }
        final ApplicationConfig application = new ApplicationConfig(applicationName);
        final RegistryConfig registry = new RegistryConfig();
        registry.setAddress(config.getRegistryAddress());

        final ReferenceConfig<FeedDataProvider> reference = new ReferenceConfig<FeedDataProvider>();
        reference.setApplication(application);
        reference.setRegistry(registry);
        reference.setInterface(FeedDataProvider.class);
        reference.setGroup(config.getRpcGroup());
        reference.setVersion(config.getRpcVersion());
        reference.setTimeout(config.getTimeoutMs());
        reference.setRetries(config.getRetries());
        reference.setCheck(false);
        reference.setSticky(false);

        // get() creates the typed proxy. check=false prevents transient provider absence
        // from preventing the aggregator from starting; invocation still obeys RPC timeout.
        final FeedDataProvider provider = reference.get();
        LOGGER.info("Prepared Dubbo reference: bizType={}, group={}, version={}, registry={}",
                config.getBizType(), config.getRpcGroup(), config.getRpcVersion(), config.getRegistryAddress());
        return new FeedRouteInvoker() {
            @Override public FeedResponse query(FeedRequest request) { return provider.query(request); }
            @Override public void close() {
                try {
                    reference.destroy();
                    LOGGER.info("Destroyed Dubbo reference: bizType={}, group={}, version={}",
                            config.getBizType(), config.getRpcGroup(), config.getRpcVersion());
                } catch (Exception e) {
                    LOGGER.warn("Failed to destroy Dubbo reference: {}", config, e);
                }
            }
        };
    }

    private boolean isBlank(String value) { return value == null || value.trim().isEmpty(); }
}
