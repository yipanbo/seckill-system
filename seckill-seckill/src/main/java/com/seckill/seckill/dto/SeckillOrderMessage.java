package com.seckill.seckill.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 秒杀下单 MQ 消息体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillOrderMessage implements Serializable {

    /** 用户ID */
    private Long userId;

    /** 秒杀活动ID */
    private Long activityId;

    /** 商品ID */
    private Long productId;

    /** 秒杀价格快照 */
    private BigDecimal seckillPrice;

    /** 购买数量 */
    private Integer quantity;

    /** 幂等Token（防重复提交） */
    private String idempotentToken;

    /** 消息发送时间戳 */
    private Long timestamp;
}
