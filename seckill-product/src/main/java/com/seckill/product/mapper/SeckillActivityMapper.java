package com.seckill.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.seckill.product.entity.SeckillActivity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SeckillActivityMapper extends BaseMapper<SeckillActivity> {

    /**
     * 扣减库存（乐观锁，防止超卖）
     */
    @Update("UPDATE t_seckill_activity SET remaining_stock = remaining_stock - #{quantity} " +
            "WHERE id = #{activityId} AND remaining_stock >= #{quantity} AND deleted = 0")
    int deductStock(@Param("activityId") Long activityId, @Param("quantity") int quantity);

    /**
     * 回滚库存
     */
    @Update("UPDATE t_seckill_activity SET remaining_stock = remaining_stock + #{quantity} " +
            "WHERE id = #{activityId} AND deleted = 0")
    int rollbackStock(@Param("activityId") Long activityId, @Param("quantity") int quantity);
}
