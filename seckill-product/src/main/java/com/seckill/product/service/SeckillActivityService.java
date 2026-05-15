package com.seckill.product.service;

import com.seckill.product.dto.SeckillActivityVO;
import com.seckill.product.entity.SeckillActivity;

import java.util.List;

public interface SeckillActivityService {

    /**
     * 获取进行中的秒杀活动列表
     */
    List<SeckillActivityVO> listActiveActivities();

    /**
     * 获取秒杀活动详情
     */
    SeckillActivityVO getActivityDetail(Long activityId);

    /**
     * 预热活动数据到Redis
     */
    void warmUpActivity(Long activityId);

    /**
     * 预热所有活动
     */
    void warmUpAllActivities();
}
