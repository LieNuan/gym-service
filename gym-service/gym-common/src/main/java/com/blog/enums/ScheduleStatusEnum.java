package com.blog.enums;

import lombok.Getter;

/**
 * 排期状态：与 t_course_schedule.status 对应
 * 注意：FINISHED 只用于展示计算，库里只存 0/1
 */
@Getter
public enum ScheduleStatusEnum {

    NORMAL(0, "正常"),
    CANCELLED(1, "已取消"),
    FINISHED(2, "已结束");

    private final Integer code;
    private final String desc;

    ScheduleStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (ScheduleStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
