package com.blog.enums;

import lombok.Getter;

/**
 * 课程类型：与 t_course.type 对应
 */
@Getter
public enum CourseTypeEnum {

    GROUP(1, "团课"),
    PRIVATE(2, "私教");

    private final Integer code;
    private final String desc;

    CourseTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (CourseTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
