package com.blog.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 我的预约分页查询入参
 */
@Data
public class BookingQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 状态筛选：0已预约 1已取消 2已签到 3爽约，不传查全部 */
    private Integer status;
}
