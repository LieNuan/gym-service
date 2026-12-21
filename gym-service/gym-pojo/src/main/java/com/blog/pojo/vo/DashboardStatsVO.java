package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 后台首页统计数据
 */
@Data
public class DashboardStatsVO implements Serializable {

    /** 会员总数 */
    private Long memberTotal;

    /** 有效会员数：状态正常、已开卡且会员卡未过期 */
    private Long activeMemberCount;

    /** 今日新增预约数 */
    private Long todayBookingCount;

    /** 今日签到数（课程签到 + 入场签到） */
    private Long todayCheckinCount;

    /** 上架课程数 */
    private Long courseCount;

    /** 近 7 天预约趋势（按预约创建时间统计，含今天） */
    private List<DashboardTrendVO> bookingTrend;

    /** 会员类型分布 */
    private List<MemberTypeStatVO> memberTypeDistribution;
}
