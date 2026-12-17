package com.blog.gymserver.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Data
@Component
@ConfigurationProperties(prefix = "gym.jwt")
public class JWTProperties {
    //签名密钥
    private String secret;
    //token有效期
    private Duration expire;

}
