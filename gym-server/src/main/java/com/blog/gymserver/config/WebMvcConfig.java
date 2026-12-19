package com.blog.gymserver.config;

import com.blog.gymserver.interceptor.LoginInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 层配置：注册拦截器
 * 用 implements WebMvcConfigurer，不要继承 WebMvcConfigurationSupport，否则 Boot 的 MVC 自动配置会失效
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                // 只管小程序端，后台接口暂不鉴权
                .addPathPatterns("/api/app/**")
                // 登录接口必须放行，否则永远登不进来
                .excludePathPatterns("/api/app/auth/login")
                // 课程排期列表免登录可见，未登录用户也能浏览课程页
                .excludePathPatterns("/api/app/courses");
    }
}
