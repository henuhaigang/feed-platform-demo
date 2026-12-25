package com.example.feed.aggregator.service;

public class FeedBusinessException extends RuntimeException {
    public FeedBusinessException(String message) { super(message); }
    public FeedBusinessException(String message, Throwable cause) { super(message, cause); }
}
