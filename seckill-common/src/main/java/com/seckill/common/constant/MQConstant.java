package com.seckill.common.constant;

/**
 * RocketMQ 常量
 */
public interface MQConstant {

    // ========== Topic ==========
    String SECKILL_ORDER_TOPIC = "seckill-order-topic";
    String ORDER_PAY_TOPIC = "order-pay-topic";
    String ORDER_CANCEL_TOPIC = "order-cancel-topic";

    // ========== Tag ==========
    String SECKILL_ORDER_TAG = "seckill-order";
    String ORDER_TIMEOUT_TAG = "order-timeout";

    // ========== ConsumerGroup ==========
    String ORDER_CONSUMER_GROUP = "seckill-order-consumer-group";
    String CANCEL_CONSUMER_GROUP = "seckill-cancel-consumer-group";
}
