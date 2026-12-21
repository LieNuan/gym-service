package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.DashboardService;
import com.blog.pojo.vo.DashboardStatsVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台首页统计接口
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
@Tag(name = "首页统计", description = "后台首页概览数据")
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "首页统计")
    @GetMapping("/stats")
    public Result<DashboardStatsVO> stats() {
        log.info("查询首页统计数据");
        return Result.success(dashboardService.stats());
    }
}
