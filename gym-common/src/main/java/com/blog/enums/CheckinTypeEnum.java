package com.blog.enums;

import lombok.Getter;

/**
 * 签到类型：与 t_checkin.checkin_type 对应
 */
@Getter
public enum CheckinTypeEnum {

    COURSE(1, "课程签到"),
    ENTRY(2, "入场");

    private final Integer code;
    private final String desc;

    CheckinTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (CheckinTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
