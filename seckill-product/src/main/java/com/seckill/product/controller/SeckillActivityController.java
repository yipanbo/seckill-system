package com.seckill.product.controller;

import com.seckill.common.result.Result;
import com.seckill.product.dto.SeckillActivityVO;
import com.seckill.product.service.SeckillActivityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 秒杀活动控制器
 */
@Tag(name = "秒杀活动", description = "活动列表、详情查询")
@RestController
@RequestMapping("/activity")
@RequiredArgsConstructor
public class SeckillActivityController {

    private final SeckillActivityService activityService;

    @Operation(summary = "获取进行中的秒杀活动列表")
    @GetMapping("/list")
    public Result<List<SeckillActivityVO>> listActiveActivities() {
        return Result.success(activityService.listActiveActivities());
    }

    @Operation(summary = "获取秒杀活动详情")
    @GetMapping("/{activityId}")
    public Result<SeckillActivityVO> getActivityDetail(@PathVariable Long activityId) {
        return Result.success(activityService.getActivityDetail(activityId));
    }

    @Operation(summary = "手动触发活动预热（管理端）")
    @PostMapping("/warmup/{activityId}")
    public Result<Void> warmUp(@PathVariable Long activityId) {
        activityService.warmUpActivity(activityId);
        return Result.success("预热成功", null);
    }
}
