package com.seckill.common.utils;

import cn.hutool.core.util.IdUtil;

/**
 * ID 生成工具（雪花算法）
 */
public class IdGenerator {

    private IdGenerator() {}

    /**
     * 生成分布式唯一ID（雪花算法）
     */
    public static long nextId() {
        return IdUtil.getSnowflakeNextId();
    }

    /**
     * 生成短UUID（用于订单号等）
     */
    public static String nextOrderNo() {
        return IdUtil.fastSimpleUUID().toUpperCase();
    }
}
