INSERT INTO feed_route_config
(biz_type, protocol, endpoint_url, rpc_group, rpc_version, registry_address, timeout_ms, retries, max_in_flight, fallback_enabled, enabled, config_version)
VALUES
('HOT', 'RPC', NULL, 'feed-hot', '1.0.0', 'zookeeper://127.0.0.1:2181', 250, 0, 500, TRUE, TRUE, 1),
('FOLLOW', 'RPC', NULL, 'feed-follow', '1.0.0', 'zookeeper://127.0.0.1:2181', 350, 0, 300, TRUE, TRUE, 1);
