package com.blog.pojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 修改教练入参，教练ID 从路径 /{id} 取，DTO 内不重复声明
 */
@Data
public class CoachUpdateDTO implements Serializable {

    /** 教练姓名 */
    @NotBlank(message = "教练姓名不能为空")
    @Size(max = 32, message = "教练姓名不能超过32个字符")
    private String name;

    /** 头像地址 */
    @Size(max = 512, message = "头像地址不能超过512个字符")
    private String avatarUrl;

    /** 性别：0未知 1男 2女 */
    @Min(value = 0, message = "性别只能是 0未知 1男 2女")
    @Max(value = 2, message = "性别只能是 0未知 1男 2女")
    private Integer gender;

    /** 联系电话，可不填；空串会由 Service 转成 null，避免撞唯一索引 */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String mobile;

    /** 头衔，如高级私教、团课教练 */
    @Size(max = 64, message = "头衔不能超过64个字符")
    private String title;

    /** 擅长方向，如增肌减脂、体态矫正 */
    @Size(max = 255, message = "擅长方向不能超过255个字符")
    private String specialty;

    /** 个人简介 */
    @Size(max = 500, message = "个人简介不能超过500个字符")
    private String intro;

    /** 从业年限 */
    @Min(value = 0, message = "从业年限不能为负数")
    @Max(value = 255, message = "从业年限不能超过255")
    private Integer teachYears;

    /** 状态：0在职 1离职，传 null 表示不改 */
    @Min(value = 0, message = "状态只能是 0在职 1离职")
    @Max(value = 1, message = "状态只能是 0在职 1离职")
    private Integer status;

    /** 展示排序，值小的靠前 */
    private Integer sort;

    /** 后台备注 */
    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
