package com.seckill.order.controller;

import com.seckill.common.result.Result;
import com.seckill.order.entity.SeckillOrder;
import com.seckill.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 订单控制器
 */
@Tag(name = "订单接口", description = "订单查询")
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "获取用户订单列表")
    @GetMapping("/list/{userId}")
    public Result<List<SeckillOrder>> listOrders(@PathVariable Long userId) {
        return Result.success(orderService.listUserOrders(userId));
    }

    @Operation(summary = "获取订单详情")
    @GetMapping("/{orderNo}/{userId}")
    public Result<SeckillOrder> getOrderDetail(
            @PathVariable String orderNo,
            @PathVariable Long userId) {
        return Result.success(orderService.getOrderDetail(orderNo, userId));
    }
}
