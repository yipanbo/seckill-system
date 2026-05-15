package com.seckill.product.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀活动VO（含商品信息）
 */
@Data
@Builder
public class SeckillActivityVO {
    private Long activityId;
    private String activityName;
    private Long productId;
    private String productName;
    private String productImage;
    private BigDecimal originalPrice;
    private BigDecimal seckillPrice;
    /** 折扣力度（百分比） */
    private String discountRate;
    private Integer totalStock;
    private Integer remainingStock;
    private Integer limitPerUser;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    /** 活动状态：0-未开始，1-进行中，2-已结束 */
    private Integer status;
    /** 是否售罄 */
    private Boolean soldOut;
}
