package com.seckill.seckill.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.seckill.common.result.Result;
import com.seckill.common.result.ResultCode;
import com.seckill.seckill.dto.SeckillRequest;
import com.seckill.seckill.service.SeckillService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 秒杀控制器
 */
@Tag(name = "秒杀接口", description = "秒杀核心流程")
@Slf4j
@RestController
@RequestMapping("/seckill")
@RequiredArgsConstructor
public class SeckillController {

    private final SeckillService seckillService;

    @Operation(summary = "获取秒杀幂等Token（下单前调用）")
    @GetMapping("/token/{activityId}/{userId}")
    public Result<String> getToken(@PathVariable Long activityId, @PathVariable Long userId) {
        return Result.success(seckillService.getIdempotentToken(activityId, userId));
    }

    @Operation(summary = "执行秒杀下单")
    @PostMapping("/do")
    @SentinelResource(value = "seckill-do", blockHandler = "seckillBlock")
    public Result<String> doSeckill(@Valid @RequestBody SeckillRequest request) {
        String orderToken = seckillService.doSeckill(request);
        return Result.success("秒杀请求已提交，正在处理...", orderToken);
    }

    @Operation(summary = "查询秒杀结果（轮询）")
    @GetMapping("/result/{activityId}/{userId}")
    public Result<Integer> querySeckillResult(
            @PathVariable Long activityId,
            @PathVariable Long userId) {
        int result = seckillService.querySeckillResult(userId, activityId);
        String msg = switch (result) {
            case 0 -> "排队中，请稍候...";
            case 1 -> "秒杀成功，订单已生成！";
            default -> "秒杀失败";
        };
        return Result.success(msg, result);
    }

    /**
     * Sentinel 限流降级处理
     */
    public Result<String> seckillBlock(SeckillRequest request, BlockException ex) {
        log.warn("秒杀请求被限流: activityId={}, userId={}", request.getActivityId(), request.getUserId());
        return Result.fail(ResultCode.SECKILL_SYSTEM_BUSY);
    }
}
