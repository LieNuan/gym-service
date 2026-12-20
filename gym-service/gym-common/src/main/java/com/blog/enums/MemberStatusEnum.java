package com.blog.enums;

import lombok.Getter;

/**
 * 会员状态：与 t_member.status 对应
 */
@Getter
public enum MemberStatusEnum {

    NORMAL(0, "正常"),
    FROZEN(1, "冻结"),
    EXPIRED(2, "过期"),
    CANCELLED(3, "注销");

    private final Integer code;
    private final String desc;

    MemberStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (MemberStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
