package com.example.feed.aggregator.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Configuration
public class ExecutorConfiguration {
    @Bean(name = "feedQueryExecutor", destroyMethod = "shutdown")
    public ExecutorService feedQueryExecutor(
            @Value("${feed.executor.core-size:32}") int coreSize,
            @Value("${feed.executor.max-size:96}") int maxSize,
            @Value("${feed.executor.queue-capacity:500}") int queueCapacity) {
        if (coreSize <= 0 || maxSize < coreSize || queueCapacity <= 0) {
            throw new IllegalArgumentException("Invalid feed executor configuration");
        }
        final AtomicInteger sequence = new AtomicInteger(1);
        ThreadFactory factory = new ThreadFactory() {
            @Override public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "feed-query-" + sequence.getAndIncrement());
                thread.setDaemon(false);
                return thread;
            }
        };
        return new ThreadPoolExecutor(coreSize, maxSize, 60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<Runnable>(queueCapacity), factory,
                new ThreadPoolExecutor.AbortPolicy());
    }
}
