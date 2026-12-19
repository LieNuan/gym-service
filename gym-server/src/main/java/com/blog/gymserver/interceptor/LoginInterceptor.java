package com.blog.gymserver.interceptor;

//小程序端登陆校验

import com.blog.constant.RedisKeyConstant;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.gymserver.config.JWTProperties;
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
public class LoginInterceptor implements HandlerInterceptor {
    //token放这个请求头里面
    private static final String TOKEN_HEADER="authorization";

    private final JWTProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //静态资源放行
        if(!(handler instanceof HandlerMethod)){
            return true;
        }
        //取token
        String token = request.getHeader(TOKEN_HEADER);
        if(!StringUtils.hasText(token)){
            throw new BusinessException("请先登录!");
        }
        //取memberId
        Long memberId;
        try{
            Claims claims = JwtUtil.parseJWT(jwtProperties.getSecret(), token);
            Object value = claims.get(JwtUtil.CLAIM_MEMBER_ID);
            if(value==null){
                throw new BusinessException("登陆凭证无效,请重新登录!");
            }
            memberId = Long.valueOf(value.toString());
        }catch (JwtException e){
            log.warn("token解析失败:{}",e.getMessage());
            throw new BusinessException("登陆已过期,请重新登录!");
        }
        String cached = redisTemplate.opsForValue().get(RedisKeyConstant.loginTokenKey(memberId));
        // key 不存在或值和请求带的 token 不一致（重新登录后旧 token 作废）都拦截
        if(StringUtils.isEmpty(cached) || !cached.equals(token)){
            throw new BusinessException("登陆已失效,请重新登录!");
        }
        //写入ThreadLocal
        UserContext.setMemberId(memberId);
        log.info("登录校验通过,memberId:{}",memberId);
        return true;
    }
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        UserContext.clear();
    }
}
