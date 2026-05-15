package com.seckill.order.service;

import com.seckill.order.entity.SeckillOrder;
import com.seckill.seckill.dto.SeckillOrderMessage;

import java.util.List;

public interface OrderService {

    /**
     * 创建秒杀订单（消费MQ消息调用）
     */
    SeckillOrder createOrder(SeckillOrderMessage message);

    /**
     * 查询用户订单列表
     */
    List<SeckillOrder> listUserOrders(Long userId);

    /**
     * 获取订单详情
     */
    SeckillOrder getOrderDetail(String orderNo, Long userId);

    /**
     * 取消超时订单（回滚库存）
     */
    void cancelTimeoutOrders();
}
