package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.CourseScheduleService;
import com.blog.pojo.vo.ScheduleVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 小程序课程页：按日期查排期，路径与小程序端请求保持一致
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "小程序课程", description = "小程序课程排期查询")
@RequestMapping("/api/app/courses")
public class CourseAppController {

    private final CourseScheduleService courseScheduleService;

    @Operation(summary = "按日期查询课程排期")
    @GetMapping
    public Result<List<ScheduleVO>> listByDate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Integer type) {
        log.info("小程序查询课程排期：date={}, type={}", date, type);
        return Result.success(courseScheduleService.listByDate(date, type));
    }
}
