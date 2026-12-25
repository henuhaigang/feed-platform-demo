package com.example.feed.aggregator.config;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class HttpClientConfiguration {
    @Bean(destroyMethod = "close")
    public CloseableHttpClient feedHttpClient(
            @Value("${feed.http.max-total:300}") int maxTotal,
            @Value("${feed.http.max-per-route:100}") int maxPerRoute,
            @Value("${feed.http.connect-timeout-ms:200}") int connectTimeout,
            @Value("${feed.http.read-timeout-ms:500}") int readTimeout,
            @Value("${feed.http.pool-acquire-timeout-ms:100}") int poolAcquireTimeout) {
        PoolingHttpClientConnectionManager manager = new PoolingHttpClientConnectionManager();
        manager.setMaxTotal(maxTotal);
        manager.setDefaultMaxPerRoute(maxPerRoute);
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(connectTimeout)
                .setSocketTimeout(readTimeout)
                .setConnectionRequestTimeout(poolAcquireTimeout)
                .build();
        return HttpClients.custom().setConnectionManager(manager)
                .setDefaultRequestConfig(requestConfig).evictExpiredConnections()
                .evictIdleConnections(30, java.util.concurrent.TimeUnit.SECONDS).build();
    }

    @Bean
    public RestTemplate feedRestTemplate(CloseableHttpClient feedHttpClient) {
        HttpComponentsClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(feedHttpClient);
        return new RestTemplate(factory);
    }
}
