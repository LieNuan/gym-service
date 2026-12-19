package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 课程展示对象，返回给管理端
 */
@Data
public class CourseVO implements Serializable {

    /** 课程ID */
    private Long id;

    /** 课程名称 */
    private String name;

    /** 课程类型：1团课 2私教 */
    private Integer type;

    /** 课程类型描述，如「团课」 */
    private String typeName;

    /** 默认教练ID */
    private Long coachId;

    /** 默认教练姓名，由 Service 批量补全 */
    private String coachName;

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

    /** 难度描述，如「初级」 */
    private String levelName;

    /** 课程介绍 */
    private String description;

    /** 状态：0上架 1下架 */
    private Integer status;

    /** 状态描述，如「上架」 */
    private String statusName;

    /** 展示排序，值小的靠前 */
    private Integer sort;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
