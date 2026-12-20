package com.blog.pojo.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员分页查询入参
 */
@Data
public class MemberQueryDTO implements Serializable {

    /** 页码，从1开始 */
    private Integer page = 1;

    /** 每页条数 */
    private Integer pageSize = 10;

    /** 关键字：会员卡号 / 手机号 / 昵称 */
    private String keyword;

    /** 会员类型筛选：0非会员 1月卡 2季卡 3年卡 */
    private Integer memberType;

    /** 状态筛选：0正常 1冻结 2过期 3注销 */
    private Integer status;
}
