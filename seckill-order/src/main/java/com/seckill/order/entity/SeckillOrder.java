package com.seckill.order.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀订单实体
 */
@Data
@TableName("t_seckill_order")
public class SeckillOrder {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 订单号 */
    @TableField("order_no")
    private String orderNo;

    /** 用户ID */
    @TableField("user_id")
    private Long userId;

    /** 秒杀活动ID */
    @TableField("activity_id")
    private Long activityId;

    /** 商品ID */
    @TableField("product_id")
    private Long productId;

    /** 购买数量 */
    @TableField("quantity")
    private Integer quantity;

    /** 实付金额（秒杀价 * 数量） */
    @TableField("pay_amount")
    private BigDecimal payAmount;

    /**
     * 订单状态：
     * 0-待支付，1-已支付，2-已发货，3-已完成，-1-已取消
     */
    @TableField("status")
    private Integer status;

    /** 支付截止时间（15分钟内支付） */
    @TableField("pay_expire_time")
    private LocalDateTime payExpireTime;

    /** 支付时间 */
    @TableField("pay_time")
    private LocalDateTime payTime;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
