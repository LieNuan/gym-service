package com.blog.pojo.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 小程序会员资料编辑入参，字段全部可选：
 * 传了才更新，不传的字段保持原值（部分更新语义）
 */
@Data
public class MemberProfileUpdateDTO implements Serializable {

    /** 昵称 */
    @Size(max = 64, message = "昵称不能超过64个字符")
    private String nickname;

    /** 性别：0未知 1男 2女 */
    @Min(value = 0, message = "性别只能是 0未知 1男 2女")
    @Max(value = 2, message = "性别只能是 0未知 1男 2女")
    private Integer gender;

    /** 生日，必须是过去的日期 */
    @Past(message = "生日必须是过去的日期")
    private LocalDate birthday;

    /** 身高(cm) */
    @DecimalMin(value = "50", message = "身高不能小于50cm")
    @DecimalMax(value = "300", message = "身高不能超过300cm")
    private BigDecimal height;

    /** 目标体重(kg) */
    @DecimalMin(value = "20", message = "目标体重不能小于20kg")
    @DecimalMax(value = "500", message = "目标体重不能超过500kg")
    private BigDecimal targetWeight;
}
