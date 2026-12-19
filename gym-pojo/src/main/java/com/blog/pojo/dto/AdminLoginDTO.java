package com.blog.pojo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理员登录入参
 */
@Data
public class AdminLoginDTO implements Serializable {

    /** 登录账号 */
    @NotBlank(message = "账号不能为空")
    @Size(max = 32, message = "账号不能超过32个字符")
    private String username;

    /** 密码，明文传输由 HTTPS 保证，库里只存 BCrypt 哈希 */
    @NotBlank(message = "密码不能为空")
    @Size(max = 64, message = "密码不能超过64个字符")
    private String password;
}
