package com.blog.pojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 单条新建排期入参
 * 课程类型、课程名称、教练姓名、结束时间均由课程带出，不需要前端传
 */
@Data
public class ScheduleCreateDTO implements Serializable {

    /** 课程ID */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /** 开始时间，如 2026-12-20T10:00:00 */
    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    /** 教练ID，不传取课程默认教练 */
    private Long coachId;

    /** 名额，不传取课程默认容量 */
    @Min(value = 1, message = "名额不能小于1")
    @Max(value = 200, message = "名额不能超过200")
    private Integer capacity;

    /** 上课地点 */
    @Size(max = 64, message = "上课地点不能超过64个字符")
    private String room;

    /** 备注 */
    @Size(max = 255, message = "备注不能超过255个字符")
    private String remark;
}
