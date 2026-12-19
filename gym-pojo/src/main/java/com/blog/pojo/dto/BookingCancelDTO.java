package com.blog.pojo.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 小程序取消预约入参，可以不传请求体
 */
@Data
public class BookingCancelDTO implements Serializable {

    /** 取消原因，不传默认「会员主动取消」 */
    @Size(max = 255, message = "取消原因不能超过255个字符")
    private String cancelReason;
}
