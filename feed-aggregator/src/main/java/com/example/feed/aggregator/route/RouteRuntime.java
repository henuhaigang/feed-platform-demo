package com.example.feed.aggregator.route;

import com.example.feed.aggregator.datasource.FeedRouteInvoker;
import com.example.feed.aggregator.model.FeedRouteConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicBoolean;

/** One immutable route generation. Old generations drain in-flight calls before closing clients. */
public class RouteRuntime {
    private static final Logger LOGGER = LoggerFactory.getLogger(RouteRuntime.class);
    private final Object monitor = new Object();
    private final FeedRouteConfig config;
    private final FeedRouteInvoker invoker;
    private final Semaphore concurrencyLimit;
    private int inFlight;
    private boolean retired;
    private boolean closed;

    public RouteRuntime(FeedRouteConfig config, FeedRouteInvoker invoker) {
        this.config = config;
        this.invoker = invoker;
        this.concurrencyLimit = new Semaphore(config.getMaxInFlight());
    }

    public FeedRouteConfig getConfig() { return config; }

    public Lease tryAcquire() {
        synchronized (monitor) {
            if (retired || closed || !concurrencyLimit.tryAcquire()) return null;
            inFlight++;
            return new Lease(this);
        }
    }

    public void retire() {
        FeedRouteInvoker closeTarget = null;
        synchronized (monitor) {
            retired = true;
            if (inFlight == 0 && !closed) {
                closed = true;
                closeTarget = invoker;
            }
        }
        closeQuietly(closeTarget);
    }

    private void release() {
        FeedRouteInvoker closeTarget = null;
        synchronized (monitor) {
            inFlight--;
            concurrencyLimit.release();
            if (inFlight == 0 && retired && !closed) {
                closed = true;
                closeTarget = invoker;
            }
        }
        closeQuietly(closeTarget);
    }

    private void closeQuietly(FeedRouteInvoker target) {
        if (target != null) {
            try { target.close(); }
            catch (Exception e) { LOGGER.warn("Error closing retired feed route: {}", config, e); }
        }
    }

    public static final class Lease implements AutoCloseable {
        private final RouteRuntime owner;
        private final AtomicBoolean released = new AtomicBoolean(false);
        private Lease(RouteRuntime owner) { this.owner = owner; }
        public FeedRouteConfig getConfig() { return owner.config; }
        public FeedRouteInvoker getInvoker() { return owner.invoker; }
        @Override public void close() {
            if (released.compareAndSet(false, true)) owner.release();
        }
    }
}
