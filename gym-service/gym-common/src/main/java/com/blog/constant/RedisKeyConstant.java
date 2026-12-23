package com.blog.constant;

//统一定义redis 的 key

public class RedisKeyConstant {
    private static final String APP_CACHE_PREFIX = "app:cache:";

    //小程序免登录页面缓存，按业务+参数共享，30 分钟自动过期
    public static String appCacheKey(String biz,String param){
        return APP_CACHE_PREFIX+biz+":"+param;
    }

    //某类业务缓存的统一前缀，数据变更时按前缀批量清理
    public static String appCacheKeyPrefix(String biz){
        return APP_CACHE_PREFIX+biz+":";
    }

    //会员某天已预约排期缓存的 key：app:cache:booking:booked:{memberId}:{date}
    public static String bookingBookedKey(Long memberId,String date){
        return bookingBookedKeyPrefix(memberId)+date;
    }

    //清理某会员已预约排期缓存的前缀
    public static String bookingBookedKeyPrefix(Long memberId){
        return appCacheKeyPrefix("booking:booked:"+memberId);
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

    private static final String AI_MEMORY_PREFIX = "ai:memory:";

    //会员某次会话的ai对话记忆"ai:memory:{memberId}:{sessionId}"
    public static String aiMemoryKey(Long memberId, String sessionId) {
        return AI_MEMORY_PREFIX + memberId + ":" + sessionId;
    }
}
