package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 后台管理员实体，对应表 t_admin_user
 * 注意：t_admin_user 没有 deleted 列，不能声明 deleted 字段，否则全局逻辑删除会拼出不存在的列
 */
@Data
public class AdminUser implements Serializable {

    /** 主键ID */
    private Long id;

    /** 登录账号 */
    private String username;

    /** BCrypt 加密后的密码 */
    private String password;

    /** 显示姓名 */
    private String nickname;

    /** 状态：0启用 1禁用 */
    private Integer status;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
