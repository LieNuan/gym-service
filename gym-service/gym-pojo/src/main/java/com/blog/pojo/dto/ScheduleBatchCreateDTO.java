package com.blog.pojo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * 按课程批量生成一周排期入参
 */
@Data
public class ScheduleBatchCreateDTO implements Serializable {

    /** 课程ID */
    @NotNull(message = "课程不能为空")
    private Long courseId;

    /** 一周的起始日期，如 2026-12-21（周一） */
    @NotNull(message = "起始日期不能为空")
    private LocalDate startDate;

    /** 需要排课的星期：1周一 ... 7周日，不传表示连续7天 */
    private List<Integer> daysOfWeek;

    /** 每天的开课时间点，如 ["10:00","19:00"] */
    @NotEmpty(message = "至少需要一个开课时间点")
    private List<LocalTime> startTimes;

    /** 教练ID，不传取课程默认教练 */
    private Long coachId;

    /** 名额，不传取课程默认容量 */
    @Min(value = 1, message = "名额不能小于1")
    @Max(value = 200, message = "名额不能超过200")
    private Integer capacity;

    /** 上课地点 */
    @Size(max = 64, message = "上课地点不能超过64个字符")
    private String room;
}
