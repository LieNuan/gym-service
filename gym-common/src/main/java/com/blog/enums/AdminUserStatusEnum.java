package com.blog.enums;

import lombok.Getter;

/**
 * 管理员状态：与 t_admin_user.status 对应
 */
@Getter
public enum AdminUserStatusEnum {

    ENABLED(0, "启用"),
    DISABLED(1, "禁用");

    private final Integer code;
    private final String desc;

    AdminUserStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (AdminUserStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
