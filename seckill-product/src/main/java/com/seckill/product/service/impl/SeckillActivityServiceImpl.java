package com.seckill.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.seckill.common.constant.RedisKeyConstant;
import com.seckill.common.exception.BusinessException;
import com.seckill.common.result.ResultCode;
import com.seckill.product.dto.SeckillActivityVO;
import com.seckill.product.entity.Product;
import com.seckill.product.entity.SeckillActivity;
import com.seckill.product.mapper.ProductMapper;
import com.seckill.product.mapper.SeckillActivityMapper;
import com.seckill.product.service.SeckillActivityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 秒杀活动服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeckillActivityServiceImpl implements SeckillActivityService {

    private final SeckillActivityMapper activityMapper;
    private final ProductMapper productMapper;
    private final StringRedisTemplate redisTemplate;

    @Override
    public List<SeckillActivityVO> listActiveActivities() {
        LocalDateTime now = LocalDateTime.now();
        List<SeckillActivity> activities = activityMapper.selectList(
                new LambdaQueryWrapper<SeckillActivity>()
                        .eq(SeckillActivity::getStatus, 1)
                        .le(SeckillActivity::getStartTime, now)
                        .ge(SeckillActivity::getEndTime, now)
                        .orderByDesc(SeckillActivity::getCreateTime)
        );
        return activities.stream()
                .map(this::buildVO)
                .collect(Collectors.toList());
    }

    @Override
    public SeckillActivityVO getActivityDetail(Long activityId) {
        SeckillActivity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException("秒杀活动不存在");
        }
        return buildVO(activity);
    }

    @Override
    public void warmUpActivity(Long activityId) {
        SeckillActivity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            log.warn("活动不存在，无法预热: activityId={}", activityId);
            return;
        }

        String stockKey = RedisKeyConstant.SECKILL_STOCK_PREFIX + activityId;
        // 只有库存 Key 不存在时才初始化（防止重复预热覆盖已扣减的库存）
        Boolean absent = redisTemplate.opsForValue().setIfAbsent(
                stockKey,
                String.valueOf(activity.getRemainingStock()),
                24, TimeUnit.HOURS
        );
        if (Boolean.TRUE.equals(absent)) {
            log.info("活动预热完成: activityId={}, stock={}", activityId, activity.getRemainingStock());
        }
    }

    /**
     * 定时预热：每小时检查并预热即将开始的活动
     */
    @Override
    @Scheduled(cron = "0 0 * * * ?")
    public void warmUpAllActivities() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourLater = now.plusHours(1);

        List<SeckillActivity> activities = activityMapper.selectList(
                new LambdaQueryWrapper<SeckillActivity>()
                        .in(SeckillActivity::getStatus, 0, 1)
                        .ge(SeckillActivity::getEndTime, now)
                        .le(SeckillActivity::getStartTime, oneHourLater)
        );

        activities.forEach(a -> warmUpActivity(a.getId()));
        log.info("批量预热完成，共预热 {} 个活动", activities.size());
    }

    private SeckillActivityVO buildVO(SeckillActivity activity) {
        Product product = productMapper.selectById(activity.getProductId());

        BigDecimal discountRate = BigDecimal.ZERO;
        if (product != null && product.getOriginalPrice().compareTo(BigDecimal.ZERO) > 0) {
            discountRate = activity.getSeckillPrice()
                    .divide(product.getOriginalPrice(), 2, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.TEN);
        }

        return SeckillActivityVO.builder()
                .activityId(activity.getId())
                .activityName(activity.getActivityName())
                .productId(activity.getProductId())
                .productName(product != null ? product.getName() : "")
                .productImage(product != null ? product.getImage() : "")
                .originalPrice(product != null ? product.getOriginalPrice() : BigDecimal.ZERO)
                .seckillPrice(activity.getSeckillPrice())
                .discountRate(discountRate + "折")
                .totalStock(activity.getTotalStock())
                .remainingStock(activity.getRemainingStock())
                .limitPerUser(activity.getLimitPerUser())
                .startTime(activity.getStartTime())
                .endTime(activity.getEndTime())
                .status(activity.getStatus())
                .soldOut(activity.getRemainingStock() <= 0)
                .build();
    }
}
