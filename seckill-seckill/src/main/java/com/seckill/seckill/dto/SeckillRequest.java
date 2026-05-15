package com.seckill.seckill.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 秒杀请求
 */
@Data
public class SeckillRequest {

    @NotNull(message = "活动ID不能为空")
    private Long activityId;

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量至少为1")
    @Max(value = 10, message = "单次最多购买10件")
    private Integer quantity;

    /** 幂等Token（前端请求前先获取，防重复提交） */
    @NotNull(message = "幂等Token不能为空")
    private String idempotentToken;
}
