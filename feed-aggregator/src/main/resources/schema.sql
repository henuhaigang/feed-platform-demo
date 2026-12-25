CREATE TABLE IF NOT EXISTS feed_route_config (
    biz_type VARCHAR(32) NOT NULL PRIMARY KEY,
    protocol VARCHAR(16) NOT NULL,
    endpoint_url VARCHAR(512) NULL,
    rpc_group VARCHAR(64) NULL,
    rpc_version VARCHAR(32) NULL,
    registry_address VARCHAR(256) NULL,
    timeout_ms INT NOT NULL,
    retries INT NOT NULL DEFAULT 0,
    max_in_flight INT NOT NULL,
    fallback_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    config_version BIGINT NOT NULL DEFAULT 1,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
