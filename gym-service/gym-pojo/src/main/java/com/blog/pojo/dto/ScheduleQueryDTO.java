package com.blog.pojo.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 排期分页查询入参
 */
@Data
public class ScheduleQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 上课日期，如 2026-12-20 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    /** 课程筛选 */
    private Long courseId;

    /** 教练筛选 */
    private Long coachId;

    /** 状态筛选：0正常 1已取消 */
    private Integer status;
}
