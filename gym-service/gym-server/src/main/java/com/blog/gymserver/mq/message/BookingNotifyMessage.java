package com.blog.gymserver.mq.message;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 预约成功通知消息体，由预约服务发送、通知消费者异步处理
 */
@Data
public class BookingNotifyMessage implements Serializable {

    /** 预约ID */
    private Long bookingId;

    /** 会员ID */
    private Long memberId;

    /** 排期ID */
    private Long scheduleId;

    /** 课程名称 */
    private String courseName;

    /** 教练姓名 */
    private String coachName;

    /** 上课开始时间 */
    private LocalDateTime startTime;

    /** 上课结束时间 */
    private LocalDateTime endTime;

    /** 上课地点 */
    private String room;
}
