package com.seckill.seckill.service;

import com.seckill.seckill.dto.SeckillRequest;

/**
 * 秒杀服务接口
 */
public interface SeckillService {

    /**
     * 获取秒杀幂等Token（用户下单前调用）
     */
    String getIdempotentToken(Long activityId, Long userId);

    /**
     * 执行秒杀
     * @return 订单流水号（异步处理，先返回流水号）
     */
    String doSeckill(SeckillRequest request);

    /**
     * 查询秒杀结果（轮询用）
     * 0=排队中 1=成功 -1=失败
     */
    int querySeckillResult(Long userId, Long activityId);
}
