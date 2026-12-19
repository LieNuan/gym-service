package com.blog.pojo.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 签到记录分页查询入参
 */
@Data
public class CheckinQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 会员手机号筛选 */
    private String mobile;

    /** 签到类型筛选：1课程签到 2入场，不传查全部 */
    private Integer checkinType;

    /** 签到日期筛选，不传查全部 */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;
}
