-- =====================================================
-- 秒杀系统数据库初始化脚本
-- =====================================================

-- 用户库
CREATE DATABASE IF NOT EXISTS seckill_user DEFAULT CHARACTER SET utf8mb4;
USE seckill_user;

DROP TABLE IF EXISTS t_user;
CREATE TABLE t_user (
    id          BIGINT       NOT NULL COMMENT '用户ID（雪花）',
    username    VARCHAR(50)  NOT NULL COMMENT '用户名',
    mobile      VARCHAR(11)  NOT NULL COMMENT '手机号',
    password    VARCHAR(100) NOT NULL COMMENT '密码（BCrypt）',
    nickname    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(200) DEFAULT NULL COMMENT '头像URL',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-正常',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_mobile (mobile)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- =====================================================
-- 商品库
CREATE DATABASE IF NOT EXISTS seckill_product DEFAULT CHARACTER SET utf8mb4;
USE seckill_product;

DROP TABLE IF EXISTS t_product;
CREATE TABLE t_product (
    id             BIGINT         NOT NULL COMMENT '商品ID',
    name           VARCHAR(100)   NOT NULL COMMENT '商品名称',
    description    TEXT           DEFAULT NULL COMMENT '商品描述',
    image          VARCHAR(200)   DEFAULT NULL COMMENT '商品图片',
    original_price DECIMAL(10, 2) NOT NULL COMMENT '原价',
    stock          INT            NOT NULL DEFAULT 0 COMMENT '普通库存',
    status         TINYINT        NOT NULL DEFAULT 1 COMMENT '0-下架，1-上架',
    create_time    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted        TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

DROP TABLE IF EXISTS t_seckill_activity;
CREATE TABLE t_seckill_activity (
    id              BIGINT         NOT NULL COMMENT '活动ID',
    product_id      BIGINT         NOT NULL COMMENT '关联商品ID',
    activity_name   VARCHAR(100)   NOT NULL COMMENT '活动名称',
    seckill_price   DECIMAL(10, 2) NOT NULL COMMENT '秒杀价格',
    total_stock     INT            NOT NULL COMMENT '秒杀总库存',
    remaining_stock INT            NOT NULL COMMENT '剩余库存',
    limit_per_user  INT            NOT NULL DEFAULT 1 COMMENT '每人限购数量',
    start_time      DATETIME       NOT NULL COMMENT '开始时间',
    end_time        DATETIME       NOT NULL COMMENT '结束时间',
    status          TINYINT        NOT NULL DEFAULT 0 COMMENT '0-未开始，1-进行中，2-已结束，3-暂停',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_product_id (product_id),
    KEY idx_status_time (status, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀活动表';

-- 测试数据
INSERT INTO t_product VALUES
(1001, 'iPhone 15 Pro 256GB', '苹果最新旗舰', 'https://example.com/iphone15.jpg', 8999.00, 1000, 1, NOW(), NOW(), 0),
(1002, 'MacBook Air M3', '轻薄笔记本电脑', 'https://example.com/macbook.jpg', 9999.00, 500, 1, NOW(), NOW(), 0);

INSERT INTO t_seckill_activity VALUES
(2001, 1001, 'iPhone 15 Pro 秒杀专场', 4999.00, 100, 100, 1,
 DATE_ADD(NOW(), INTERVAL -1 HOUR), DATE_ADD(NOW(), INTERVAL 2 HOUR), 1, NOW(), NOW(), 0),
(2002, 1002, 'MacBook Air 限时秒杀', 5999.00, 50, 50, 1,
 DATE_ADD(NOW(), INTERVAL 1 HOUR), DATE_ADD(NOW(), INTERVAL 3 HOUR), 0, NOW(), NOW(), 0);

-- =====================================================
-- 订单库
CREATE DATABASE IF NOT EXISTS seckill_order DEFAULT CHARACTER SET utf8mb4;
USE seckill_order;

DROP TABLE IF EXISTS t_seckill_order;
CREATE TABLE t_seckill_order (
    id              BIGINT         NOT NULL COMMENT '订单ID',
    order_no        VARCHAR(32)    NOT NULL COMMENT '订单号',
    user_id         BIGINT         NOT NULL COMMENT '用户ID',
    activity_id     BIGINT         NOT NULL COMMENT '秒杀活动ID',
    product_id      BIGINT         NOT NULL COMMENT '商品ID',
    quantity        INT            NOT NULL COMMENT '购买数量',
    pay_amount      DECIMAL(10, 2) NOT NULL COMMENT '实付金额',
    status          TINYINT        NOT NULL DEFAULT 0 COMMENT '0-待支付，1-已支付，2-已发货，3-已完成，-1-已取消',
    pay_expire_time DATETIME       DEFAULT NULL COMMENT '支付截止时间',
    pay_time        DATETIME       DEFAULT NULL COMMENT '支付时间',
    create_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_activity_user (activity_id, user_id),
    KEY idx_status_expire (status, pay_expire_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀订单表';
