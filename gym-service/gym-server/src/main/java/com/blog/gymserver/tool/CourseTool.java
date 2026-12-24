package com.blog.gymserver.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.enums.CoachStatusEnum;
import com.blog.enums.CourseLevelEnum;
import com.blog.enums.CourseStatusEnum;
import com.blog.enums.CourseTypeEnum;
import com.blog.enums.ScheduleStatusEnum;
import com.blog.gymserver.mapper.CoachMapper;
import com.blog.gymserver.mapper.CourseMapper;
import com.blog.gymserver.mapper.CourseScheduleMapper;
import com.blog.pojo.entity.Coach;
import com.blog.pojo.entity.Course;
import com.blog.pojo.entity.CourseSchedule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI 助手可调用的业务查询工具集合
 * <p>
 * 原理说明：模型本身不能访问数据库，@Tool 注解的方法只是「暴露给模型的普通 Java 方法」。
 * 真实流程是：用户提问 -> 模型根据工具描述决定调用哪个方法 -> Spring AI 在本地反射执行该方法查库
 * -> 把返回值序列化成 JSON 喂回模型 -> 模型拿着真实数据组织语言回答。
 * <p>
 * 注意：工具执行发生在 Reactor 回调线程，ThreadLocal 里的 UserContext 拿不到 memberId，
 * 所以这里只提供课程、排期、教练这类公共数据查询；「我的预约」「我的会员卡」等带登录身份的查询不能放进来。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CourseTool {

    /**
     * 单次工具调用最多返回的条数，避免一次性把整张表塞给模型浪费 token
     */
    private static final int MAX_RESULT_SIZE = 20;

    /**
     * 排期时间展示格式，只给模型看时分即可
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final CourseMapper courseMapper;
    private final CoachMapper coachMapper;
    private final CourseScheduleMapper courseScheduleMapper;

    /**
     * 查询当前在售的课程列表
     *
     * @param type    课程类型，可传「团课」或「私教」，不传查全部
     * @param keyword 按课程名称或课程介绍模糊匹配的关键词，不传不过滤
     * @return 课程简要信息列表
     */
    @Tool(name = "listCourses",
            description = "查询健身房当前在售（上架）的课程列表，返回课程名称、类型、单次时长、容量、价格、难度、教练姓名和介绍。"
                    + "当用户询问「有什么课」「有哪些团课/私教课」「课程多少钱」「某门课的介绍」时调用。")
    public List<CourseInfo> listCourses(
            @ToolParam(required = false, description = "课程类型，只能填「团课」或「私教」，不传表示查询全部类型") String type,
            @ToolParam(required = false, description = "按课程名称或课程介绍模糊搜索的关键词，不传表示不过滤") String keyword) {
        log.info("AI 调用工具 listCourses：type={}, keyword={}", type, keyword);

        Integer typeCode = parseType(type);
        String key = StringUtils.hasText(keyword) ? keyword.trim() : null;

        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                // 只查上架课程，下架课程不对外展示
                .eq(Course::getStatus, CourseStatusEnum.ON_SHELF.getCode())
                .eq(typeCode != null, Course::getType, typeCode)
                // 关键词用 and 包成独立条件组，避免 or 破坏前面 status、type 的与关系
                .and(key != null, w -> w.like(Course::getName, key).or().like(Course::getDescription, key))
                .orderByAsc(Course::getSort)
                .orderByDesc(Course::getId)
                // MAX_RESULT_SIZE 是常量，直接拼接不存在 SQL 注入风险
                .last("LIMIT " + MAX_RESULT_SIZE));

        // 课程只存了 coachId，一次性批量查回教练姓名，避免逐条查库（N+1 问题）
        Map<Long, String> coachNameMap = loadCoachNameMap(courses);
        return courses.stream()
                .map(course -> new CourseInfo(
                        course.getId(),
                        course.getName(),
                        CourseTypeEnum.descOf(course.getType()),
                        course.getDuration(),
                        course.getCapacity(),
                        course.getPrice(),
                        CourseLevelEnum.descOf(course.getLevel()),
                        course.getCoachId() == null ? "" : coachNameMap.getOrDefault(course.getCoachId(), ""),
                        course.getDescription()))
                .toList();
    }

    /**
     * 查询某一天尚未开始的课程排期
     *
     * @param date 日期，格式 yyyy-MM-dd，不传默认查今天
     * @param type 课程类型，可传「团课」或「私教」，不传查全部
     * @return 排期列表，按开课时间正序
     */
    @Tool(name = "listSchedules",
            description = "查询健身房某一天还没开始的课程排期，返回课程名称、课程类型、教练姓名、开始和结束时间、上课地点、剩余名额。"
                    + "当用户询问「今天/明天有什么课」「几点有课」「某门课什么时候开」「还有没有名额」时调用。")
    public List<ScheduleInfo> listSchedules(
            @ToolParam(required = false, description = "查询日期，格式 yyyy-MM-dd，例如 2026-12-25，不传表示查今天") String date,
            @ToolParam(required = false, description = "课程类型，只能填「团课」或「私教」，不传表示查询全部类型") String type) {
        log.info("AI 调用工具 listSchedules：date={}, type={}", date, type);

        LocalDate targetDate = parseDate(date);
        Integer typeCode = parseType(type);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dayStart = targetDate.atStartOfDay();
        LocalDateTime dayEnd = targetDate.plusDays(1).atStartOfDay();
        // 只查还没开始的排期：起始时间取「当天0点」和「当前时间」里更晚的那个
        LocalDateTime from = dayStart.isAfter(now) ? dayStart : now;
        if (!from.isBefore(dayEnd)) {
            // 例如查过去的日期，当天已经没有任何未开始的排期，直接返回空列表
            return List.of();
        }

        List<CourseSchedule> schedules = courseScheduleMapper.selectList(new LambdaQueryWrapper<CourseSchedule>()
                // 只查正常状态的排期，已取消的不展示
                .eq(CourseSchedule::getStatus, ScheduleStatusEnum.NORMAL.getCode())
                .eq(typeCode != null, CourseSchedule::getCourseType, typeCode)
                .ge(CourseSchedule::getStartTime, from)
                .lt(CourseSchedule::getStartTime, dayEnd)
                .orderByAsc(CourseSchedule::getStartTime)
                .last("LIMIT " + MAX_RESULT_SIZE));

        return schedules.stream()
                .map(schedule -> new ScheduleInfo(
                        schedule.getCourseName(),
                        CourseTypeEnum.descOf(schedule.getCourseType()),
                        schedule.getCoachName(),
                        schedule.getStartTime().format(TIME_FORMATTER),
                        schedule.getEndTime().format(TIME_FORMATTER),
                        schedule.getRoom(),
                        // 剩余名额 = 容量 - 已预约，兜底不小于 0，避免脏数据出现负数
                        Math.max(0, nullToZero(schedule.getCapacity()) - nullToZero(schedule.getBookedCount()))))
                .toList();
    }

    /**
     * 查询当前在职的教练列表
     *
     * @param keyword 按教练姓名或擅长方向模糊匹配的关键词，不传查全部在职教练
     * @return 教练简要信息列表
     */
    @Tool(name = "listCoaches",
            description = "查询健身房当前在职的教练列表，返回教练姓名、头衔、擅长方向、从业年限和个人简介。"
                    + "当用户询问「有哪些教练」「有没有擅长减脂/体态矫正的教练」「某个教练的介绍」时调用。")
    public List<CoachInfo> listCoaches(
            @ToolParam(required = false, description = "按教练姓名或擅长方向模糊搜索的关键词，不传表示查询全部在职教练") String keyword) {
        log.info("AI 调用工具 listCoaches：keyword={}", keyword);

        String key = StringUtils.hasText(keyword) ? keyword.trim() : null;

        List<Coach> coaches = coachMapper.selectList(new LambdaQueryWrapper<Coach>()
                // 只查在职教练，离职教练不对外展示
                .eq(Coach::getStatus, CoachStatusEnum.ON_JOB.getCode())
                .and(key != null, w -> w.like(Coach::getName, key).or().like(Coach::getSpecialty, key))
                .orderByAsc(Coach::getSort)
                .orderByDesc(Coach::getId)
                .last("LIMIT " + MAX_RESULT_SIZE));

        return coaches.stream()
                .map(coach -> new CoachInfo(
                        coach.getName(),
                        coach.getTitle(),
                        coach.getSpecialty(),
                        coach.getTeachYears(),
                        coach.getIntro()))
                .toList();
    }

    /**
     * 批量查教练姓名，返回 id -> name，避免逐条查询
     */
    private Map<Long, String> loadCoachNameMap(List<Course> courses) {
        Set<Long> coachIds = courses.stream()
                .map(Course::getCoachId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (coachIds.isEmpty()) {
            return Map.of();
        }
        return coachMapper.selectBatchIds(coachIds).stream()
                .collect(Collectors.toMap(Coach::getId, Coach::getName));
    }

    /**
     * 把模型传入的类型文案转成数据库编码：兼容「团课」「私教」以及「1」「2」
     * 不传或识别不了时返回 null，表示不过滤类型
     */
    private Integer parseType(String type) {
        if (!StringUtils.hasText(type)) {
            return null;
        }
        String value = type.trim();
        if (value.contains("团") || "1".equals(value)) {
            return CourseTypeEnum.GROUP.getCode();
        }
        if (value.contains("私") || "2".equals(value)) {
            return CourseTypeEnum.PRIVATE.getCode();
        }
        return null;
    }

    /**
     * 解析模型传入的日期字符串，不传默认今天
     * 格式非法时抛异常，Spring AI 会把错误信息回传给模型，让模型自行纠正参数后重试
     */
    private LocalDate parseDate(String date) {
        if (!StringUtils.hasText(date)) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(date.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("日期格式不正确，应为 yyyy-MM-dd，例如 2026-12-25");
        }
    }

    private int nullToZero(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 返回给模型的课程简要信息，只保留回答需要的字段，不直接暴露数据库实体
     */
    public record CourseInfo(Long id, String name, String type, Integer duration, Integer capacity,
                             BigDecimal price, String level, String coachName, String description) {
    }

    /**
     * 返回给模型的排期简要信息
     */
    public record ScheduleInfo(String courseName, String type, String coachName, String startTime,
                               String endTime, String room, Integer remaining) {
    }

    /**
     * 返回给模型的教练简要信息
     */
    public record CoachInfo(String name, String title, String specialty, Integer teachYears, String intro) {
    }
}
