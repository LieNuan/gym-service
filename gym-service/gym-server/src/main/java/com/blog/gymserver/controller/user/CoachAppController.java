package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.CoachService;
import com.blog.pojo.vo.AppCoachVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小程序教练页：在职教练列表，免登录浏览
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "小程序教练", description = "在职教练列表")
@RequestMapping("/api/app/coach")
public class CoachAppController {

    private final CoachService coachService;

    @Operation(summary = "在职教练列表")
    @GetMapping
    public Result<List<AppCoachVO>> list() {
        log.info("小程序查询在职教练列表");
        return Result.success(coachService.listAppCoaches());
    }
}
