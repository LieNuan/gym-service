package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程排期实体，对应表 t_course_schedule
 * 注意：t_course_schedule 没有 deleted 列，不能声明 deleted 字段，否则全局逻辑删除会拼出不存在的列
 */
@Data
public class CourseSchedule implements Serializable {

    /** 主键ID */
    private Long id;

    /** 课程ID */
    private Long courseId;

    /** 课程类型冗余：1团课 2私教 */
    private Integer courseType;

    /** 教练ID */
    private Long coachId;

    /** 课程名称冗余 */
    private String courseName;

    /** 教练姓名冗余 */
    private String coachName;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 名额 */
    private Integer capacity;

    /** 已预约人数 */
    private Integer bookedCount;

    /** 上课地点 */
    private String room;

    /** 状态：0正常 1已取消 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
