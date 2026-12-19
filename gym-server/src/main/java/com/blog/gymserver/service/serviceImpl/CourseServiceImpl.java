package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.enums.CoachStatusEnum;
import com.blog.enums.CourseLevelEnum;
import com.blog.enums.CourseStatusEnum;
import com.blog.enums.CourseTypeEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.CoachMapper;
import com.blog.gymserver.mapper.CourseMapper;
import com.blog.gymserver.service.CourseService;
import com.blog.pojo.dto.CourseCreateDTO;
import com.blog.pojo.dto.CourseQueryDTO;
import com.blog.pojo.dto.CourseUpdateDTO;
import com.blog.pojo.entity.Coach;
import com.blog.pojo.entity.Course;
import com.blog.pojo.vo.CourseVO;
import com.blog.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class CourseServiceImpl implements CourseService {

    private final CourseMapper courseMapper;

    private final CoachMapper coachMapper;

    @Override
    public PageResult<CourseVO> pageQuery(CourseQueryDTO courseQueryDTO) {
        long pageNum = courseQueryDTO.getPage() == null || courseQueryDTO.getPage() < 1 ? 1 : courseQueryDTO.getPage();
        long pageSize = courseQueryDTO.getPageSize() == null || courseQueryDTO.getPageSize() < 1 ? 10 : courseQueryDTO.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }
        LambdaQueryWrapper<Course> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(courseQueryDTO.getKeyword())) {
            String keyWord = courseQueryDTO.getKeyword();
            wrapper.and(w -> w.like(Course::getName, keyWord)
                    .or().like(Course::getDescription, keyWord));
        }
        wrapper.eq(courseQueryDTO.getType() != null, Course::getType, courseQueryDTO.getType())
                .eq(courseQueryDTO.getCoachId() != null, Course::getCoachId, courseQueryDTO.getCoachId())
                .eq(courseQueryDTO.getLevel() != null, Course::getLevel, courseQueryDTO.getLevel())
                .eq(courseQueryDTO.getStatus() != null, Course::getStatus, courseQueryDTO.getStatus())
                .orderByAsc(Course::getSort)
                .orderByDesc(Course::getId);

        Page<Course> page = courseMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Course> records = page.getRecords();
        // 课程只存了 coachId，这里一次性批量捞回教练姓名，避免每条记录查一次教练
        Map<Long, String> coachNameMap = loadCoachNameMap(records);
        List<CourseVO> voList = records.stream()
                .map(course -> toVO(course, coachNameMap))
                .toList();
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Override
    public CourseVO save(CourseCreateDTO courseCreateDTO) {
        // coach_id 没有外键约束，数据库不会拦，必须在入库前校验教练是否存在且在职
        validateCoach(courseCreateDTO.getType(), courseCreateDTO.getCoachId());
        Course course = new Course();
        BeanUtils.copyProperties(courseCreateDTO, course);
        // 以下字段表结构是 Not Null，前端不传时在这里补默认值
        course.setDuration(course.getDuration() == null ? 60 : course.getDuration());
        course.setCapacity(course.getCapacity() == null ? 10 : course.getCapacity());
        course.setPrice(course.getPrice() == null ? BigDecimal.ZERO : course.getPrice());
        course.setLevel(course.getLevel() == null ? CourseLevelEnum.UNLIMITED.getCode() : course.getLevel());
        course.setSort(course.getSort() == null ? 0 : course.getSort());
        // 新增的课程默认上架
        course.setStatus(CourseStatusEnum.ON_SHELF.getCode());
        courseMapper.insert(course);
        return toVO(courseMapper.selectById(course.getId()));
    }

    @Override
    public CourseVO delete(Long id) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        if (CourseStatusEnum.OFF_SHELF.getCode().equals(course.getStatus())) {
            throw new BusinessException("课程已下架");
        }
        // 下架是状态变更，不做物理删除，排期表还在引用这个 course_id
        course.setStatus(CourseStatusEnum.OFF_SHELF.getCode());
        courseMapper.updateById(course);
        return toVO(course);
    }

    @Override
    public CourseVO update(Long id, CourseUpdateDTO courseUpdateDTO) {
        Course course = courseMapper.selectById(id);
        if (course == null) {
            throw new BusinessException("课程不存在");
        }
        // 从团课改成私教时 coachId 由空变有值，同样要走一遍教练校验
        validateCoach(courseUpdateDTO.getType(), courseUpdateDTO.getCoachId());
        BeanUtils.copyProperties(courseUpdateDTO, course);
        courseMapper.updateById(course);
        // 从私教改回团课时 coachId 传 null，updateById 默认忽略 null 字段，这里显式清空
        if (course.getCoachId() == null) {
            courseMapper.update(null, new LambdaUpdateWrapper<Course>()
                    .eq(Course::getId, id)
                    .set(Course::getCoachId, null));
        }
        return toVO(courseMapper.selectById(id));
    }

    /**
     * 校验课程与教练的绑定关系：私教必须绑定教练，绑定前教练必须存在且在职
     */
    private void validateCoach(Integer type, Long coachId) {
        if (CourseTypeEnum.PRIVATE.getCode().equals(type) && coachId == null) {
            throw new BusinessException("私教课程必须绑定教练");
        }
        if (coachId == null) {
            return;
        }
        Coach coach = coachMapper.selectById(coachId);
        if (coach == null) {
            throw new BusinessException("教练不存在");
        }
        if (CoachStatusEnum.RESIGNED.getCode().equals(coach.getStatus())) {
            throw new BusinessException("该教练已离职，无法绑定");
        }
    }

    /**
     * 批量查教练姓名，返回 id -> name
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

    private CourseVO toVO(Course course, Map<Long, String> coachNameMap) {
        CourseVO vo = new CourseVO();
        BeanUtils.copyProperties(course, vo);
        vo.setTypeName(CourseTypeEnum.descOf(course.getType()));
        vo.setLevelName(CourseLevelEnum.descOf(course.getLevel()));
        vo.setStatusName(CourseStatusEnum.descOf(course.getStatus()));
        if (course.getCoachId() != null) {
            vo.setCoachName(coachNameMap.get(course.getCoachId()));
        }
        return vo;
    }

    private CourseVO toVO(Course course) {
        return toVO(course, loadCoachNameMap(List.of(course)));
    }
}
