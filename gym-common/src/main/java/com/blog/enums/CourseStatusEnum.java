package com.blog.enums;

import lombok.Getter;

/**
 * 课程状态：与 t_course.status 对应
 */
@Getter
public enum CourseStatusEnum {

    ON_SHELF(0, "上架"),
    OFF_SHELF(1, "下架");

    private final Integer code;
    private final String desc;

    CourseStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (CourseStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
