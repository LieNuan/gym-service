package com.blog.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 课程分页查询入参
 */
@Data
public class CourseQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 关键字：课程名称 / 课程介绍 */
    private String keyword;

    /** 课程类型筛选：1团课 2私教 */
    private Integer type;

    /** 教练筛选 */
    private Long coachId;

    /** 难度筛选：0不限 1初级 2中级 3高级 */
    private Integer level;

    /** 状态筛选：0上架 1下架 */
    private Integer status;
}
