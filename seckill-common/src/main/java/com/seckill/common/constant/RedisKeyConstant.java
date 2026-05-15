package com.seckill.common.constant;

/**
 * Redis Key 常量
 */
public interface RedisKeyConstant {

    // ========== 用户相关 ==========
    /** 用户Token前缀，后跟userId */
    String USER_TOKEN_PREFIX = "seckill:user:token:";
    /** 用户信息缓存，后跟userId */
    String USER_INFO_PREFIX = "seckill:user:info:";

    // ========== 秒杀活动相关 ==========
    /** 秒杀活动信息缓存，后跟activityId */
    String SECKILL_ACTIVITY_PREFIX = "seckill:activity:";
    /** 秒杀库存，后跟activityId */
    String SECKILL_STOCK_PREFIX = "seckill:stock:";
    /** 秒杀已购用户SET，后跟activityId */
    String SECKILL_BOUGHT_SET_PREFIX = "seckill:bought:";
    /** 秒杀请求幂等Token，后跟token */
    String SECKILL_TOKEN_PREFIX = "seckill:token:";
    /** 用户秒杀限流，后跟activityId:userId */
    String SECKILL_USER_LIMIT_PREFIX = "seckill:user:limit:";

    // ========== 商品相关 ==========
    /** 商品信息缓存，后跟productId */
    String PRODUCT_INFO_PREFIX = "seckill:product:";
    /** 商品列表缓存 */
    String PRODUCT_LIST_KEY = "seckill:product:list";

    // ========== 分布式锁 ==========
    /** 秒杀分布式锁，后跟activityId */
    String SECKILL_LOCK_PREFIX = "seckill:lock:activity:";
    /** 订单创建锁，后跟userId:activityId */
    String ORDER_LOCK_PREFIX = "seckill:lock:order:";
}
