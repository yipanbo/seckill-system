package com.seckill.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 用户登录请求
 */
@Data
public class UserLoginDTO {

    @NotBlank(message = "用户名/手机号不能为空")
    private String account;  // 支持用户名或手机号

    @NotBlank(message = "密码不能为空")
    private String password;
}
