package com.example.feed.aggregator.model;

import java.util.Objects;
import java.util.Locale;

public class FeedRouteConfig {
    private String bizType;
    private String protocol;
    private String endpointUrl;
    private String rpcGroup;
    private String rpcVersion;
    private String registryAddress;
    private int timeoutMs;
    private int retries;
    private int maxInFlight;
    private boolean fallbackEnabled;
    private boolean enabled;
    private long configVersion;

    public String getBizType() { return bizType; }
    public void setBizType(String bizType) { this.bizType = bizType; }
    public String getProtocol() { return protocol; }
    public void setProtocol(String protocol) { this.protocol = protocol; }
    public String getEndpointUrl() { return endpointUrl; }
    public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }
    public String getRpcGroup() { return rpcGroup; }
    public void setRpcGroup(String rpcGroup) { this.rpcGroup = rpcGroup; }
    public String getRpcVersion() { return rpcVersion; }
    public void setRpcVersion(String rpcVersion) { this.rpcVersion = rpcVersion; }
    public String getRegistryAddress() { return registryAddress; }
    public void setRegistryAddress(String registryAddress) { this.registryAddress = registryAddress; }
    public int getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
    public int getRetries() { return retries; }
    public void setRetries(int retries) { this.retries = retries; }
    public int getMaxInFlight() { return maxInFlight; }
    public void setMaxInFlight(int maxInFlight) { this.maxInFlight = maxInFlight; }
    public boolean isFallbackEnabled() { return fallbackEnabled; }
    public void setFallbackEnabled(boolean fallbackEnabled) { this.fallbackEnabled = fallbackEnabled; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public long getConfigVersion() { return configVersion; }
    public void setConfigVersion(long configVersion) { this.configVersion = configVersion; }

    public String normalizedProtocol() {
        return protocol == null ? "" : protocol.trim().toUpperCase(Locale.ROOT);
    }

    public boolean sameRuntimeConfig(FeedRouteConfig other) {
        return other != null
                && Objects.equals(bizType, other.bizType)
                && Objects.equals(normalizedProtocol(), other.normalizedProtocol())
                && Objects.equals(endpointUrl, other.endpointUrl)
                && Objects.equals(rpcGroup, other.rpcGroup)
                && Objects.equals(rpcVersion, other.rpcVersion)
                && Objects.equals(registryAddress, other.registryAddress)
                && timeoutMs == other.timeoutMs
                && retries == other.retries
                && maxInFlight == other.maxInFlight
                && fallbackEnabled == other.fallbackEnabled
                && enabled == other.enabled
                && configVersion == other.configVersion;
    }

    @Override public String toString() {
        return "FeedRouteConfig{bizType='" + bizType + "', protocol='" + protocol
                + "', rpcGroup='" + rpcGroup + "', rpcVersion='" + rpcVersion
                + "', timeoutMs=" + timeoutMs + ", maxInFlight=" + maxInFlight
                + ", configVersion=" + configVersion + "}";
    }
}
