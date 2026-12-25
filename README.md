# Feed 聚合平台（JDK 8 / Spring Boot 2.7 / Dubbo 2.7）

这不是只演示几个类的 Demo，而是一套可本地启动、能说明生产关键边界的多模块工程骨架。它重点演示：业务方统一 RPC 契约、RPC/HTTP 适配解耦、数据库驱动的路由配置、配置快照原子切换、旧 RPC 引用优雅释放、业务并发隔离、聚合超时和部分成功。

> 技术基线：JDK 8、Maven 3.6+、Spring Boot 2.7.18、Apache Dubbo 2.7.23、ZooKeeper 3.8、MySQL 8（本地默认使用 H2，方便快速启动）。JDK 8 不能使用 Java 9+ 的 `Map.of`、`var`、`record`、`CompletableFuture.orTimeout` 等语法，本项目按 Java 8 语法编写。

## 1. 工程结构

```text
feed-platform-jdk8/
├── feed-api/                 # 平台与所有业务方共享的稳定接口和 DTO
├── feed-aggregator/          # Feed 聚合平台：HTTP入口、路由、配置刷新、RPC/HTTP适配
├── feed-hot-provider/        # 热门流 Provider，只实现 FeedDataProvider
├── feed-follow-provider/     # 关注流 Provider，只实现 FeedDataProvider
├── sql/mysql-init.sql        # MySQL 建表与初始化路由
└── docker-compose.yml        # 本地 ZooKeeper + MySQL
```

模块依赖方向：

```text
                    +----------------------+
                    |    feed-api          |
                    | FeedDataProvider     |
                    | FeedRequest/Response |
                    +----------+-----------+
                               |
             +-----------------+-----------------+
             |                                   |
   +---------v---------+               +---------v----------+
   | feed-hot-provider |               | feed-follow-provider|
   | group=feed-hot    |               | group=feed-follow   |
   +---------+---------+               +---------+----------+
             |                                   |
             +-----------------+-----------------+
                               | ZooKeeper / Dubbo
                    +----------v-----------+
                    |    feed-aggregator   |
                    | FeedBusinessManager  |
                    | FeedRouteManager     |
                    | DataSourceRegistry   |
                    +----------------------+
```

关键点：平台只依赖 `FeedDataProvider`，不依赖 `HotFeedProvider`、`FollowFeedProvider` 这些实现类。业务身份由 `biz_type` 路由到 Dubbo `group`，而不是平台代码里写 `if (HOT) ... else if (FOLLOW)`。

## 2. 一次请求的完整调用路径

1. 客户端调用 `POST /api/feed/query`，提交 `userId`、`bizTypes`、`cursor`、`pageSize`。
2. `TraceIdFilter` 生成或接收 `X-Trace-Id`，放入 MDC，并回传响应头。
3. `FeedAggregationService` 将 HOT、FOLLOW 等业务并行提交到有界线程池。队列满时快速拒绝，不会无限堆积。
4. `FeedBusinessManager` 不认识任何具体业务类，只按 `bizType` 从 `FeedRouteManager` 获得路由租约。
5. `RouteRuntime` 对每个业务使用独立 `Semaphore` 控制最大在途请求数，避免 FOLLOW 慢请求耗尽 HOT 的并发资源。
6. `FeedDataSourceRegistry` 按 `protocol` 选择 RPC 或 HTTP 适配器。RPC 适配器使用强类型 `FeedDataProvider` 引用，HTTP 适配器使用共享连接池。
7. Provider 统一返回 `FeedResponse`。聚合层收集成功业务；超时/失败的业务写入 `errors`，允许部分成功。

## 3. 业务如何接入（不改平台代码）

业务方只依赖 `feed-api`，实现同一个接口：

```java
@DubboService(group = "feed-live", version = "1.0.0", timeout = 250, retries = 0)
public class LiveFeedProvider implements FeedDataProvider {
    @Override
    public FeedResponse query(FeedRequest request) {
        // 从本业务自己的存储/缓存查询，转换成统一 FeedResponse
        return new FeedResponse();
    }
}
```

将服务注册到 Dubbo Registry 后，在 `feed_route_config` 增加一条配置：

```sql
INSERT INTO feed_route_config
(biz_type, protocol, rpc_group, rpc_version, registry_address,
 timeout_ms, retries, max_in_flight, fallback_enabled, enabled, config_version)
VALUES
('LIVE', 'RPC', 'feed-live', '1.0.0', 'zookeeper://zk1:2181,zk2:2181,zk3:2181',
 250, 0, 200, 1, 1, 1);
```

等待配置轮询刷新（默认 10 秒），即可通过请求里的 `bizTypes: ["LIVE"]` 调用新业务。**新增业务不需要在 Feed 平台增加 Client 类，也不需要修改 FeedBusinessManager。**

