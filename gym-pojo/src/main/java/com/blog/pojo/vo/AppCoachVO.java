package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 小程序教练展示对象：只放会员可见的展示字段，
 * 手机号、后台备注等管理字段不出现在这里
 */
@Data
public class AppCoachVO implements Serializable {

    /** 教练ID */
    private Long id;

    /** 教练姓名 */
    private String name;

    /** 头像地址 */
    private String avatarUrl;

    /** 性别：0未知 1男 2女 */
    private Integer gender;

    /** 头衔，如高级私教、团课教练 */
    private String title;

    /** 擅长方向，如增肌减脂、体态矫正 */
    private String specialty;

    /** 个人简介 */
    private String intro;

    /** 从业年限 */
    private Integer teachYears;
}
