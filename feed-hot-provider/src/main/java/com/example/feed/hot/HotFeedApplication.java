package com.example.feed.hot;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableDubbo(scanBasePackages = "com.example.feed.hot")
public class HotFeedApplication {
    public static void main(String[] args) {
        SpringApplication.run(HotFeedApplication.class, args);
    }
}