如果业务提供 HTTP 服务，则配置 `protocol='HTTP'`、`endpoint_url='http://...'` 即可，平台会使用同一个 `FeedDataSource` 抽象选择 HTTP 适配器。HTTP 服务必须遵循相同 JSON DTO 契约，例如：

```sql
INSERT INTO feed_route_config
(biz_type, protocol, endpoint_url, timeout_ms, retries, max_in_flight,
 fallback_enabled, enabled, config_version)
VALUES
('SEARCH', 'HTTP', 'http://search-feed.internal/api/feed/query',
 180, 0, 150, 1, 1, 1);
```

RPC 场景不使用 Dubbo `GenericService`：因为所有业务明确实现同一个 Java 接口，强类型 `FeedDataProvider` 能在编译期约束 DTO 和方法签名；只有业务接口本身未知、需要动态调用不确定方法时，才考虑 GenericService。

## 4. 配置管理和热更新语义

`feed_route_config` 是示例配置表。重点字段：

| 字段 | 含义 | 说明 |
|---|---|---|
| `biz_type` | 业务唯一编码 | HOT、FOLLOW、LIVE、SEARCH、AD 等 |
| `protocol` | 接入协议 | RPC 或 HTTP |
| `rpc_group` / `rpc_version` | Dubbo 服务定位 | 业务方用不同 group 隔离，不需要不同 Java 接口 |
| `registry_address` | 注册中心地址 | 可按业务路由到不同注册中心 |
| `endpoint_url` | HTTP 地址 | 仅 HTTP 协议使用 |
| `timeout_ms` | 下游单次调用超时 | 不应大于聚合总 deadline |
| `retries` | RPC 重试次数 | Feed 读接口通常设 0，避免放大故障流量 |
| `max_in_flight` | 单业务最大在途数 | 该业务独立限流，超出直接失败，不进入等待队列 |
| `fallback_enabled` | 是否允许降级 | 当前示例降级为空 Feed，生产上应按业务定义兜底 |
| `config_version` | 配置版本 | 用于审计、排查和版本对比 |

刷新时序：

```text
定时从 DB 读取完整配置
        |
        v
校验每条配置 + 创建变更路由的新 Invoker
        |
        +----任意一条新配置创建失败----> 丢弃本次新对象，继续使用旧快照
        |
        v
构造完整不可变 Map
        |
        v
AtomicReference 一次性切换快照
        |
        v
旧路由标记 retired（不再接受新请求）
        |
        v
等待旧路由 inFlight = 0
        |
        v
销毁旧 ReferenceConfig / 释放资源
```

请求线程拿到路由后先获取 `RouteRuntime.Lease`，因此配置切换与在途调用之间有明确生命周期边界。没有发生变化的路由对象会复用，不会每 10 秒重新创建所有 Dubbo 引用。

生产环境更推荐 **DB 事务更新配置 + MQ/配置中心通知 + 平台收到通知后拉取完整快照**。通知消息只作为“配置可能变化”的信号，不直接作为配置真相；拉取失败保留最后一次成功快照。定时轮询仍可保留为兜底。多实例场景每个聚合实例独立刷新自己的本地快照。

## 5. 并发、超时与故障隔离

- 聚合线程池：固定核心线程、最大线程、有界队列、拒绝策略；不使用无界队列。
- 单业务隔离：`max_in_flight` 使用 Semaphore，HOT 与 FOLLOW 不共享并发额度。
- 下游超时：RPC 使用 `ReferenceConfig.timeout`，HTTP 使用连接池的连接超时、读超时、取连接超时。
- 聚合总超时：`feed.aggregate.timeout-ms` 控制本次聚合等待的总 deadline，超时的业务记入 `errors`。
- 重试：示例默认 0。重试不是可靠性免费的午餐，会放大下游故障期间的请求量；只有明确幂等且剩余 deadline 允许时才考虑重试。
- 降级：示例 `fallback_enabled=1` 时返回空 Feed 并标记 `degraded=true`。广告、关注流、热搜等业务的降级策略不同，不能简单地全平台统一返回缓存或空数据。
- 部分成功：一个业务失败不会导致其他业务的成功结果全部丢弃。

注意：Future cancel 只是尝试中断聚合工作线程，不代表所有网络调用都能被强行终止。因此业务超时必须小于或接近聚合 deadline，并在 RPC/HTTP 客户端层设置明确超时。

## 6. 本地启动（H2 + ZooKeeper）

要求：JDK 8、Maven 3.6+、Docker Compose。

```bash
# 1. 启动 ZooKeeper（本地 H2 无需启动 MySQL）
docker compose up -d zookeeper

# 2. 在工程根目录编译
mvn clean package -DskipTests

# 3. 分别启动三个进程（建议三个终端）
java -jar feed-hot-provider/target/feed-hot-provider-1.0.0.jar
java -jar feed-follow-provider/target/feed-follow-provider-1.0.0.jar
java -jar feed-aggregator/target/feed-aggregator-1.0.0.jar
```

