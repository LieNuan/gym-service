package com.blog.pojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 小程序在线开卡入参（模拟支付，选卡种即可）
 */
@Data
public class MemberOpenCardDTO implements Serializable {

    /** 卡种：1月卡 2季卡 3年卡 */
    @NotNull(message = "卡种不能为空")
    @Min(value = 1, message = "卡种只能是 1月卡 2季卡 3年卡")
    @Max(value = 3, message = "卡种只能是 1月卡 2季卡 3年卡")
    private Integer memberType;
}
