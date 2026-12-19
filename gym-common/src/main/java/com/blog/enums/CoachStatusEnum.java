package com.blog.enums;

import lombok.Getter;

/**
 * 教练状态：与 t_coach.status 对应
 */
@Getter
public enum CoachStatusEnum {

    ON_JOB(0, "在职"),
    RESIGNED(1, "离职");

    private final Integer code;
    private final String desc;

    CoachStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (CoachStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
