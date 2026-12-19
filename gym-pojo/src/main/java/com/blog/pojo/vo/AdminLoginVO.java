package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 管理员登录结果
 */
@Data
public class AdminLoginVO implements Serializable {

    /** 管理员ID */
    private Long adminId;

    /** 登录账号 */
    private String username;

    /** 显示姓名 */
    private String nickname;

    /** 后台 token，后续请求放 admin-token 请求头 */
    private String token;
}
