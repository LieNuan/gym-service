package com.blog.pojo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 修改课程入参，课程ID 从路径 /{id} 取，DTO 内不重复声明
 */
@Data
public class CourseUpdateDTO implements Serializable {

    /** 课程名称 */
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 64, message = "课程名称不能超过64个字符")
    private String name;

    /** 课程类型：1团课 2私教 */
    @NotNull(message = "课程类型不能为空")
    @Min(value = 1, message = "课程类型只能是 1团课 2私教")
    @Max(value = 2, message = "课程类型只能是 1团课 2私教")
    private Integer type;

    /** 默认教练ID，私教必填，由 Service 校验教练是否存在且在职 */
    private Long coachId;

    /** 封面图地址 */
    @Size(max = 512, message = "封面图地址不能超过512个字符")
    private String coverUrl;

    /** 单次时长（分钟） */
    @Min(value = 10, message = "单次时长不能小于10分钟")
    @Max(value = 300, message = "单次时长不能超过300分钟")
    private Integer duration;

    /** 默认容量 */
    @Min(value = 1, message = "容量不能小于1")
    @Max(value = 200, message = "容量不能超过200")
    private Integer capacity;

    /** 单次价格 */
    @DecimalMin(value = "0.00", message = "价格不能为负数")
    @Digits(integer = 8, fraction = 2, message = "价格整数位不能超过8位，小数位不能超过2位")
    private BigDecimal price;

    /** 难度：0不限 1初级 2中级 3高级 */
    @Min(value = 0, message = "难度只能是 0不限 1初级 2中级 3高级")
    @Max(value = 3, message = "难度只能是 0不限 1初级 2中级 3高级")
    private Integer level;

    /** 课程介绍 */
    @Size(max = 500, message = "课程介绍不能超过500个字符")
    private String description;

    /** 状态：0上架 1下架，传 null 表示不改 */
    @Min(value = 0, message = "状态只能是 0上架 1下架")
    @Max(value = 1, message = "状态只能是 0上架 1下架")
    private Integer status;

    /** 展示排序，值小的靠前 */
    private Integer sort;
}
