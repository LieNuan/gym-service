package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 按天统计的预约数量
 */
@Data
public class DashboardTrendVO implements Serializable {

    /** 日期，格式 yyyy-MM-dd */
    private String date;

    /** 当天预约数 */
    private Long count;
}
