package com.blog.pojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 会员续费入参，会员 id 走路径参数
 */
@Data
public class MemberRenewDTO implements Serializable {

    /** 续费的会员类型：1月卡 2季卡 3年卡 */
    @NotNull(message = "会员类型不能为空")
    @Min(value = 1, message = "会员类型只能是 1月卡 2季卡 3年卡")
    @Max(value = 3, message = "会员类型只能是 1月卡 2季卡 3年卡")
    private Integer memberType;

    /** 备注 */
    private String remark;
}
