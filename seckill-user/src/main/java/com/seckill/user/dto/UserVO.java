package com.seckill.user.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 用户信息响应VO
 */
@Data
@Builder
public class UserVO {
    private Long userId;
    private String username;
    private String mobile;
    private String nickname;
    private String avatar;
    private String token;
}
