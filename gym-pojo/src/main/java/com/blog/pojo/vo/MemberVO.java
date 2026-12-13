package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 会员展示对象，返回给小程序
 */
@Data
public class MemberVO implements Serializable {

    /** 会员ID */
    private Long id;

    /** 会员卡号 */
    private String memberNo;

    /** 昵称 */
    private String nickname;

    /** 头像地址 */
    private String avatarUrl;

    /** 手机号（脱敏后返回） */
    private String mobile;

    /** 性别：0未知 1男 2女 */
    private Integer gender;

    /** 身高(cm) */
    private BigDecimal height;

    /** 目标体重(kg) */
    private BigDecimal targetWeight;

    /** 会员类型：0非会员 1月卡 2季卡 3年卡 */
    private Integer memberType;

    /** 会员类型描述，如「年卡」 */
    private String memberTypeName;

    /** 会员卡到期日 */
    private LocalDate cardExpireDate;

    /** 距离到期的剩余天数，已过期为0 */
    private Long remainDays;

    /** 状态：0正常 1冻结 2过期 3注销 */
    private Integer status;

    /** 状态描述，如「正常」 */
    private String statusName;
}
