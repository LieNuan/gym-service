package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 教练展示对象，返回给管理端
 */
@Data
public class CoachVO implements Serializable {

    /** 教练ID */
    private Long id;

    /** 教练姓名 */
    private String name;

    /** 头像地址 */
    private String avatarUrl;

    /** 性别：0未知 1男 2女 */
    private Integer gender;

    /** 联系电话，后台可见，不做脱敏 */
    private String mobile;

    /** 头衔，如高级私教、团课教练 */
    private String title;

    /** 擅长方向，如增肌减脂、体态矫正 */
    private String specialty;

    /** 个人简介 */
    private String intro;

    /** 从业年限 */
    private Integer teachYears;

    /** 状态：0在职 1离职 */
    private Integer status;

    /** 状态描述，如「在职」 */
    private String statusName;

    /** 展示排序，值小的靠前 */
    private Integer sort;

    /** 后台备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
