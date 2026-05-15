package com.seckill.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

/**
 * 限流 Key 解析器配置
 */
@Configuration
public class RateLimiterConfig {

    /**
     * 基于 IP 的限流 Key
     */
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            String ip = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (ip == null || ip.isBlank()) {
                ip = exchange.getRequest().getRemoteAddress() != null
                        ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                        : "unknown";
            }
            return Mono.just(ip);
        };
    }

    /**
     * 基于用户ID的限流 Key（需先过鉴权过滤器注入 X-User-Id 头）
     */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if (userId == null || userId.isBlank()) {
                // 未登录时退化为 IP 限流
                String ip = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
                if (ip == null) {
                    ip = exchange.getRequest().getRemoteAddress() != null
                            ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                            : "unknown";
                }
                return Mono.just("ip:" + ip);
            }
            return Mono.just("user:" + userId);
        };
    }
}
