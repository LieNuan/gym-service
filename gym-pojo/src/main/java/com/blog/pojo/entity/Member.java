package com.blog.pojo.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 会员实体，对应表 t_member
 */
@Data
public class Member implements Serializable {

    /** 主键ID */
    private Long id;

    /** 微信 openid */
    private String openid;

    /** 微信 unionid */
    private String unionid;

    /** 会员卡号 */
    private String memberNo;

    /** 手机号 */
    private String mobile;

    /** 昵称 */
    private String nickname;

    /** 头像地址 */
    private String avatarUrl;

    /** 性别：0未知 1男 2女 */
    private Integer gender;

    /** 生日 */
    private LocalDate birthday;

    /** 身高(cm) */
    private BigDecimal height;

    /** 目标体重(kg) */
    private BigDecimal targetWeight;

    /** 会员类型：0非会员 1月卡 2季卡 3年卡 */
    private Integer memberType;

    /** 会员卡生效日 */
    private LocalDate cardStartDate;

    /** 会员卡到期日 */
    private LocalDate cardExpireDate;

    /** 状态：0正常 1冻结 2过期 3注销 */
    private Integer status;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    /** 备注 */
    private String remark;

    /** 逻辑删除：0未删 1已删 */
    private Integer deleted;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;
}
