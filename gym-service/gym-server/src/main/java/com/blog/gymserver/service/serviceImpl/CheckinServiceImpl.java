package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.constant.RedisKeyConstant;
import com.blog.enums.BookingStatusEnum;
import com.blog.enums.CheckinTypeEnum;
import com.blog.enums.ScheduleStatusEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.BookingMapper;
import com.blog.gymserver.mapper.CheckinMapper;
import com.blog.gymserver.mapper.CourseScheduleMapper;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.AppCacheService;
import com.blog.gymserver.service.CheckinService;
import com.blog.gymserver.utils.MemberGuard;
import com.blog.pojo.dto.CheckinEntryDTO;
import com.blog.pojo.dto.CheckinQueryDTO;
import com.blog.pojo.entity.Booking;
import com.blog.pojo.entity.Checkin;
import com.blog.pojo.entity.CourseSchedule;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.CheckinVO;
import com.blog.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class CheckinServiceImpl implements CheckinService {

    private final CheckinMapper checkinMapper;

    private final BookingMapper bookingMapper;

    private final CourseScheduleMapper courseScheduleMapper;

    private final MemberMapper memberMapper;

    private final MemberGuard memberGuard;

    private final AppCacheService appCacheService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckinVO checkinByBooking(Long bookingId) {
        Booking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            throw new BusinessException("预约记录不存在");
        }
        // 已签到/已取消/已爽约的预约都不能再核销，只有「已预约」状态能走到签到
        if (BookingStatusEnum.CHECKED_IN.getCode().equals(booking.getStatus())) {
            throw new BusinessException("该预约已签到，请勿重复核销");
        }
        if (BookingStatusEnum.CANCELLED.getCode().equals(booking.getStatus())) {
            throw new BusinessException("该预约已取消，无法签到");
        }
        if (BookingStatusEnum.NO_SHOW.getCode().equals(booking.getStatus())) {
            throw new BusinessException("该预约已爽约，无法签到");
        }
        CourseSchedule schedule = courseScheduleMapper.selectById(booking.getScheduleId());
        if (schedule == null) {
            throw new BusinessException("排期不存在");
        }
        if (ScheduleStatusEnum.CANCELLED.getCode().equals(schedule.getStatus())) {
            throw new BusinessException("该课程已取消，无法签到");
        }
        // 早到的会员允许签到，只拦「课程已结束」
        if (schedule.getEndTime() != null && !schedule.getEndTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("课程已结束，无法签到");
        }

        LocalDateTime now = LocalDateTime.now();
        // 条件更新当乐观锁用：并发重复核销只有一个请求能把状态从已预约改成已签到
        // 先改状态再插签到记录，改失败的请求不会留下签到流水
        int changed = bookingMapper.update(null, new LambdaUpdateWrapper<Booking>()
                .eq(Booking::getId, bookingId)
                .eq(Booking::getStatus, BookingStatusEnum.BOOKED.getCode())
                .set(Booking::getStatus, BookingStatusEnum.CHECKED_IN.getCode())
                .set(Booking::getUpdatedAt, now));
        if (changed == 0) {
            throw new BusinessException("该预约已签到，请勿重复核销");
        }

        Checkin checkin = new Checkin();
        checkin.setMemberId(booking.getMemberId());
        checkin.setBookingId(booking.getId());
        checkin.setScheduleId(schedule.getId());
        checkin.setCheckinType(CheckinTypeEnum.COURSE.getCode());
        checkin.setCheckinTime(now);
        checkin.setCreatedAt(now);
        checkinMapper.insert(checkin);
        // 预约状态变为已签到，清理该会员的已预约排期缓存
        appCacheService.deleteByPrefix(RedisKeyConstant.bookingBookedKeyPrefix(booking.getMemberId()));
        log.info("课程签到成功，bookingId={}, memberId={}, scheduleId={}", bookingId, booking.getMemberId(), schedule.getId());
        return toVO(checkin, memberMapper.selectById(booking.getMemberId()), schedule);
    }

    @Override
    public CheckinVO entry(CheckinEntryDTO checkinEntryDTO) {
        String mobile = checkinEntryDTO.getMobile().trim();
        Member member = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getMobile, mobile));
        if (member == null) {
            throw new BusinessException("会员不存在，请先到前台开卡");
        }
        // 入场要走完整的会员状态校验：冻结、注销、未开卡、卡过期都不放行
        memberGuard.validateMember(member);

        LocalDateTime now = LocalDateTime.now();
        Checkin checkin = new Checkin();
        checkin.setMemberId(member.getId());
        // 纯入场没有关联预约和排期，这两个字段留空
        checkin.setCheckinType(CheckinTypeEnum.ENTRY.getCode());
        checkin.setCheckinTime(now);
        checkin.setCreatedAt(now);
        checkinMapper.insert(checkin);
        log.info("会员入场签到成功，memberId={}, mobile={}", member.getId(), mobile);
        return toVO(checkin, member, null);
    }

    @Override
    public PageResult<CheckinVO> pageQuery(CheckinQueryDTO checkinQueryDTO) {
        long pageNum = checkinQueryDTO.getPage() == null || checkinQueryDTO.getPage() < 1 ? 1 : checkinQueryDTO.getPage();
        long pageSize = checkinQueryDTO.getPageSize() == null || checkinQueryDTO.getPageSize() < 1 ? 10 : checkinQueryDTO.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }
        LambdaQueryWrapper<Checkin> wrapper = new LambdaQueryWrapper<>();
        // 手机号筛选先定位会员再按 memberId 过滤，会员查不到直接返回空页
        if (StringUtils.hasText(checkinQueryDTO.getMobile())) {
            Member member = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getMobile, checkinQueryDTO.getMobile().trim()));
            if (member == null) {
                return PageResult.of(List.of(), 0, pageNum, pageSize);
            }
            wrapper.eq(Checkin::getMemberId, member.getId());
        }
        wrapper.eq(checkinQueryDTO.getCheckinType() != null, Checkin::getCheckinType, checkinQueryDTO.getCheckinType());
        if (checkinQueryDTO.getDate() != null) {
            // [当天0点, 次日0点) 左闭右开区间，一次圈出该天所有签到
            wrapper.ge(Checkin::getCheckinTime, checkinQueryDTO.getDate().atStartOfDay())
                    .lt(Checkin::getCheckinTime, checkinQueryDTO.getDate().plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(Checkin::getCheckinTime)
                .orderByDesc(Checkin::getId);

        Page<Checkin> page = checkinMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Checkin> records = page.getRecords();
        // 批量补会员和排期信息，避免逐条查询
        Set<Long> memberIds = records.stream().map(Checkin::getMemberId).collect(Collectors.toSet());
        Map<Long, Member> memberMap = memberIds.isEmpty() ? Map.of()
                : memberMapper.selectBatchIds(memberIds).stream()
                .collect(Collectors.toMap(Member::getId, item -> item));
        Set<Long> scheduleIds = records.stream()
                .map(Checkin::getScheduleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // 纯入场记录的 scheduleId 为 null，Map.of() 不允许 null 键查询会直接 NPE，空集合必须用 HashMap
        Map<Long, CourseSchedule> scheduleMap = scheduleIds.isEmpty() ? new HashMap<>()
                : courseScheduleMapper.selectBatchIds(scheduleIds).stream()
                .collect(Collectors.toMap(CourseSchedule::getId, item -> item));
        List<CheckinVO> voList = records.stream()
                .map(item -> toVO(item, memberMap.get(item.getMemberId()), scheduleMap.get(item.getScheduleId())))
                .toList();
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 签到 + 会员 + 排期合成展示对象，纯入场时排期字段留空
     */
    private CheckinVO toVO(Checkin checkin, Member member, CourseSchedule schedule) {
        CheckinVO vo = new CheckinVO();
        vo.setId(checkin.getId());
        vo.setMemberId(checkin.getMemberId());
        if (member != null) {
            vo.setNickname(member.getNickname());
            vo.setMobile(member.getMobile());
        }
        vo.setBookingId(checkin.getBookingId());
        vo.setScheduleId(checkin.getScheduleId());
        // 课程名、教练名、上下课时间都是排期表的冗余字段，直接带出不用回查课程表
        if (schedule != null) {
            vo.setCourseName(schedule.getCourseName());
            vo.setCoachName(schedule.getCoachName());
            vo.setStartTime(schedule.getStartTime());
            vo.setEndTime(schedule.getEndTime());
        }
        vo.setCheckinType(checkin.getCheckinType());
        vo.setCheckinTypeName(CheckinTypeEnum.descOf(checkin.getCheckinType()));
        vo.setCheckinTime(checkin.getCheckinTime());
        return vo;
    }
}