调用：

```bash
curl -X POST 'http://127.0.0.1:8080/api/feed/query' \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: local-test-001' \
  -d '{
    "userId":"u10001",
    "bizTypes":["HOT","FOLLOW"],
    "pageSize":10
  }'
```

Actuator：`GET http://127.0.0.1:8080/actuator/health`、`GET /actuator/metrics`。

## 7. 切换到 MySQL 配置

启动 MySQL 并建表：

```bash
docker compose up -d mysql
```

MySQL 初始账号仅用于本地环境。生产环境必须替换密码、限制网络访问、使用专用低权限账号，并通过密钥系统注入密码。生产表结构见 `sql/mysql-init.sql`。

设置环境变量后启动聚合平台：

```bash
export SPRING_PROFILES_ACTIVE=prod
export FEED_DB_URL='jdbc:mysql://127.0.0.1:3306/feed_platform?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai'
export FEED_DB_USERNAME='feed_app'
export FEED_DB_PASSWORD='replace_me'
java -jar feed-aggregator/target/feed-aggregator-1.0.0.jar
```

Provider 的 Registry 地址也应改为真实 ZooKeeper 集群地址。当前 Provider 的示例地址是本机单节点：`127.0.0.1:2181`。

## 8. 如何动态变更一个业务

例如 FOLLOW 下游超时从 350ms 改为 450ms，先更新数据库：

```sql
UPDATE feed_route_config
SET timeout_ms = 450,
    config_version = config_version + 1,
    updated_at = CURRENT_TIMESTAMP
WHERE biz_type = 'FOLLOW';
```

配置刷新后，平台会为 FOLLOW 创建新 Dubbo 引用并切换；已经拿到旧路由租约的请求仍使用旧引用，结束后旧引用才销毁。若新配置校验或创建失败，平台继续使用旧配置，不会发布半张新路由表。

## 9. 生产落地还需要补齐的事项

本项目已实现关键生命周期和隔离骨架，但不能把它误认为开箱即用的大规模生产平台。真正上线前至少还应做：

1. **配置治理**：配置变更审批、操作者审计、灰度比例、回滚、配置合法性校验、配置版本一致性；多实例同时刷新时监控版本差异。
2. **注册中心治理**：使用多节点 ZooKeeper/Nacos 集群、ACL、网络隔离；按机房/地域配置注册中心和路由规则。
3. **容错治理**：按业务制定熔断、半开探测、隔离舱、降级数据源；不要只依赖空结果兜底。熔断状态应按实例和业务隔离。
4. **可观测性**：接 Prometheus/Grafana、集中日志、分布式链路追踪；监控每个 bizType 的 QPS、P99、超时率、拒绝数、在途数、配置版本和 provider 实例数。
5. **容量管理**：按业务 QPS、下游容量、聚合实例数计算 `max_in_flight`；避免每个聚合实例都配置过大的额度，造成全局并发超卖。
6. **接口治理**：DTO 版本兼容策略、字段演进、最大响应体、分页游标规则、幂等和错误码规范；Feed Item 排序/混排不应放进业务接入路由管理器。
7. **安全**：内部 RPC 身份认证、网络 ACL、请求签名或 mTLS、用户身份可信传递、字段脱敏、SQL 配置表权限控制。
8. **发布验证**：故障注入测试，包括注册中心断连、Provider 全挂、慢调用、连接池耗尽、线程池满、刷新过程中 DB 故障、刷新过程中某个新引用创建失败。

特别说明：`max_in_flight` 是**每个 Feed 聚合实例的本地上限**。例如 10 个聚合实例，每实例 FOLLOW=300，则理论上对 FOLLOW 的总并发上限可接近 3000。若要求集群级严格配额，需要统一限流服务或按实例分配额度，不能把本地 Semaphore 误认为全局限流。

## 10. 核心类定位速查

| 类 | 职责 |
|---|---|
| `FeedDataProvider` | 所有业务统一实现的 RPC API |
| `FeedDataSource` | 协议适配器抽象，隔离 RPC/HTTP |
| `FeedDataSourceRegistry` | protocol 到 Adapter 的注册表，不使用 instanceof 判断 |
| `FeedRouteManager` | 配置读取、校验、快照构建、原子切换 |
| `RouteRuntime` | 单业务路由运行时、并发限制、在途请求租约、优雅销毁 |
| `FeedRpcDataSource` | 创建强类型 Dubbo ReferenceConfig |
| `FeedHttpDataSource` | 使用连接池调用 HTTP Provider |
| `FeedBusinessManager` | 只负责执行路由调用、计量、业务级降级，不写业务分支 |
| `FeedAggregationService` | 并发扇出、总 deadline、部分成功 |

