package com.seckill.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.seckill.common.result.Result;
import com.seckill.common.result.ResultCode;
import com.seckill.common.utils.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * 全局 JWT 鉴权过滤器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate reactiveRedisTemplate;
    private final ObjectMapper objectMapper;

    /** 白名单路径（无需鉴权） */
    private static final List<String> WHITE_LIST = Arrays.asList(
            "/user/register",
            "/user/login",
            "/activity/list",
            "/activity/**",
            "/actuator/**",
            "/v3/api-docs/**",
            "/swagger-ui/**"
    );

    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 白名单放行
        if (isWhiteListed(path)) {
            return chain.filter(exchange);
        }

        // 获取 Token
        String token = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        if (token == null || token.isBlank()) {
            return writeErrorResponse(exchange, ResultCode.UNAUTHORIZED);
        }

        // 验证 JWT 签名
        if (!JwtUtils.validateToken(token)) {
            return writeErrorResponse(exchange, ResultCode.TOKEN_INVALID);
        }

        Long userId = JwtUtils.getUserId(token);
        if (userId == null) {
            return writeErrorResponse(exchange, ResultCode.TOKEN_INVALID);
        }

        // 验证 Redis 中 Token 是否有效（支持强制登出）
        String redisKey = "seckill:user:token:" + userId;
        final String finalToken = token;
        return reactiveRedisTemplate.opsForValue().get(redisKey)
                .flatMap(cachedToken -> {
                    if (!finalToken.equals(cachedToken)) {
                        return writeErrorResponse(exchange, ResultCode.TOKEN_EXPIRED);
                    }
                    // 将用户ID透传给下游服务
                    ServerHttpRequest mutatedRequest = request.mutate()
                            .header("X-User-Id", String.valueOf(userId))
                            .header("X-User-Token", finalToken)
                            .build();
                    return chain.filter(exchange.mutate().request(mutatedRequest).build());
                })
                .switchIfEmpty(writeErrorResponse(exchange, ResultCode.TOKEN_EXPIRED));
    }

    @Override
    public int getOrder() {
        return -100; // 最高优先级
    }

    private boolean isWhiteListed(String path) {
        return WHITE_LIST.stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, ResultCode resultCode) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.OK); // 业务层面返回200，code 字段表达状态
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Result<Void> result = Result.fail(resultCode);
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(result);
        } catch (JsonProcessingException e) {
            bytes = "{\"code\":401,\"message\":\"未授权\"}".getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }
}
