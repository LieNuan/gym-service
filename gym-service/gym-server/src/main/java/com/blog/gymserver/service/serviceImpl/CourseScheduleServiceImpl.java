package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.constant.RedisKeyConstant;
import com.blog.enums.CoachStatusEnum;
import com.blog.enums.CourseStatusEnum;
import com.blog.enums.CourseTypeEnum;
import com.blog.enums.ScheduleStatusEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.CoachMapper;
import com.blog.gymserver.mapper.CourseMapper;
import com.blog.gymserver.mapper.CourseScheduleMapper;
import com.blog.gymserver.service.AppCacheService;
import com.blog.gymserver.service.CourseScheduleService;
import com.blog.pojo.dto.ScheduleBatchCreateDTO;
import com.blog.pojo.dto.ScheduleCreateDTO;
import com.blog.pojo.dto.ScheduleQueryDTO;
import com.blog.pojo.entity.Coach;
import com.blog.pojo.entity.Course;
import com.blog.pojo.entity.CourseSchedule;
import com.blog.pojo.vo.ScheduleBatchResultVO;
import com.blog.pojo.vo.ScheduleVO;
import com.blog.result.PageResult;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class CourseScheduleServiceImpl implements CourseScheduleService {

    private static final DateTimeFormatter SKIP_TIME_FORMATTER = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final CourseScheduleMapper courseScheduleMapper;

    private final CourseMapper courseMapper;

    private final CoachMapper coachMapper;

    private final AppCacheService appCacheService;

    @Override
    public PageResult<ScheduleVO> pageQuery(ScheduleQueryDTO scheduleQueryDTO) {
        long pageNum = scheduleQueryDTO.getPage() == null || scheduleQueryDTO.getPage() < 1 ? 1 : scheduleQueryDTO.getPage();
        long pageSize = scheduleQueryDTO.getPageSize() == null || scheduleQueryDTO.getPageSize() < 1 ? 10 : scheduleQueryDTO.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }
        LambdaQueryWrapper<CourseSchedule> wrapper = new LambdaQueryWrapper<>();
        // 日期筛选用 [当天0点, 次日0点) 左闭右开区间，一次圈出该天所有排期
        if (scheduleQueryDTO.getDate() != null) {
            wrapper.ge(CourseSchedule::getStartTime, scheduleQueryDTO.getDate().atStartOfDay())
                    .lt(CourseSchedule::getStartTime, scheduleQueryDTO.getDate().plusDays(1).atStartOfDay());
        }
        wrapper.eq(scheduleQueryDTO.getCourseId() != null, CourseSchedule::getCourseId, scheduleQueryDTO.getCourseId())
                .eq(scheduleQueryDTO.getCoachId() != null, CourseSchedule::getCoachId, scheduleQueryDTO.getCoachId())
                .eq(scheduleQueryDTO.getStatus() != null, CourseSchedule::getStatus, scheduleQueryDTO.getStatus())
                .orderByAsc(CourseSchedule::getStartTime)
                .orderByAsc(CourseSchedule::getId);

        Page<CourseSchedule> page = courseScheduleMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<ScheduleVO> voList = page.getRecords().stream()
                .map(this::toVO)
                .toList();
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public ScheduleVO save(ScheduleCreateDTO scheduleCreateDTO) {
        Course course = requireOnShelfCourse(scheduleCreateDTO.getCourseId());
        // 课程类型、课程名称、教练、时长、容量全部从课程带出，前端只传开课时间
        Long coachId = scheduleCreateDTO.getCoachId() == null ? course.getCoachId() : scheduleCreateDTO.getCoachId();
        Coach coach = requireAvailableCoach(coachId);
        if (scheduleCreateDTO.getStartTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("开始时间不能早于当前时间");
        }
        int duration = course.getDuration() == null ? 60 : course.getDuration();
        LocalDateTime endTime = scheduleCreateDTO.getStartTime().plusMinutes(duration);
        ensureNoOverlap(coach.getId(), scheduleCreateDTO.getStartTime(), endTime);
        int capacity = scheduleCreateDTO.getCapacity() == null
                ? (course.getCapacity() == null ? 10 : course.getCapacity())
                : scheduleCreateDTO.getCapacity();

        CourseSchedule schedule = buildSchedule(course, coach, capacity, scheduleCreateDTO.getRoom(),
                scheduleCreateDTO.getStartTime(), endTime);
        schedule.setRemark(scheduleCreateDTO.getRemark() == null ? "" : scheduleCreateDTO.getRemark());
        courseScheduleMapper.insert(schedule);
        evictCourseListCache();
        return toVO(courseScheduleMapper.selectById(schedule.getId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleBatchResultVO batchCreate(ScheduleBatchCreateDTO batchCreateDTO) {
        Course course = requireOnShelfCourse(batchCreateDTO.getCourseId());
        Long coachId = batchCreateDTO.getCoachId() == null ? course.getCoachId() : batchCreateDTO.getCoachId();
        Coach coach = requireAvailableCoach(coachId);
        // 1周一 ... 7周日，不传就连续7天
        List<Integer> daysOfWeek = batchCreateDTO.getDaysOfWeek() == null || batchCreateDTO.getDaysOfWeek().isEmpty()
                ? List.of(1, 2, 3, 4, 5, 6, 7)
                : batchCreateDTO.getDaysOfWeek();
        for (Integer day : daysOfWeek) {
            if (day == null || day < 1 || day > 7) {
                throw new BusinessException("排课星期只能是 1-7");
            }
        }
        // 时间点去重并排序，避免同一场重复生成
        List<LocalTime> startTimes = batchCreateDTO.getStartTimes().stream()
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        if (startTimes.isEmpty()) {
            throw new BusinessException("至少需要一个开课时间点");
        }

        int duration = course.getDuration() == null ? 60 : course.getDuration();
        int capacity = batchCreateDTO.getCapacity() == null
                ? (course.getCapacity() == null ? 10 : course.getCapacity())
                : batchCreateDTO.getCapacity();
        LocalDate startDate = batchCreateDTO.getStartDate();
        // 以开始日为基准的一整周，[基准日0点, 7天后0点) 左闭右开
        LocalDateTime weekStart = startDate.atStartOfDay();
        LocalDateTime weekEnd = startDate.plusDays(7).atStartOfDay();

        // 同一个课程同一时间点的已有排期，用于幂等跳过（表上没有唯一索引，只能应用层查重）
        Set<LocalDateTime> existedStartTimes = courseScheduleMapper.selectList(new LambdaQueryWrapper<CourseSchedule>()
                        .eq(CourseSchedule::getCourseId, course.getId())
                        .ge(CourseSchedule::getStartTime, weekStart)
                        .lt(CourseSchedule::getStartTime, weekEnd))
                .stream()
                .map(CourseSchedule::getStartTime)
                .collect(Collectors.toSet());

        // 该教练本周已有排期，内存里判断时间重叠，避免每条候选都查一次库
        List<LocalDateTime[]> busyRanges = courseScheduleMapper.selectList(new LambdaQueryWrapper<CourseSchedule>()
                        .eq(CourseSchedule::getCoachId, coach.getId())
                        .eq(CourseSchedule::getStatus, ScheduleStatusEnum.NORMAL.getCode())
                        .lt(CourseSchedule::getStartTime, weekEnd)
                        .gt(CourseSchedule::getEndTime, weekStart))
                .stream()
                .map(item -> new LocalDateTime[]{item.getStartTime(), item.getEndTime()})
                .collect(Collectors.toCollection(ArrayList::new));

        List<String> skipReasons = new ArrayList<>();
        int createdCount = 0;
        for (LocalDate date = startDate; date.isBefore(startDate.plusDays(7)); date = date.plusDays(1)) {
            if (!daysOfWeek.contains(date.getDayOfWeek().getValue())) {
                continue;
            }
            for (LocalTime time : startTimes) {
                LocalDateTime startTime = LocalDateTime.of(date, time);
                LocalDateTime endTime = startTime.plusMinutes(duration);
                if (!startTime.isAfter(LocalDateTime.now())) {
                    skipReasons.add(startTime.format(SKIP_TIME_FORMATTER) + " 已过开课时间，跳过");
                    continue;
                }
                if (existedStartTimes.contains(startTime)) {
                    skipReasons.add(startTime.format(SKIP_TIME_FORMATTER) + " 已存在排期，跳过");
                    continue;
                }
                // 区间重叠公式：新开始 < 旧结束 且 新结束 > 旧开始，两个条件同时成立即重叠
                // 用严格比较，上一场结束时间刚好等于下一场开始时间不算冲突
                boolean conflict = busyRanges.stream()
                        .anyMatch(range -> startTime.isBefore(range[1]) && endTime.isAfter(range[0]));
                if (conflict) {
                    skipReasons.add(startTime.format(SKIP_TIME_FORMATTER) + " 与教练已有排期重叠，跳过");
                    continue;
                }
                CourseSchedule schedule = buildSchedule(course, coach, capacity, batchCreateDTO.getRoom(), startTime, endTime);
                courseScheduleMapper.insert(schedule);
                // 本批新插入的也要参与后续去重和重叠判断
                existedStartTimes.add(startTime);
                busyRanges.add(new LocalDateTime[]{startTime, endTime});
                createdCount++;
            }
        }

        if (createdCount > 0) {
            evictCourseListCache();
        }

        ScheduleBatchResultVO result = new ScheduleBatchResultVO();
        result.setCreatedCount(createdCount);
        result.setSkippedCount(skipReasons.size());
        result.setSkipReasons(skipReasons);
        return result;
    }

    @Override
    public ScheduleVO cancel(Long id) {
        CourseSchedule schedule = courseScheduleMapper.selectById(id);
        if (schedule == null) {
            throw new BusinessException("排期不存在");
        }
        // 重复取消直接返回，保证接口幂等
        if (ScheduleStatusEnum.CANCELLED.getCode().equals(schedule.getStatus())) {
            return toVO(schedule);
        }
        if (schedule.getStartTime() != null && !schedule.getStartTime().isAfter(LocalDateTime.now())) {
            throw new BusinessException("课程已开始，无法取消");
        }
        if (schedule.getBookedCount() != null && schedule.getBookedCount() > 0) {
            throw new BusinessException("已有 " + schedule.getBookedCount() + " 人预约，请先处理会员预约");
        }
        // 取消是状态变更，不做物理删除，预约表还引用着 schedule_id
        schedule.setStatus(ScheduleStatusEnum.CANCELLED.getCode());
        courseScheduleMapper.updateById(schedule);
        evictCourseListCache();
        return toVO(schedule);
    }

    @Override
    public List<ScheduleVO> listByDate(LocalDate date, Integer type) {
        LocalDate targetDate = date == null ? LocalDate.now() : date;
        // 课程页免登录，缓存按日期+类型共享，30 分钟自动过期
        String key = RedisKeyConstant.appCacheKey("course:list", targetDate + ":" + (type == null ? "all" : type));
        List<ScheduleVO> cached = appCacheService.get(key, new TypeReference<List<ScheduleVO>>() {});
        if (cached != null) {
            return cached;
        }
        // [当天0点, 次日0点) 左闭右开区间，只查这一天状态正常的排期，按开始时间正序
        List<CourseSchedule> schedules = courseScheduleMapper.selectList(new LambdaQueryWrapper<CourseSchedule>()
                .eq(CourseSchedule::getStatus, ScheduleStatusEnum.NORMAL.getCode())
                .eq(type != null, CourseSchedule::getCourseType, type)
                .ge(CourseSchedule::getStartTime, targetDate.atStartOfDay())
                .lt(CourseSchedule::getStartTime, targetDate.plusDays(1).atStartOfDay())
                .orderByAsc(CourseSchedule::getStartTime));
        List<ScheduleVO> list = schedules.stream()
                .map(this::toAppVO)
                .toList();
        appCacheService.put(key, list);
        return list;
    }

    /**
     * 排期数据变更后清理小程序课程页缓存，所有日期/类型的缓存统一按前缀失效
     */
    private void evictCourseListCache() {
        appCacheService.deleteByPrefix(RedisKeyConstant.appCacheKeyPrefix("course:list"));
    }

    /**
     * 校验课程：必须存在且上架，下架课程不允许再生成排期
     */
    private Course requireOnShelfCourse(Long courseId) {
        Course course = courseMapper.selectById(courseId);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        if (CourseStatusEnum.OFF_SHELF.getCode().equals(course.getStatus())) {
            throw new BusinessException("课程已下架，无法生成排期");
        }
        return course;
    }

    /**
     * 校验教练：排期表的 coach_id 是 Not Null，团课也必须指定教练
     */
    private Coach requireAvailableCoach(Long coachId) {
        if (coachId == null) {
            throw new BusinessException("排期必须指定教练");
        }
        Coach coach = coachMapper.selectById(coachId);
        if (coach == null) {
            throw new BusinessException("教练不存在");
        }
        if (CoachStatusEnum.RESIGNED.getCode().equals(coach.getStatus())) {
            throw new BusinessException("该教练已离职，无法排期");
        }
        return coach;
    }

    /**
     * 同一个教练同一时间段只允许一场，区间重叠判断：新开始 < 旧结束 且 新结束 > 旧开始
     */
    private void ensureNoOverlap(Long coachId, LocalDateTime startTime, LocalDateTime endTime) {
        Long count = courseScheduleMapper.selectCount(new LambdaQueryWrapper<CourseSchedule>()
                .eq(CourseSchedule::getCoachId, coachId)
                .eq(CourseSchedule::getStatus, ScheduleStatusEnum.NORMAL.getCode())
                .lt(CourseSchedule::getStartTime, endTime)
                .gt(CourseSchedule::getEndTime, startTime));
        if (count != null && count > 0) {
            throw new BusinessException("该教练在此时间段已有排期");
        }
    }

    private CourseSchedule buildSchedule(Course course, Coach coach, Integer capacity, String room,
                                         LocalDateTime startTime, LocalDateTime endTime) {
        CourseSchedule schedule = new CourseSchedule();
        schedule.setCourseId(course.getId());
        // course_type 是冗余字段，小程序按类型筛选依赖它，漏写会导致类型 tab 查不到数据
        schedule.setCourseType(course.getType());
        schedule.setCoachId(coach.getId());
        schedule.setCourseName(course.getName());
        schedule.setCoachName(coach.getName());
        schedule.setStartTime(startTime);
        schedule.setEndTime(endTime);
        schedule.setCapacity(capacity);
        schedule.setBookedCount(0);
        schedule.setRoom(room == null ? "" : room);
        schedule.setStatus(ScheduleStatusEnum.NORMAL.getCode());
        schedule.setRemark("");
        return schedule;
    }

    private ScheduleVO toVO(CourseSchedule schedule) {
        ScheduleVO vo = new ScheduleVO();
        BeanUtils.copyProperties(schedule, vo);
        vo.setScheduleId(schedule.getId());
        vo.setCourseTypeName(CourseTypeEnum.descOf(schedule.getCourseType()));
        vo.setStatusName(ScheduleStatusEnum.descOf(schedule.getStatus()));
        return vo;
    }

    /**
     * 小程序端：库里只有 0正常/1已取消，已过结束时间的按 2已结束 展示
     */
    private ScheduleVO toAppVO(CourseSchedule schedule) {
        ScheduleVO vo = toVO(schedule);
        if (ScheduleStatusEnum.NORMAL.getCode().equals(vo.getStatus())
                && vo.getEndTime() != null && vo.getEndTime().isBefore(LocalDateTime.now())) {
            vo.setStatus(ScheduleStatusEnum.FINISHED.getCode());
            vo.setStatusName(ScheduleStatusEnum.FINISHED.getDesc());
        }
        return vo;
    }
}
