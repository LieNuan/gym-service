package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程预约实体，对应表 t_booking
 * 注意：t_booking 没有 deleted 列，不能声明 deleted 字段，否则全局逻辑删除会拼出不存在的列
 * 取消不删记录，重新预约时复用同一条记录，避免撞 uk_member_schedule 唯一索引
 */
@Data
public class Booking implements Serializable {

    /** 主键ID */
    private Long id;

    /** 会员ID */
    private Long memberId;

    /** 排期ID */
    private Long scheduleId;

    /** 状态：0已预约 1已取消 2已签到 3爽约 */
    private Integer status;

    /** 取消时间 */
    private LocalDateTime cancelTime;

    /** 取消原因 */
    private String cancelReason;

    /** 预约时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
