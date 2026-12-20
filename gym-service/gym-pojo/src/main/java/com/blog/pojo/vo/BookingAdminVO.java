package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 管理端预约展示对象，前台签到核销列表用
 * 与小程序端 BookingVO 分开：管理端需要看到会员手机号、昵称等完整信息
 */
@Data
public class BookingAdminVO implements Serializable {

    /** 预约ID */
    private Long bookingId;

    /** 会员ID */
    private Long memberId;

    /** 会员卡号 */
    private String memberNo;

    /** 会员昵称 */
    private String nickname;

    /** 会员手机号，管理端不做脱敏 */
    private String mobile;

    /** 排期ID */
    private Long scheduleId;

    /** 课程ID */
    private Long courseId;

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

    /** 预约时间 */
    private LocalDateTime createdAt;
}
