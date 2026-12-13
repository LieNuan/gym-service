package com.blog.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 小程序登录入参
 */
@Data
public class MemberLoginDTO implements Serializable {

    /** wx.login 返回的临时凭证，只能使用一次 */
    private String code;

    /** 昵称（授权时携带） */
    private String nickname;

    /** 头像地址（授权时携带） */
    private String avatarUrl;

    /** 性别：0未知 1男 2女 */
    private Integer gender;
}
