package com.blog.enums;

import lombok.Getter;

/**
 * 预约状态：与 t_booking.status 对应
 */
@Getter
public enum BookingStatusEnum {

    BOOKED(0, "已预约"),
    CANCELLED(1, "已取消"),
    CHECKED_IN(2, "已签到"),
    NO_SHOW(3, "爽约");

    private final Integer code;
    private final String desc;

    BookingStatusEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 根据编码取文案，未知编码返回「未知」
     */
    public static String descOf(Integer code) {
        for (BookingStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return item.desc;
            }
        }
        return "未知";
    }
}
