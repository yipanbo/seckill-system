package com.seckill.user.service;

import com.seckill.user.dto.UserLoginDTO;
import com.seckill.user.dto.UserRegisterDTO;
import com.seckill.user.dto.UserVO;

public interface UserService {

    /**
     * 用户注册
     */
    UserVO register(UserRegisterDTO dto);

    /**
     * 用户登录
     */
    UserVO login(UserLoginDTO dto);

    /**
     * 退出登录
     */
    void logout(Long userId);

    /**
     * 获取用户信息
     */
    UserVO getUserInfo(Long userId);
}
