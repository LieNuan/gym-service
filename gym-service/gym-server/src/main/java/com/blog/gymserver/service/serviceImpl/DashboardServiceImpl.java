package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.enums.CourseStatusEnum;
import com.blog.enums.MemberStatusEnum;
import com.blog.enums.MemberTypeEnum;
import com.blog.gymserver.mapper.BookingMapper;
import com.blog.gymserver.mapper.CheckinMapper;
import com.blog.gymserver.mapper.CourseMapper;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.DashboardService;
import com.blog.pojo.entity.Booking;
import com.blog.pojo.entity.Checkin;
import com.blog.pojo.entity.Course;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.DashboardStatsVO;
import com.blog.pojo.vo.DashboardTrendVO;
import com.blog.pojo.vo.MemberTypeStatVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class DashboardServiceImpl implements DashboardService {

    private static final int TREND_DAYS = 7;

    private final MemberMapper memberMapper;

    private final BookingMapper bookingMapper;

    private final CheckinMapper checkinMapper;

    private final CourseMapper courseMapper;

    @Override
    public DashboardStatsVO stats() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();

        DashboardStatsVO vo = new DashboardStatsVO();
        // 会员总数（逻辑删除由 MyBatis-Plus 自动过滤）
        vo.setMemberTotal(memberMapper.selectCount(null));
        // 有效会员：状态正常、已开卡且会员卡未过期
        vo.setActiveMemberCount(memberMapper.selectCount(new LambdaQueryWrapper<Member>()
                .eq(Member::getStatus, MemberStatusEnum.NORMAL.getCode())
                .ne(Member::getMemberType, MemberTypeEnum.NONE.getCode())
                .ge(Member::getCardExpireDate, today)));
        // 今日新增预约数
        vo.setTodayBookingCount(bookingMapper.selectCount(new LambdaQueryWrapper<Booking>()
                .ge(Booking::getCreatedAt, todayStart)
                .lt(Booking::getCreatedAt, tomorrowStart)));
        // 今日签到数（课程签到 + 入场签到）
        vo.setTodayCheckinCount(checkinMapper.selectCount(new LambdaQueryWrapper<Checkin>()
                .ge(Checkin::getCheckinTime, todayStart)
                .lt(Checkin::getCheckinTime, tomorrowStart)));
        // 上架课程数
        vo.setCourseCount(courseMapper.selectCount(new LambdaQueryWrapper<Course>()
                .eq(Course::getStatus, CourseStatusEnum.ON_SHELF.getCode())));
        vo.setBookingTrend(buildBookingTrend(today));
        vo.setMemberTypeDistribution(buildMemberTypeDistribution());
        return vo;
    }

    /**
     * 近 7 天预约趋势，数据库没数据的日期补 0，保证前端折线图 x 轴连续
     */
    private List<DashboardTrendVO> buildBookingTrend(LocalDate today) {
        LocalDate startDate = today.minusDays(TREND_DAYS - 1L);
        List<DashboardTrendVO> rows = bookingMapper.countDailyCreated(
                startDate.atStartOfDay(), today.plusDays(1).atStartOfDay());
        Map<String, Long> countMap = rows.stream()
                .collect(Collectors.toMap(DashboardTrendVO::getDate, DashboardTrendVO::getCount));
        List<DashboardTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < TREND_DAYS; i++) {
            String dateText = startDate.plusDays(i).toString();
            DashboardTrendVO item = new DashboardTrendVO();
            item.setDate(dateText);
            item.setCount(countMap.getOrDefault(dateText, 0L));
            trend.add(item);
        }
        return trend;
    }

    /**
     * 会员类型分布：按枚举顺序输出有数据的类型，并补全中文名称
     */
    private List<MemberTypeStatVO> buildMemberTypeDistribution() {
        Map<Integer, Long> countMap = memberMapper.countByMemberType().stream()
                .collect(Collectors.toMap(MemberTypeStatVO::getMemberType, MemberTypeStatVO::getCount));
        List<MemberTypeStatVO> list = new ArrayList<>();
        for (MemberTypeEnum type : MemberTypeEnum.values()) {
            long count = countMap.getOrDefault(type.getCode(), 0L);
            if (count == 0) {
                continue;
            }
            MemberTypeStatVO item = new MemberTypeStatVO();
            item.setMemberType(type.getCode());
            item.setMemberTypeName(type.getDesc());
            item.setCount(count);
            list.add(item);
        }
        return list;
    }
}
