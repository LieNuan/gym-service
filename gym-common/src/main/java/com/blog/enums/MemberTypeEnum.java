package com.blog.enums;

import lombok.Getter;

/**
 * 会员类型：与 t_member.member_type 对应
 */
@Getter
public enum MemberTypeEnum {

    NONE(0, "非会员"),
    MONTH(1, "月卡"),
    QUARTER(2, "季卡"),
    YEAR(3, "年卡");

    private final Integer code;
    private final String desc;

    MemberTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (MemberTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
