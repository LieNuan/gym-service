package com.blog.pojo.vo;

import lombok.Data;

//小程序登陆返回
@Data
public class MemberLoginVO {
    //令牌,每次请求携带
    private String token;

    //会员id
    private Long memberId;

    //会员昵称
    private String nickname;

    //头像地址
    private String avatarUrl;
}
