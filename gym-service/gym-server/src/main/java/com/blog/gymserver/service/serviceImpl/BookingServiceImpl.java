package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.constant.RedisKeyConstant;
import com.fasterxml.jackson.core.type.TypeReference;
import com.blog.context.UserContext;
import com.blog.enums.BookingStatusEnum;
import com.blog.enums.CourseTypeEnum;
import com.blog.enums.ScheduleStatusEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.BookingMapper;
import com.blog.gymserver.mapper.CourseScheduleMapper;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.mq.BookingNotifyProducer;
import com.blog.gymserver.mq.message.BookingNotifyMessage;
import com.blog.gymserver.service.AppCacheService;
import com.blog.gymserver.service.BookingService;
import com.blog.gymserver.utils.MemberGuard;
import com.blog.pojo.dto.BookingAdminQueryDTO;
import com.blog.pojo.dto.BookingCancelDTO;
import com.blog.pojo.dto.BookingCreateDTO;
import com.blog.pojo.dto.BookingQueryDTO;
import com.blog.pojo.entity.Booking;
import com.blog.pojo.entity.CourseSchedule;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.BookingAdminVO;
import com.blog.pojo.vo.BookingVO;
import com.blog.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class BookingServiceImpl implements BookingService {

    /** 默认取消原因，前端不填时兜底 */
    private static final String DEFAULT_CANCEL_REASON = "会员主动取消";

    /** 会员已预约排期缓存 5 分钟过期，预约/取消/核销/爽约时主动清理 */
    private static final Duration BOOKED_CACHE_TTL = Duration.ofMinutes(5);

    private final BookingMapper bookingMapper;

    private final CourseScheduleMapper courseScheduleMapper;

    private final MemberMapper memberMapper;

    private final MemberGuard memberGuard;

    private final AppCacheService appCacheService;

    private final BookingNotifyProducer bookingNotifyProducer;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BookingVO create(BookingCreateDTO bookingCreateDTO) {
        // 会员卡有效期、冻结、注销、未开卡在这里一次性校验完
        Member member = memberGuard.requireActiveMember();
        CourseSchedule schedule = courseScheduleMapper.selectById(bookingCreateDTO.getScheduleId());
        if (schedule == null) {
            throw new BusinessException("排期不存在");
        }
        if (ScheduleStatusEnum.CANCELLED.getCode().equals(schedule.getStatus())) {
            throw new BusinessException("该课程已取消，请选择其他场次");
        }
        // 过期排期不允许预约，已经开课也不能再进
        if (schedule.getStartTime() == null || !schedule.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("课程已开始或已结束，无法预约");
        }

        // 同一个会员同一个排期只有一条记录，取消过的那条直接复用
        // 注意「先查后插」在并发下有窗口期：两个请求可能同时查到没有记录然后都去插入，
        // 真正的并发兜底是 uk_member_schedule 唯一索引，这里只是常规路径的友好拦截
        Booking existed = bookingMapper.selectOne(new LambdaQueryWrapper<Booking>()
                .eq(Booking::getMemberId, member.getId())
                .eq(Booking::getScheduleId, schedule.getId()));
        if (existed != null && !BookingStatusEnum.CANCELLED.getCode().equals(existed.getStatus())) {
            throw new BusinessException("您已预约该课程，请勿重复预约");
        }

        // 原子扣名额：条件不满足就影响 0 行，并发下也不会超卖
        int changed = courseScheduleMapper.increaseBookedCount(schedule.getId());
        if (changed == 0) {
            throw new BusinessException("该课程名额已满，请选择其他场次");
        }

        Booking booking;
        LocalDateTime now = LocalDateTime.now();
        if (existed == null) {
            booking = new Booking();
            booking.setMemberId(member.getId());
            booking.setScheduleId(schedule.getId());
            booking.setStatus(BookingStatusEnum.BOOKED.getCode());
            booking.setCancelReason("");
            booking.setCreatedAt(now);
            booking.setUpdatedAt(now);
            try {
                bookingMapper.insert(booking);
            } catch (DuplicateKeyException e) {
                // 并发重复预约被 uk_member_schedule 拦下，事务回滚会把上面扣掉的名额还回去
                log.warn("重复预约被唯一索引拦截，memberId={}, scheduleId={}", member.getId(), schedule.getId());
                throw new BusinessException("您已预约该课程，请勿重复预约");
            }
        } else {
            // 取消过的记录改回已预约，cancel_time 要显式置空，updateById 会忽略 null 字段
            // where 里带上 status=已取消 的条件，相当于乐观锁：并发请求同时复活同一条记录，只有一个能改成功
            int revived = bookingMapper.update(null, new LambdaUpdateWrapper<Booking>()
                    .eq(Booking::getId, existed.getId())
                    .eq(Booking::getStatus, BookingStatusEnum.CANCELLED.getCode())
                    .set(Booking::getStatus, BookingStatusEnum.BOOKED.getCode())
                    .set(Booking::getCancelTime, null)
                    .set(Booking::getCancelReason, "")
                    .set(Booking::getCreatedAt, now)
                    .set(Booking::getUpdatedAt, now));
            if (revived == 0) {
                // 并发情况下另一个请求已经把这条记录复用了，回滚本次扣减的名额
                throw new BusinessException("您已预约该课程，请勿重复预约");
            }
            existed.setStatus(BookingStatusEnum.BOOKED.getCode());
            existed.setCancelTime(null);
            existed.setCancelReason("");
            existed.setCreatedAt(now);
            booking = existed;
        }
        // 预约成功后剩余名额变化，清理课程页缓存，避免继续展示旧的可约状态
        evictCourseListCache();
        evictBookedCache(member.getId());
        log.info("预约成功，memberId={}, scheduleId={}, bookingId={}", member.getId(), schedule.getId(), booking.getId());

        // 预约成功异步通知，事务提交后再发消息，避免回滚时误发
        BookingNotifyMessage notifyMessage = new BookingNotifyMessage();
        notifyMessage.setBookingId(booking.getId());
        notifyMessage.setMemberId(member.getId());
        notifyMessage.setScheduleId(schedule.getId());
        notifyMessage.setCourseName(schedule.getCourseName());
        notifyMessage.setCoachName(schedule.getCoachName());
        notifyMessage.setStartTime(schedule.getStartTime());
        notifyMessage.setEndTime(schedule.getEndTime());
        notifyMessage.setRoom(schedule.getRoom());
        bookingNotifyProducer.sendAfterCommit(notifyMessage);
        return toVO(booking, schedule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BookingVO cancel(Long bookingId, BookingCancelDTO bookingCancelDTO) {
        // 取消不校验会员有效期，卡过期了也要能把占着的名额退出来
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            throw new BusinessException("未登录");
        }
        Booking booking = bookingMapper.selectById(bookingId);
        if (booking == null) {
            throw new BusinessException("预约记录不存在");
        }
        if (!memberId.equals(booking.getMemberId())) {
            throw new BusinessException("无权操作他人的预约");
        }
        CourseSchedule schedule = courseScheduleMapper.selectById(booking.getScheduleId());
        if (schedule == null) {
            throw new BusinessException("排期不存在");
        }
        // 重复取消直接返回，保证接口幂等
        if (BookingStatusEnum.CANCELLED.getCode().equals(booking.getStatus())) {
            return toVO(booking, schedule);
        }
        if (BookingStatusEnum.CHECKED_IN.getCode().equals(booking.getStatus())) {
            throw new BusinessException("已签到的预约不能取消");
        }
        if (schedule.getStartTime() != null && !schedule.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("课程已开始，无法取消预约");
        }

        String reason = bookingCancelDTO == null || !StringUtils.hasText(bookingCancelDTO.getCancelReason())
                ? DEFAULT_CANCEL_REASON : bookingCancelDTO.getCancelReason().trim();
        LocalDateTime now = LocalDateTime.now();
        // 带状态条件更新：并发重复取消只有一个能改成功，避免名额被回退两次
        int changed = bookingMapper.update(null, new LambdaUpdateWrapper<Booking>()
                .eq(Booking::getId, bookingId)
                .eq(Booking::getStatus, BookingStatusEnum.BOOKED.getCode())
                .set(Booking::getStatus, BookingStatusEnum.CANCELLED.getCode())
                .set(Booking::getCancelTime, now)
                .set(Booking::getCancelReason, reason)
                .set(Booking::getUpdatedAt, now));
        if (changed == 0) {
            // 读的时候还是已预约，更新却 0 行命中，说明并发请求抢先一步取消了
            // 这里不报错，查最新状态返回，保证接口幂等：取消两次和取消一次效果一样
            Booking latest = bookingMapper.selectById(bookingId);
            return toVO(latest, schedule);
        }

        // 名额回退失败说明 booked_count 已经是 0，记日志即可，不能让用户取消不掉
        int released = courseScheduleMapper.decreaseBookedCount(schedule.getId());
        if (released == 0) {
            log.warn("取消预约回退名额失败，排期 {} 的 booked_count 已经是 0", schedule.getId());
        }
        booking.setStatus(BookingStatusEnum.CANCELLED.getCode());
        booking.setCancelTime(now);
        booking.setCancelReason(reason);
        // 取消后名额回退，清理课程页缓存
        evictCourseListCache();
        evictBookedCache(memberId);
        log.info("取消预约成功，memberId={}, bookingId={}, scheduleId={}", memberId, bookingId, schedule.getId());
        return toVO(booking, schedule);
    }

    @Override
    public PageResult<BookingVO> pageQuery(BookingQueryDTO bookingQueryDTO) {
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            throw new BusinessException("未登录");
        }
        long pageNum = bookingQueryDTO.getPage() == null || bookingQueryDTO.getPage() < 1 ? 1 : bookingQueryDTO.getPage();
        long pageSize = bookingQueryDTO.getPageSize() == null || bookingQueryDTO.getPageSize() < 1 ? 10 : bookingQueryDTO.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }
        LambdaQueryWrapper<Booking> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Booking::getMemberId, memberId)
                .eq(bookingQueryDTO.getStatus() != null, Booking::getStatus, bookingQueryDTO.getStatus())
                .orderByDesc(Booking::getCreatedAt)
                .orderByDesc(Booking::getId);

        Page<Booking> page = bookingMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Booking> records = page.getRecords();
        // 批量补排期信息，避免逐条查询
        Set<Long> scheduleIds = records.stream().map(Booking::getScheduleId).collect(Collectors.toSet());
        Map<Long, CourseSchedule> scheduleMap = scheduleIds.isEmpty() ? Map.of()
                : courseScheduleMapper.selectBatchIds(scheduleIds).stream()
                .collect(Collectors.toMap(CourseSchedule::getId, item -> item));
        List<BookingVO> voList = records.stream()
                .map(item -> toVO(item, scheduleMap.get(item.getScheduleId())))
                .toList();
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public List<Long> bookedScheduleIds(LocalDate date) {
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            return List.of();
        }
        LocalDate targetDate = date == null ? LocalDate.now() : date;
        // 按会员+日期缓存，课程页每次加载都会调这个接口，避免重复查排期表和预约表
        String cacheKey = RedisKeyConstant.bookingBookedKey(memberId, targetDate.toString());
        List<Long> cached = appCacheService.get(cacheKey, new TypeReference<List<Long>>() {});
        if (cached != null) {
            return cached;
        }
        // [当天0点, 次日0点) 左闭右开区间圈出这一天的排期，避免对时分秒做等值比较
        List<Long> scheduleIds = courseScheduleMapper.selectList(new LambdaQueryWrapper<CourseSchedule>()
                        .ge(CourseSchedule::getStartTime, targetDate.atStartOfDay())
                        .lt(CourseSchedule::getStartTime, targetDate.plusDays(1).atStartOfDay()))
                .stream()
                .map(CourseSchedule::getId)
                .toList();
        if (scheduleIds.isEmpty()) {
            // 空结果也缓存，避免当天无排期时每次都查库
            appCacheService.put(cacheKey, List.of(), BOOKED_CACHE_TTL);
            return List.of();
        }
        // 已签到也算占了名额，重复预约时要一起拦
        List<Long> bookedIds = bookingMapper.selectList(new LambdaQueryWrapper<Booking>()
                        .eq(Booking::getMemberId, memberId)
                        .in(Booking::getScheduleId, scheduleIds)
                        .in(Booking::getStatus, Arrays.asList(BookingStatusEnum.BOOKED.getCode(),
                                BookingStatusEnum.CHECKED_IN.getCode())))
                .stream()
                .map(Booking::getScheduleId)
                .distinct()
                .toList();
        appCacheService.put(cacheKey, bookedIds, BOOKED_CACHE_TTL);
        return bookedIds;
    }

    @Override
    public PageResult<BookingAdminVO> adminPageQuery(BookingAdminQueryDTO bookingAdminQueryDTO) {
        long pageNum = bookingAdminQueryDTO.getPage() == null || bookingAdminQueryDTO.getPage() < 1
                ? 1 : bookingAdminQueryDTO.getPage();
        long pageSize = bookingAdminQueryDTO.getPageSize() == null || bookingAdminQueryDTO.getPageSize() < 1
                ? 10 : bookingAdminQueryDTO.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }
        LambdaQueryWrapper<Booking> wrapper = new LambdaQueryWrapper<>();
        // 手机号筛选先定位会员，查不到会员直接返回空页
        if (StringUtils.hasText(bookingAdminQueryDTO.getMobile())) {
            Member member = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                    .eq(Member::getMobile, bookingAdminQueryDTO.getMobile().trim())
                    .last("limit 1"));
            if (member == null) {
                return PageResult.of(List.of(), 0, pageNum, pageSize);
            }
            wrapper.eq(Booking::getMemberId, member.getId());
        }
        // 日期和课程条件都在排期表上，先查出排期ID再按 schedule_id 过滤预约
        if (bookingAdminQueryDTO.getDate() != null || bookingAdminQueryDTO.getCourseId() != null) {
            LambdaQueryWrapper<CourseSchedule> scheduleWrapper = new LambdaQueryWrapper<>();
            if (bookingAdminQueryDTO.getDate() != null) {
                scheduleWrapper.ge(CourseSchedule::getStartTime, bookingAdminQueryDTO.getDate().atStartOfDay())
                        .lt(CourseSchedule::getStartTime, bookingAdminQueryDTO.getDate().plusDays(1).atStartOfDay());
            }
            scheduleWrapper.eq(bookingAdminQueryDTO.getCourseId() != null,
                    CourseSchedule::getCourseId, bookingAdminQueryDTO.getCourseId());
            List<Long> scheduleIds = courseScheduleMapper.selectList(scheduleWrapper).stream()
                    .map(CourseSchedule::getId)
                    .toList();
            if (scheduleIds.isEmpty()) {
                return PageResult.of(List.of(), 0, pageNum, pageSize);
            }
            wrapper.in(Booking::getScheduleId, scheduleIds);
        }
        wrapper.eq(bookingAdminQueryDTO.getStatus() != null, Booking::getStatus, bookingAdminQueryDTO.getStatus())
                .orderByDesc(Booking::getCreatedAt)
                .orderByDesc(Booking::getId);

        Page<Booking> page = bookingMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Booking> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }
        // 批量补排期和会员信息，避免逐条查询
        Set<Long> scheduleIds = records.stream().map(Booking::getScheduleId).collect(Collectors.toSet());
        Map<Long, CourseSchedule> scheduleMap = courseScheduleMapper.selectBatchIds(scheduleIds).stream()
                .collect(Collectors.toMap(CourseSchedule::getId, item -> item));
        Set<Long> memberIds = records.stream().map(Booking::getMemberId).collect(Collectors.toSet());
        Map<Long, Member> memberMap = memberMapper.selectBatchIds(memberIds).stream()
                .collect(Collectors.toMap(Member::getId, item -> item));
        // 前台核销按上课时间先后处理，页内再按开始时间排一次
        List<BookingAdminVO> voList = records.stream()
                .map(item -> toAdminVO(item, scheduleMap.get(item.getScheduleId()), memberMap.get(item.getMemberId())))
                .sorted(Comparator.comparing(BookingAdminVO::getStartTime,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 预约/取消导致排期剩余名额变化，清理小程序课程页缓存
     */
    private void evictCourseListCache() {
        appCacheService.deleteByPrefix(RedisKeyConstant.appCacheKeyPrefix("course:list"));
    }

    /**
     * 清理某会员所有日期的已预约排期缓存（预约、取消、核销、爽约都会改变结果）
     */
    private void evictBookedCache(Long memberId) {
        appCacheService.deleteByPrefix(RedisKeyConstant.bookingBookedKeyPrefix(memberId));
    }

    /**
     * 预约 + 排期 + 会员合成管理端展示对象
     */
    private BookingAdminVO toAdminVO(Booking booking, CourseSchedule schedule, Member member) {
        BookingAdminVO vo = new BookingAdminVO();
        vo.setBookingId(booking.getId());
        vo.setMemberId(booking.getMemberId());
        if (member != null) {
            vo.setMemberNo(member.getMemberNo());
            vo.setNickname(member.getNickname());
            vo.setMobile(member.getMobile());
        }
        vo.setScheduleId(booking.getScheduleId());
        vo.setStatus(booking.getStatus());
        vo.setStatusName(BookingStatusEnum.descOf(booking.getStatus()));
        vo.setCreatedAt(booking.getCreatedAt());
        if (schedule != null) {
            vo.setCourseId(schedule.getCourseId());
            vo.setCourseTypeName(CourseTypeEnum.descOf(schedule.getCourseType()));
            vo.setCourseName(schedule.getCourseName());
            vo.setCoachName(schedule.getCoachName());
            vo.setStartTime(schedule.getStartTime());
            vo.setEndTime(schedule.getEndTime());
            vo.setRoom(schedule.getRoom());
        }
        return vo;
    }

    /**
     * 预约 + 排期合成展示对象，排期被删时课程字段留空
     */
    private BookingVO toVO(Booking booking, CourseSchedule schedule) {
        BookingVO vo = new BookingVO();
        vo.setBookingId(booking.getId());
        vo.setScheduleId(booking.getScheduleId());
        vo.setStatus(booking.getStatus());
        vo.setStatusName(BookingStatusEnum.descOf(booking.getStatus()));
        vo.setCancelTime(booking.getCancelTime());
        vo.setCancelReason(booking.getCancelReason());
        vo.setCreatedAt(booking.getCreatedAt());
        if (schedule != null) {
            vo.setCourseId(schedule.getCourseId());
            vo.setCourseType(schedule.getCourseType());
            vo.setCourseTypeName(CourseTypeEnum.descOf(schedule.getCourseType()));
            vo.setCourseName(schedule.getCourseName());
            vo.setCoachName(schedule.getCoachName());
            vo.setStartTime(schedule.getStartTime());
            vo.setEndTime(schedule.getEndTime());
            vo.setRoom(schedule.getRoom());
        }
        return vo;
    }
}
