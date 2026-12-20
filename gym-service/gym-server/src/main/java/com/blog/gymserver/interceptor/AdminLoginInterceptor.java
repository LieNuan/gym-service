package com.blog.gymserver.interceptor;

//管理端登录校验：JWT 用独立密钥 + Redis 登录态双重校验，与小程序端完全隔离

import com.blog.constant.RedisKeyConstant;
import com.blog.exception.BusinessException;
import com.blog.gymserver.config.AdminJWTProperties;
import com.blog.gymserver.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminLoginInterceptor implements HandlerInterceptor {

    //管理端token放这个请求头里，与小程序端的 authorization 头区分开
    private static final String ADMIN_TOKEN_HEADER = "admin-token";

    private final AdminJWTProperties adminJwtProperties;

    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //静态资源放行
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String token = request.getHeader(ADMIN_TOKEN_HEADER);
        if (!StringUtils.hasText(token)) {
            throw new BusinessException("请先登录!");
        }
        Long adminId;
        try {
            Claims claims = JwtUtil.parseJWT(adminJwtProperties.getSecret(), token);
            Object value = claims.get(JwtUtil.CLAIM_ADMIN_ID);
            if (value == null) {
                throw new BusinessException("登录凭证无效,请重新登录!");
            }
            adminId = Long.valueOf(value.toString());
        } catch (JwtException e) {
            log.warn("管理端token解析失败:{}", e.getMessage());
            throw new BusinessException("登录已过期,请重新登录!");
        }
        String cached = redisTemplate.opsForValue().get(RedisKeyConstant.adminTokenKey(adminId));
        // key 不存在或值和请求带的 token 不一致（重新登录后旧 token 作废）都拦截
        if (StringUtils.isEmpty(cached) || !cached.equals(token)) {
            throw new BusinessException("登录已失效,请重新登录!");
        }
        log.info("管理端登录校验通过,adminId:{}", adminId);
        return true;
    }
}
