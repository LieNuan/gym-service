package com.blog.pojo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 小程序预约课程入参
 */
@Data
public class BookingCreateDTO implements Serializable {

    /** 排期ID */
    @NotNull(message = "排期不能为空")
    private Long scheduleId;
}
