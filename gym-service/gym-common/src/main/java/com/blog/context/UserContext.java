package com.blog.context;

//基于ThreadLocal获取当前会员


public class UserContext {
    private static final ThreadLocal<Long> MEMBER_ID=new ThreadLocal<>();
    private UserContext(){}

    public static void setMemberId(Long memberId) {
        MEMBER_ID.set(memberId);
    }
    public static Long getMemberId() {
        return MEMBER_ID.get();
    }
    // 请求结束时清空当前线程的上下文
    public static void clear() {
        MEMBER_ID.remove();
    }
}
