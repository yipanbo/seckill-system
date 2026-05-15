package com.seckill.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.seckill.common.constant.RedisKeyConstant;
import com.seckill.common.exception.BusinessException;
import com.seckill.common.result.ResultCode;
import com.seckill.common.utils.JwtUtils;
import com.seckill.user.dto.UserLoginDTO;
import com.seckill.user.dto.UserRegisterDTO;
import com.seckill.user.dto.UserVO;
import com.seckill.user.entity.User;
import com.seckill.user.mapper.UserMapper;
import com.seckill.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final StringRedisTemplate redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(UserRegisterDTO dto) {
        // 1. 检查用户名是否存在
        Long usernameCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername())
        );
        if (usernameCount > 0) {
            throw new BusinessException(ResultCode.USER_ALREADY_EXIST);
        }

        // 2. 检查手机号是否存在
        Long mobileCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getMobile, dto.getMobile())
        );
        if (mobileCount > 0) {
            throw new BusinessException("该手机号已注册");
        }

        // 3. 构建用户对象
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setMobile(dto.getMobile());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        user.setStatus(1);

        userMapper.insert(user);
        log.info("用户注册成功: userId={}, username={}", user.getId(), user.getUsername());

        // 4. 注册成功后自动登录
        String token = JwtUtils.generateToken(user.getId(), user.getUsername());
        cacheUserToken(user.getId(), token);

        return buildUserVO(user, token);
    }

    @Override
    public UserVO login(UserLoginDTO dto) {
        // 1. 查询用户（支持用户名和手机号登录）
        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                        .eq(User::getUsername, dto.getAccount())
                        .or()
                        .eq(User::getMobile, dto.getAccount())
        );

        if (user == null) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // 2. 验证密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_ERROR);
        }

        // 3. 检查状态
        if (user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }

        // 4. 生成Token并缓存
        String token = JwtUtils.generateToken(user.getId(), user.getUsername());
        cacheUserToken(user.getId(), token);

        log.info("用户登录成功: userId={}, username={}", user.getId(), user.getUsername());
        return buildUserVO(user, token);
    }

    @Override
    public void logout(Long userId) {
        redisTemplate.delete(RedisKeyConstant.USER_TOKEN_PREFIX + userId);
        redisTemplate.delete(RedisKeyConstant.USER_INFO_PREFIX + userId);
        log.info("用户退出登录: userId={}", userId);
    }

    @Override
    public UserVO getUserInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        return buildUserVO(user, null);
    }

    private void cacheUserToken(Long userId, String token) {
        // Token缓存7天，与JWT过期时间一致
        redisTemplate.opsForValue().set(
                RedisKeyConstant.USER_TOKEN_PREFIX + userId,
                token,
                7, TimeUnit.DAYS
        );
    }

    private UserVO buildUserVO(User user, String token) {
        return UserVO.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .mobile(user.getMobile())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .token(token)
                .build();
    }
}
