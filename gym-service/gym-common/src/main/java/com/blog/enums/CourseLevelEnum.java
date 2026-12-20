package com.blog.enums;

import lombok.Getter;

/**
 * 课程难度：与 t_course.level 对应
 */
@Getter
public enum CourseLevelEnum {

    UNLIMITED(0, "不限"),
    BEGINNER(1, "初级"),
    INTERMEDIATE(2, "中级"),
    ADVANCED(3, "高级");

    private final Integer code;
    private final String desc;

    CourseLevelEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (CourseLevelEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
