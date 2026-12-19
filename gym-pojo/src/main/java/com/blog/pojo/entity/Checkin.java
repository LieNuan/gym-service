package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 签到记录实体，对应表 t_checkin
 * 注意：t_checkin 没有 deleted 列也没有 updated_at 列，不能声明这两个字段，
 * 否则全局逻辑删除会拼出不存在的列、insert 会带上不存在的 updated_at
 */
@Data
public class Checkin implements Serializable {

    /** 主键ID */
    private Long id;

    /** 会员ID */
    private Long memberId;

    /** 预约ID，纯入场时为空 */
    private Long bookingId;

    /** 排期ID，纯入场时为空 */
    private Long scheduleId;

    /** 签到类型：1课程签到 2入场 */
    private Integer checkinType;

    /** 签到时间 */
    private LocalDateTime checkinTime;

    /** 创建时间 */
    private LocalDateTime createdAt;
}
