package com.example.feed.aggregator.config;

import com.example.feed.aggregator.model.FeedRouteConfig;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
public class FeedRouteConfigRepository {
    private static final String SELECT_SQL =
            "SELECT biz_type, protocol, endpoint_url, rpc_group, rpc_version, registry_address, " +
            "timeout_ms, retries, max_in_flight, fallback_enabled, enabled, config_version " +
            "FROM feed_route_config WHERE enabled = TRUE ORDER BY biz_type";

    private final JdbcTemplate jdbcTemplate;
    public FeedRouteConfigRepository(JdbcTemplate jdbcTemplate) { this.jdbcTemplate = jdbcTemplate; }

    public List<FeedRouteConfig> findEnabledRoutes() {
        return jdbcTemplate.query(SELECT_SQL, new RowMapper<FeedRouteConfig>() {
            @Override public FeedRouteConfig mapRow(ResultSet rs, int rowNum) throws SQLException {
                FeedRouteConfig config = new FeedRouteConfig();
                config.setBizType(rs.getString("biz_type"));
                config.setProtocol(rs.getString("protocol"));
                config.setEndpointUrl(rs.getString("endpoint_url"));
                config.setRpcGroup(rs.getString("rpc_group"));
                config.setRpcVersion(rs.getString("rpc_version"));
                config.setRegistryAddress(rs.getString("registry_address"));
                config.setTimeoutMs(rs.getInt("timeout_ms"));
                config.setRetries(rs.getInt("retries"));
                config.setMaxInFlight(rs.getInt("max_in_flight"));
                config.setFallbackEnabled(rs.getBoolean("fallback_enabled"));
                config.setEnabled(rs.getBoolean("enabled"));
                config.setConfigVersion(rs.getLong("config_version"));
                return config;
            }
        });
    }
}
