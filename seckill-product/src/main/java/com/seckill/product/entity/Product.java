package com.seckill.product.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品实体
 */
@Data
@TableName("t_product")
public class Product {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /** 商品名称 */
    @TableField("name")
    private String name;

    /** 商品描述 */
    @TableField("description")
    private String description;

    /** 商品图片 */
    @TableField("image")
    private String image;

    /** 原价 */
    @TableField("original_price")
    private BigDecimal originalPrice;

    /** 商品库存 */
    @TableField("stock")
    private Integer stock;

    /** 状态：0-下架，1-上架 */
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
