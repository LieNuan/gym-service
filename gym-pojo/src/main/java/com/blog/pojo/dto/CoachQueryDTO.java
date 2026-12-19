package com.blog.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 教练分页查询入参
 */
@Data
public class CoachQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 关键字：教练姓名 / 联系电话 / 擅长方向 */
    private String keyword;

    /** 状态筛选：0在职 1离职 */
    private Integer status;
}
