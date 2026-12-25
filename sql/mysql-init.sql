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
    fallback_enabled TINYINT(1) NOT NULL DEFAULT 0,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    config_version BIGINT NOT NULL DEFAULT 1,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO feed_route_config
(biz_type, protocol, endpoint_url, rpc_group, rpc_version, registry_address, timeout_ms, retries, max_in_flight, fallback_enabled, enabled, config_version)
VALUES
('HOT', 'RPC', NULL, 'feed-hot', '1.0.0', 'zookeeper://127.0.0.1:2181', 250, 0, 500, 1, 1, 1),
('FOLLOW', 'RPC', NULL, 'feed-follow', '1.0.0', 'zookeeper://127.0.0.1:2181', 350, 0, 300, 1, 1, 1)
ON DUPLICATE KEY UPDATE biz_type = VALUES(biz_type);
