package com.seckill.seckill.service.impl;

import com.seckill.common.constant.MQConstant;
import com.seckill.common.constant.RedisKeyConstant;
import com.seckill.common.exception.BusinessException;
import com.seckill.common.result.ResultCode;
import com.seckill.common.utils.IdGenerator;
import com.seckill.seckill.dto.SeckillOrderMessage;
import com.seckill.seckill.dto.SeckillRequest;
import com.seckill.seckill.service.SeckillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 秒杀核心服务实现
 *
 * 流程：
 * 1. 校验幂等Token（防重复提交）
 * 2. 内存标记（快速判断库存是否售罄）
 * 3. Lua 原子脚本扣减 Redis 库存 + 标记已购
 * 4. 发送 MQ 消息到订单服务异步处理
 * 5. 返回流水号，前端轮询结果
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillServiceImpl implements SeckillService {

    private final StringRedisTemplate redisTemplate;
    private final DefaultRedisScript<Long> seckillScript;
    private final RocketMQTemplate rocketMQTemplate;

    // 本地内存标记：activityId -> 是否售罄（减少 Redis 压力）
    private final java.util.concurrent.ConcurrentHashMap<Long, Boolean> localStockEmptyMap
            = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public String getIdempotentToken(Long activityId, Long userId) {
        // 校验活动库存是否已空
        String stockKey = RedisKeyConstant.SECKILL_STOCK_PREFIX + activityId;
        String stockStr = redisTemplate.opsForValue().get(stockKey);
        if (stockStr == null || Long.parseLong(stockStr) <= 0) {
            throw new BusinessException(ResultCode.SECKILL_STOCK_EMPTY);
        }

        // 生成幂等Token，缓存5分钟（用户需在5分钟内提交）
        String token = UUID.randomUUID().toString().replace("-", "");
        String tokenKey = RedisKeyConstant.SECKILL_TOKEN_PREFIX + token;
        redisTemplate.opsForValue().set(tokenKey, userId + ":" + activityId, 5, TimeUnit.MINUTES);

        log.debug("生成幂等Token: userId={}, activityId={}, token={}", userId, activityId, token);
        return token;
    }

    @Override
    public String doSeckill(SeckillRequest request) {
        Long activityId = request.getActivityId();
        Long userId = request.getUserId();
        int quantity = request.getQuantity();

        // 1. 本地内存快速判断是否售罄（避免无效请求打到 Redis）
        if (Boolean.TRUE.equals(localStockEmptyMap.get(activityId))) {
            throw new BusinessException(ResultCode.SECKILL_STOCK_EMPTY);
        }

        // 2. 验证幂等Token（防重复提交）
        String tokenKey = RedisKeyConstant.SECKILL_TOKEN_PREFIX + request.getIdempotentToken();
        String tokenVal = redisTemplate.opsForValue().get(tokenKey);
        if (tokenVal == null) {
            throw new BusinessException("Token无效或已过期，请重新获取");
        }
        // Token 一次性消费
        Boolean deleted = redisTemplate.delete(tokenKey);
        if (!Boolean.TRUE.equals(deleted)) {
            // 已被消费（并发场景）
            throw new BusinessException(ResultCode.SECKILL_REPEATED);
        }

        // 3. 执行 Lua 原子脚本：扣减库存 + 防重复购买
        String stockKey = RedisKeyConstant.SECKILL_STOCK_PREFIX + activityId;
        String boughtKey = RedisKeyConstant.SECKILL_BOUGHT_SET_PREFIX + activityId;

        Long result = redisTemplate.execute(
                seckillScript,
                Arrays.asList(stockKey, boughtKey),
                String.valueOf(userId),
                String.valueOf(quantity)
        );

        if (result == null || result == -1L) {
            // 库存不足，标记本地内存
            localStockEmptyMap.put(activityId, true);
            throw new BusinessException(ResultCode.SECKILL_STOCK_EMPTY);
        }
        if (result == -2L) {
            throw new BusinessException(ResultCode.SECKILL_REPEATED);
        }

        // 4. 构建 MQ 消息（获取活动价格快照）
        // 实际生产中应从缓存获取，此处模拟
        SeckillOrderMessage message = SeckillOrderMessage.builder()
                .userId(userId)
                .activityId(activityId)
                .productId(getProductIdFromCache(activityId))
                .seckillPrice(getSeckillPriceFromCache(activityId))
                .quantity(quantity)
                .idempotentToken(IdGenerator.nextOrderNo())
                .timestamp(System.currentTimeMillis())
                .build();

        // 5. 发送 MQ 消息
        String destination = MQConstant.SECKILL_ORDER_TOPIC + ":" + MQConstant.SECKILL_ORDER_TAG;
        rocketMQTemplate.send(destination, MessageBuilder.withPayload(message).build());

        // 6. 缓存排队状态（-1=失败，0=排队中，1=成功）
        String resultKey = "seckill:result:" + activityId + ":" + userId;
        redisTemplate.opsForValue().set(resultKey, "0", 30, TimeUnit.MINUTES);

        log.info("秒杀请求入队: userId={}, activityId={}, token={}", userId, activityId, message.getIdempotentToken());
        return message.getIdempotentToken();
    }

    @Override
    public int querySeckillResult(Long userId, Long activityId) {
        String resultKey = "seckill:result:" + activityId + ":" + userId;
        String val = redisTemplate.opsForValue().get(resultKey);
        if (val == null) return -1;
        return Integer.parseInt(val);
    }

    // ==================== 私有辅助方法 ====================

    private Long getProductIdFromCache(Long activityId) {
        // 实际应从 Redis activity 缓存中取
        String key = RedisKeyConstant.SECKILL_ACTIVITY_PREFIX + activityId + ":productId";
        String val = redisTemplate.opsForValue().get(key);
        return val != null ? Long.parseLong(val) : 0L;
    }

    private BigDecimal getSeckillPriceFromCache(Long activityId) {
        String key = RedisKeyConstant.SECKILL_ACTIVITY_PREFIX + activityId + ":price";
        String val = redisTemplate.opsForValue().get(key);
        return val != null ? new BigDecimal(val) : BigDecimal.ZERO;
    }
}
