package com.blog.gymserver.utils;

import com.blog.exception.BusinessException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
微信小程序服务端接口调用
 */

@Slf4j
@Component
public class WxApiClient {
    private static final String CODE2SESSION_URL = "https://api.weixin.qq.com/sns/jscode2session";
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String appid;
    private final String secret;

    public WxApiClient(RestClient.Builder builder,
                       ObjectMapper objectMapper,
                       @Value("${gym.wx.appid}") String appid,
                       @Value("${gym.wx.secret}") String secret) {
        this.restClient = builder.build();
        this.objectMapper = objectMapper;
        this.appid = appid;
        this.secret = secret;
    }
    public WxSession code2Session(String code) {
        String body = restClient.get()
                .uri(CODE2SESSION_URL + "?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code",
                        appid, secret, code)
                .retrieve()
                .body(String.class);
        WxSession session;
        try {
            session = objectMapper.readValue(body, WxSession.class);
        } catch (JsonProcessingException e) {
            log.error("微信 code2session 响应解析失败：{}", body, e);
            throw new BusinessException("微信登陆服务异常,请稍后重试");
        }
        if (session.getErrcode() != null && session.getErrcode() != 0) {
            log.warn("微信 code2session 失败：errcode={}, errmsg={}", session.getErrcode(), session.getErrmsg());
            throw new BusinessException("微信登录失败：" + session.getErrmsg());
        }
        if (session.getOpenid() == null || session.getOpenid().isBlank()) {
            throw new BusinessException("微信登录失败：未获取到 openid");
        }
        log.info("微信 code2session 成功，openid={}", session.getOpenid());
        return session;
    }

}
