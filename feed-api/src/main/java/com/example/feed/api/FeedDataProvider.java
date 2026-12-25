package com.example.feed.api;

/** All feed business providers implement this one stable RPC contract. */
public interface FeedDataProvider {
    FeedResponse query(FeedRequest request);
}
