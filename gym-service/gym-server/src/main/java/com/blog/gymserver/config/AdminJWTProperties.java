package com.blog.gymserver.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 管理端 JWT 配置，与小程序端 gym.jwt 完全独立：
 * 密钥不同、有效期不同，禁止共用，避免两端身份互认
 */
@Data
@Component
@ConfigurationProperties(prefix = "gym.admin-jwt")
public class AdminJWTProperties {

    /** 管理端签名密钥，必须与小程序端 gym.jwt.secret 不同 */
    private String secret;

    /** 管理端token有效期，后台操作风险高，建议比小程序端短 */
    private Duration expire;
}
