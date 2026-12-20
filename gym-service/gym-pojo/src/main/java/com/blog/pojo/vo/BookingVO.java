package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 预约展示对象，小程序「我的预约」与预约结果共用
 * 课程信息从排期冗余过来，前端列表不用再查一次排期
 */
@Data
public class BookingVO implements Serializable {

    /** 预约ID */
    private Long bookingId;

    /** 排期ID */
    private Long scheduleId;

    /** 课程ID */
    private Long courseId;

    /** 课程类型：1团课 2私教 */
    private Integer courseType;

    /** 课程类型描述，如「团课」 */
    private String courseTypeName;

    /** 课程名称 */
    private String courseName;

    /** 教练姓名 */
    private String coachName;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 上课地点 */
    private String room;

    /** 状态：0已预约 1已取消 2已签到 3爽约 */
    private Integer status;

    /** 状态描述，如「已预约」 */
    private String statusName;

    /** 取消时间 */
    private LocalDateTime cancelTime;

    /** 取消原因 */
    private String cancelReason;

    /** 预约时间 */
    private LocalDateTime createdAt;
}
