package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员类型分布统计
 */
@Data
public class MemberTypeStatVO implements Serializable {

    /** 会员类型编码 */
    private Integer memberType;

    /** 会员类型名称 */
    private String memberTypeName;

    /** 该类型会员数量 */
    private Long count;
}
