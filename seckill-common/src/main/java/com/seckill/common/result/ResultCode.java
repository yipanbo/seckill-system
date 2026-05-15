package com.seckill.common.result;

import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),
    UNAUTHORIZED(401, "未授权，请先登录"),
    FORBIDDEN(403, "权限不足"),
    NOT_FOUND(404, "资源不存在"),

    // 用户相关
    USER_NOT_EXIST(1001, "用户不存在"),
    USER_ALREADY_EXIST(1002, "用户已存在"),
    PASSWORD_ERROR(1003, "用户名或密码错误"),
    TOKEN_INVALID(1004, "Token无效或已过期"),
    TOKEN_EXPIRED(1005, "Token已过期，请重新登录"),

    // 商品相关
    PRODUCT_NOT_EXIST(2001, "商品不存在"),
    PRODUCT_OFF_SHELF(2002, "商品已下架"),

    // 秒杀相关
    SECKILL_NOT_START(3001, "秒杀活动尚未开始"),
    SECKILL_ENDED(3002, "秒杀活动已结束"),
    SECKILL_STOCK_EMPTY(3003, "秒杀库存已售罄"),
    SECKILL_REPEATED(3004, "您已参与过该秒杀活动，请勿重复抢购"),
    SECKILL_LIMIT_EXCEEDED(3005, "超出购买限制"),
    SECKILL_SYSTEM_BUSY(3006, "系统繁忙，请稍后重试"),

    // 订单相关
    ORDER_NOT_EXIST(4001, "订单不存在"),
    ORDER_ALREADY_PAID(4002, "订单已支付"),
    ORDER_CANCELLED(4003, "订单已取消"),

    // 参数相关
    PARAM_ERROR(5001, "参数错误"),
    PARAM_MISSING(5002, "必要参数缺失");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
