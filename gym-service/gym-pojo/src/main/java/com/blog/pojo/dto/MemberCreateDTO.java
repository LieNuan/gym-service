package com.blog.pojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 新增会员（开卡）入参
 */
@Data
public class MemberCreateDTO implements Serializable {

    /** 手机号 */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String mobile;

    /** 会员类型：1月卡 2季卡 3年卡 */
    @NotNull(message = "会员类型不能为空")
    @Min(value = 1, message = "会员类型只能是 1月卡 2季卡 3年卡")
    @Max(value = 3, message = "会员类型只能是 1月卡 2季卡 3年卡")
    private Integer memberType;

    /** 生效日，为空则默认当天 */
    private LocalDate cardStartDate;

    /** 到期日，为空则按会员类型自动推算 */
    private LocalDate cardExpireDate;

    /** 备注 */
    private String remark;
}
