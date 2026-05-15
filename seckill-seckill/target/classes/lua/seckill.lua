-- 秒杀核心 Lua 脚本（原子操作，保证并发安全）
-- KEYS[1]: 库存 Key  seckill:stock:{activityId}
-- KEYS[2]: 已购用户集合 Key  seckill:bought:{activityId}
-- ARGV[1]: 用户ID
-- ARGV[2]: 购买数量
-- 返回值: 0=成功 -1=库存不足 -2=重复购买

-- 检查是否重复购买
local bought = redis.call('SISMEMBER', KEYS[2], ARGV[1])
if bought == 1 then
    return -2
end

-- 获取当前库存
local stock = tonumber(redis.call('GET', KEYS[1]))
if stock == nil then
    return -1
end

-- 检查库存是否充足
local quantity = tonumber(ARGV[2])
if stock < quantity then
    return -1
end

-- 扣减库存
redis.call('DECRBY', KEYS[1], quantity)

-- 记录已购用户（24小时过期）
redis.call('SADD', KEYS[2], ARGV[1])
redis.call('EXPIRE', KEYS[2], 86400)

return 0
