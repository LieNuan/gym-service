package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 课程模板实体，对应表 t_course
 * 注意：t_course 没有 deleted 列，不能声明 deleted 字段，否则全局逻辑删除会拼出不存在的列
 */
@Data
public class Course implements Serializable {

    /** 主键ID */
    private Long id;

    /** 课程名称 */
    private String name;

    /** 课程类型：1团课 2私教 */
    private Integer type;

    /** 默认教练ID，私教必填，团课可为空 */
    private Long coachId;

    /** 封面图地址 */
    private String coverUrl;

    /** 单次时长（分钟） */
    private Integer duration;

    /** 默认容量 */
    private Integer capacity;

    /** 单次价格 */
    private BigDecimal price;

    /** 难度：0不限 1初级 2中级 3高级 */
    private Integer level;

    /** 课程介绍 */
    private String description;

    /** 状态：0上架 1下架 */
    private Integer status;

    /** 展示排序，值小的靠前 */
    private Integer sort;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
