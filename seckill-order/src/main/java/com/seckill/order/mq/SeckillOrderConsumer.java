package com.seckill.order.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seckill.common.constant.MQConstant;
import com.seckill.order.service.OrderService;
import com.seckill.seckill.dto.SeckillOrderMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 秒杀订单 MQ 消费者
 * 消费秒杀服务发来的消息，创建真实订单
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = MQConstant.SECKILL_ORDER_TOPIC,
        selectorExpression = MQConstant.SECKILL_ORDER_TAG,
        consumerGroup = MQConstant.ORDER_CONSUMER_GROUP
)
@RequiredArgsConstructor
public class SeckillOrderConsumer implements RocketMQListener<String> {

    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    @Override
    public void onMessage(String message) {
        log.info("收到秒杀订单消息: {}", message);
        try {
            SeckillOrderMessage orderMessage = objectMapper.readValue(message, SeckillOrderMessage.class);
            orderService.createOrder(orderMessage);
        } catch (Exception e) {
            log.error("处理秒杀订单消息失败: {}", message, e);
            // 抛出异常触发 RocketMQ 重试
            throw new RuntimeException("处理秒杀订单失败", e);
        }
    }
}
