package com.blog.constant;

//统一定义redis 的 key

public class RedisKeyConstant {
    private static final String APP_CACHE_PREFIX = "app:cache:";

    //小程序免登录页面缓存，按业务+参数共享，30 分钟自动过期
    public static String appCacheKey(String biz,String param){
        return APP_CACHE_PREFIX+biz+":"+param;
    }

    private static final String LOGIN_TOKEN_PREFIX = "login:token:";
    // 管理端登录态与小程序端 key 前缀分开，互不干扰，也避免两端 token 串用
    private static final String ADMIN_TOKEN_PREFIX = "admin:token:";
    private RedisKeyConstant() {}

    public static String loginTokenKey(Long memberId) {
        return LOGIN_TOKEN_PREFIX + memberId;
    }

    public static String adminTokenKey(Long adminId) {
        return ADMIN_TOKEN_PREFIX + adminId;
    }

}
