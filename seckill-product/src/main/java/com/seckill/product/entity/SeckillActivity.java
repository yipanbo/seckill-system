package com.seckill.product.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 秒杀活动实体
 */
@Data
@TableName("t_seckill_activity")
public class SeckillActivity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 关联商品ID */
    @TableField("product_id")
    private Long productId;

    /** 活动名称 */
    @TableField("activity_name")
    private String activityName;

    /** 秒杀价格 */
    @TableField("seckill_price")
    private BigDecimal seckillPrice;

    /** 秒杀库存（总量） */
    @TableField("total_stock")
    private Integer totalStock;

    /** 剩余库存 */
    @TableField("remaining_stock")
    private Integer remainingStock;

    /** 每人限购数量 */
    @TableField("limit_per_user")
    private Integer limitPerUser;

    /** 活动开始时间 */
    @TableField("start_time")
    private LocalDateTime startTime;

    /** 活动结束时间 */
    @TableField("end_time")
    private LocalDateTime endTime;

    /**
     * 活动状态：
     * 0-未开始，1-进行中，2-已结束，3-已暂停
     */
    @TableField("status")
    private Integer status;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
