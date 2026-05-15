package com.seckill.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.seckill.common.constant.RedisKeyConstant;
import com.seckill.common.exception.BusinessException;
import com.seckill.common.utils.IdGenerator;
import com.seckill.order.entity.SeckillOrder;
import com.seckill.order.mapper.SeckillOrderMapper;
import com.seckill.order.service.OrderService;
import com.seckill.seckill.dto.SeckillOrderMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 订单服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final SeckillOrderMapper orderMapper;
    private final StringRedisTemplate redisTemplate;
    private final RedissonClient redissonClient;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SeckillOrder createOrder(SeckillOrderMessage message) {
        Long userId = message.getUserId();
        Long activityId = message.getActivityId();

        // 分布式锁防并发（同一用户同一活动只处理一次）
        String lockKey = RedisKeyConstant.ORDER_LOCK_PREFIX + userId + ":" + activityId;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            boolean acquired = lock.tryLock(3, 10, TimeUnit.SECONDS);
            if (!acquired) {
                log.warn("获取订单锁失败: userId={}, activityId={}", userId, activityId);
                updateSeckillResult(userId, activityId, -1);
                return null;
            }

            // 幂等检查：检查该用户该活动是否已有订单
            Long existCount = orderMapper.selectCount(
                    new LambdaQueryWrapper<SeckillOrder>()
                            .eq(SeckillOrder::getUserId, userId)
                            .eq(SeckillOrder::getActivityId, activityId)
                            .ne(SeckillOrder::getStatus, -1) // 排除已取消
            );
            if (existCount > 0) {
                log.warn("重复订单，忽略: userId={}, activityId={}", userId, activityId);
                updateSeckillResult(userId, activityId, 1); // 已有订单，视为成功
                return null;
            }

            // 构建订单
            SeckillOrder order = new SeckillOrder();
            order.setOrderNo(IdGenerator.nextOrderNo());
            order.setUserId(userId);
            order.setActivityId(activityId);
            order.setProductId(message.getProductId());
            order.setQuantity(message.getQuantity());
            order.setPayAmount(message.getSeckillPrice().multiply(
                    java.math.BigDecimal.valueOf(message.getQuantity())
            ));
            order.setStatus(0); // 待支付
            order.setPayExpireTime(LocalDateTime.now().plusMinutes(15)); // 15分钟支付窗口

            orderMapper.insert(order);

            // 更新秒杀结果为成功
            updateSeckillResult(userId, activityId, 1);

            log.info("订单创建成功: orderNo={}, userId={}, activityId={}",
                    order.getOrderNo(), userId, activityId);
            return order;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            updateSeckillResult(userId, activityId, -1);
            throw new BusinessException("创建订单被中断");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    public List<SeckillOrder> listUserOrders(Long userId) {
        return orderMapper.selectList(
                new LambdaQueryWrapper<SeckillOrder>()
                        .eq(SeckillOrder::getUserId, userId)
                        .orderByDesc(SeckillOrder::getCreateTime)
        );
    }

    @Override
    public SeckillOrder getOrderDetail(String orderNo, Long userId) {
        SeckillOrder order = orderMapper.selectOne(
                new LambdaQueryWrapper<SeckillOrder>()
                        .eq(SeckillOrder::getOrderNo, orderNo)
                        .eq(SeckillOrder::getUserId, userId)
        );
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    /**
     * 定时任务：每分钟扫描并取消超时未支付订单
     */
    @Override
    @Scheduled(cron = "0 * * * * ?")
    @Transactional(rollbackFor = Exception.class)
    public void cancelTimeoutOrders() {
        List<SeckillOrder> timeoutOrders = orderMapper.selectList(
                new LambdaQueryWrapper<SeckillOrder>()
                        .eq(SeckillOrder::getStatus, 0)
                        .lt(SeckillOrder::getPayExpireTime, LocalDateTime.now())
        );

        for (SeckillOrder order : timeoutOrders) {
            // 取消订单
            orderMapper.update(null, new LambdaUpdateWrapper<SeckillOrder>()
                    .eq(SeckillOrder::getId, order.getId())
                    .eq(SeckillOrder::getStatus, 0) // 乐观锁
                    .set(SeckillOrder::getStatus, -1)
            );

            // 回滚 Redis 库存
            String stockKey = RedisKeyConstant.SECKILL_STOCK_PREFIX + order.getActivityId();
            redisTemplate.opsForValue().increment(stockKey, order.getQuantity());

            // 移除已购记录（允许再次参与，但实际业务可能不需要）
            // redisTemplate.opsForSet().remove(boughtKey, order.getUserId().toString());

            log.info("超时订单已取消，库存已回滚: orderNo={}", order.getOrderNo());
        }
    }

    private void updateSeckillResult(Long userId, Long activityId, int result) {
        String resultKey = "seckill:result:" + activityId + ":" + userId;
        redisTemplate.opsForValue().set(resultKey, String.valueOf(result), 30, TimeUnit.MINUTES);
    }
}
