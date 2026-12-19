package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.CourseScheduleService;
import com.blog.pojo.dto.ScheduleBatchCreateDTO;
import com.blog.pojo.dto.ScheduleCreateDTO;
import com.blog.pojo.dto.ScheduleQueryDTO;
import com.blog.pojo.vo.ScheduleBatchResultVO;
import com.blog.pojo.vo.ScheduleVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "排期管理", description = "课程排期的单条新建、批量生成与取消")
@RequestMapping("/api/admin/schedule")
public class ScheduleController {

    private final CourseScheduleService courseScheduleService;

    @Operation(summary = "分页查询排期")
    @GetMapping("/page")
    public Result<PageResult<ScheduleVO>> pageQuery(@ParameterObject ScheduleQueryDTO scheduleQueryDTO) {
        log.info("分页查询排期，page={}, pageSize={}, date={}, courseId={}, coachId={}, status={}",
                scheduleQueryDTO.getPage(), scheduleQueryDTO.getPageSize(), scheduleQueryDTO.getDate(),
                scheduleQueryDTO.getCourseId(), scheduleQueryDTO.getCoachId(), scheduleQueryDTO.getStatus());
        return Result.success(courseScheduleService.pageQuery(scheduleQueryDTO));
    }

    @Operation(summary = "新增排期")
    @PostMapping
    public Result<ScheduleVO> save(@RequestBody @Valid ScheduleCreateDTO scheduleCreateDTO) {
        log.info("新增排期:courseId={},coachId={},startTime={}", scheduleCreateDTO.getCourseId(),
                scheduleCreateDTO.getCoachId(), scheduleCreateDTO.getStartTime());
        return Result.success(courseScheduleService.save(scheduleCreateDTO));
    }

    @Operation(summary = "批量生成排期")
    @PostMapping("/batch")
    public Result<ScheduleBatchResultVO> batchCreate(@RequestBody @Valid ScheduleBatchCreateDTO scheduleBatchCreateDTO) {
        log.info("批量生成排期:courseId={},startDate={},daysOfWeek={},startTimes={}", scheduleBatchCreateDTO.getCourseId(),
                scheduleBatchCreateDTO.getStartDate(), scheduleBatchCreateDTO.getDaysOfWeek(),
                scheduleBatchCreateDTO.getStartTimes());
        return Result.success(courseScheduleService.batchCreate(scheduleBatchCreateDTO));
    }

    @Operation(summary = "取消排期")
    @DeleteMapping("/{id}")
    public Result<ScheduleVO> cancel(@PathVariable Long id) {
        log.info("取消排期:id={}", id);
        return Result.success(courseScheduleService.cancel(id));
    }
}
