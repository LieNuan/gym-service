package com.blog.pojo.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 管理端预约分页查询入参，前台签到核销用
 */
@Data
public class BookingAdminQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 上课日期，如 2026-12-20 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    /** 课程筛选 */
    private Long courseId;

    /** 会员手机号筛选 */
    private String mobile;

    /** 状态筛选：0已预约 1已取消 2已签到 3爽约，不传查全部 */
    private Integer status;
}
