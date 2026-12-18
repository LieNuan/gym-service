package com.blog.constant;

//统一定义redis 的 key

public class RedisKeyConstant {
    private static final String LOGIN_TOKEN_PREFIX = "login:token:";
    private RedisKeyConstant() {}

    public static String loginTokenKey(Long memberId) {
        return LOGIN_TOKEN_PREFIX + memberId;
    }

}
