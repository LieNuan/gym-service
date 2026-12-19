package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 签到记录展示对象，返回给管理端
 * 课程信息从排期冗余字段带出，纯入场时为空
 */
@Data
public class CheckinVO implements Serializable {

    /** 签到记录ID */
    private Long id;

    /** 会员ID */
    private Long memberId;

    /** 会员昵称 */
    private String nickname;

    /** 会员手机号 */
    private String mobile;

    /** 预约ID，纯入场时为空 */
    private Long bookingId;

    /** 排期ID，纯入场时为空 */
    private Long scheduleId;

    /** 课程名称，从排期冗余带出 */
    private String courseName;

    /** 教练姓名，从排期冗余带出 */
    private String coachName;

    /** 课程开始时间 */
    private LocalDateTime startTime;

    /** 课程结束时间 */
    private LocalDateTime endTime;

    /** 签到类型：1课程签到 2入场 */
    private Integer checkinType;

    /** 签到类型描述，如「课程签到」 */
    private String checkinTypeName;

    /** 签到时间 */
    private LocalDateTime checkinTime;
}
