# 秒杀系统 - Spring Cloud Alibaba

> 基于 Spring Cloud Alibaba 技术栈的高并发秒杀系统

## 技术栈

| 组件 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.1.5 | 基础框架 |
| Spring Cloud | 2022.0.4 | 微服务基础 |
| Spring Cloud Alibaba | 2022.0.0.0 | 阿里云微服务套件 |
| Nacos | 2.3.0 | 服务注册/配置中心 |
| Sentinel | 1.8.x | 流控/熔断降级 |
| Spring Cloud Gateway | 4.x | API 网关 |
| Redis / Redisson | 7.x | 缓存/分布式锁 |
| RocketMQ | 5.x | 异步消息队列 |
| MyBatis Plus | 3.5.5 | ORM 框架 |
| MySQL | 8.0 | 持久化存储 |

## 模块说明

```
seckill-system/
├── seckill-common       # 公共模块（Result、异常、常量、JWT工具）
├── seckill-gateway      # API 网关（8080）
├── seckill-user         # 用户服务（8081）
├── seckill-product      # 商品/活动服务（8082）
├── seckill-seckill      # 秒杀核心服务（8083）
├── seckill-order        # 订单服务（8084）
├── docs/
│   └── init.sql         # 数据库初始化脚本
└── docker-compose.yml   # 一键启动所有服务
```

## 核心设计

### 秒杀防超卖方案（三层防护）

```
请求 → 网关限流(Gateway+Sentinel)
     → 本地内存标记（售罄快速返回）
     → Redis Lua原子脚本（预减库存+防重复购买）
     → RocketMQ 异步消息
     → 订单服务（DB 兜底扣减 + 分布式锁）
```

### Lua 原子脚本（核心）

```lua
-- 一次原子操作完成：
-- 1. 检查是否重复购买（SISMEMBER）
-- 2. 检查并扣减库存（GET + DECRBY）
-- 3. 记录已购用户（SADD）
```

### 幂等Token 防重复提交

```
用户请求前 → GET /seckill/token/{activityId}/{userId}
           → 返回一次性UUID Token（5分钟有效）
提交秒杀时携带 Token → 服务端原子消费 Token（delete成功才处理）
```

## 快速启动

### 前置条件
- Docker & Docker Compose
- JDK 17+
- Maven 3.8+

### 启动基础设施（Docker）

```bash
# 仅启动中间件
docker-compose up -d mysql redis nacos rocketmq-namesrv rocketmq-broker

# 等待 Nacos 启动完成后，初始化数据库
docker exec -i seckill-mysql mysql -uroot -proot123456 < docs/init.sql
```

### 本地开发启动顺序

```bash
# 1. 启动用户服务
cd seckill-user && mvn spring-boot:run

# 2. 启动商品服务（会自动预热 Redis 库存）
cd seckill-product && mvn spring-boot:run

# 3. 启动秒杀服务
cd seckill-seckill && mvn spring-boot:run

# 4. 启动订单服务
cd seckill-order && mvn spring-boot:run

# 5. 启动网关
cd seckill-gateway && mvn spring-boot:run
```

### 一键启动（含微服务）

```bash
mvn clean package -DskipTests
docker-compose up -d
```

## API 接口

### 用户接口（通过网关访问 :8080）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /user/register | 用户注册 |
| POST | /user/login | 用户登录（返回Token） |
| GET  | /user/info/{userId} | 获取用户信息 |

### 秒杀接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET  | /activity/list | 获取进行中活动列表 |
| GET  | /activity/{id} | 活动详情 |
| GET  | /seckill/token/{activityId}/{userId} | 获取幂等Token |
| POST | /seckill/do | **执行秒杀**（需携带Bearer Token） |
| GET  | /seckill/result/{activityId}/{userId} | 查询秒杀结果（轮询） |
| GET  | /order/list/{userId} | 我的订单列表 |

### 秒杀流程示例

```bash
# 1. 登录获取JWT
curl -X POST http://localhost:8080/user/login \
  -H "Content-Type: application/json" \
  -d '{"account":"testuser","password":"123456"}'

# 2. 获取幂等Token
curl http://localhost:8080/seckill/token/2001/10001 \
  -H "Authorization: Bearer {jwt_token}"

# 3. 执行秒杀
curl -X POST http://localhost:8080/seckill/do \
  -H "Authorization: Bearer {jwt_token}" \
  -H "Content-Type: application/json" \
  -d '{"activityId":2001,"userId":10001,"quantity":1,"idempotentToken":"{token}"}'

# 4. 轮询结果（0=排队中，1=成功，-1=失败）
curl http://localhost:8080/seckill/result/2001/10001 \
  -H "Authorization: Bearer {jwt_token}"
```

## 高并发优化要点

1. **Redis 预减库存** - 避免请求全部打到 DB
2. **Lua 原子脚本** - 防止并发条件下库存超卖
3. **本地内存标记** - 售罄后直接返回，不访问 Redis
4. **幂等 Token** - 防止用户重复提交
5. **RocketMQ 削峰** - 秒杀成功的请求异步处理
6. **Redisson 分布式锁** - 订单创建防并发
7. **DB 乐观锁** - SQL 层兜底防超卖
8. **Gateway 令牌桶** - 接入层流量控制
9. **Sentinel 限流熔断** - 服务层保护
10. **订单超时取消** - 定时任务回滚未支付库存
