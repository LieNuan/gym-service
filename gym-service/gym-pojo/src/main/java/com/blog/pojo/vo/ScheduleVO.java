package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 排期展示对象，管理端与小程序端共用
 * 注意：主键属性必须叫 scheduleId，小程序课程页按这个名字取值
 */
@Data
public class ScheduleVO implements Serializable {

    /** 排期ID */
    private Long scheduleId;

    /** 课程ID */
    private Long courseId;

    /** 课程类型：1团课 2私教 */
    private Integer courseType;

    /** 课程类型描述，如「团课」 */
    private String courseTypeName;

    /** 教练ID */
    private Long coachId;

    /** 课程名称 */
    private String courseName;

    /** 教练姓名 */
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

    /** 状态：0正常 1已取消 2已结束（2 仅小程序端展示计算，不落库） */
    private Integer status;

    /** 状态描述 */
    private String statusName;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
