package com.example.feed.aggregator.datasource;

import com.example.feed.api.FeedRequest;
import com.example.feed.api.FeedResponse;
import com.example.feed.aggregator.model.FeedRouteConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class HttpFeedDataSource implements FeedDataSource {
    private final CloseableHttpClient httpClient;
    public HttpFeedDataSource(CloseableHttpClient feedHttpClient) { this.httpClient = feedHttpClient; }

    @Override public String protocol() { return "HTTP"; }

    @Override
    public FeedRouteInvoker createInvoker(final FeedRouteConfig config) {
        if (config.getEndpointUrl() == null || !config.getEndpointUrl().startsWith("http")) {
            throw new IllegalArgumentException("HTTP route requires a valid endpoint_url: " + config);
        }
        // Each route gets its own request factory so its read timeout follows timeout_ms.
        // The underlying connection pool is shared, so sockets are not created per request.
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        factory.setConnectTimeout(Math.min(200, config.getTimeoutMs()));
        factory.setConnectionRequestTimeout(Math.min(100, config.getTimeoutMs()));
        factory.setReadTimeout(config.getTimeoutMs());
        final RestTemplate routeRestTemplate = new RestTemplate(factory);
        return new FeedRouteInvoker() {
            @Override public FeedResponse query(FeedRequest request) {
                return routeRestTemplate.postForObject(config.getEndpointUrl(), request, FeedResponse.class);
            }
            @Override public void close() { /* pooled HttpClient is shared and closed by Spring at shutdown */ }
        };
    }
}
