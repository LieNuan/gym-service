package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.CheckinService;
import com.blog.pojo.dto.CheckinEntryDTO;
import com.blog.pojo.dto.CheckinQueryDTO;
import com.blog.pojo.vo.CheckinVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

/**
 * 签到管理：前台/教练到场核销，课程签到与纯入场两种
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "签到管理", description = "课程签到核销、会员入场与签到记录查询")
@RequestMapping("/api/admin/checkin")
public class CheckinController {

    private final CheckinService checkinService;

    @Operation(summary = "课程签到核销")
    @PostMapping("/booking/{bookingId}")
    public Result<CheckinVO> checkinByBooking(@PathVariable Long bookingId) {
        log.info("课程签到核销，bookingId={}", bookingId);
        return Result.success(checkinService.checkinByBooking(bookingId));
    }

    @Operation(summary = "会员入场签到")
    @PostMapping("/entry")
    public Result<CheckinVO> entry(@RequestBody @Valid CheckinEntryDTO checkinEntryDTO) {
        log.info("会员入场签到，mobile={}", checkinEntryDTO.getMobile());
        return Result.success(checkinService.entry(checkinEntryDTO));
    }

    @Operation(summary = "分页查询签到记录")
    @GetMapping("/page")
    public Result<PageResult<CheckinVO>> pageQuery(@ParameterObject CheckinQueryDTO checkinQueryDTO) {
        log.info("分页查询签到记录，page={}, pageSize={}, mobile={}, checkinType={}, date={}",
                checkinQueryDTO.getPage(), checkinQueryDTO.getPageSize(), checkinQueryDTO.getMobile(),
                checkinQueryDTO.getCheckinType(), checkinQueryDTO.getDate());
        return Result.success(checkinService.pageQuery(checkinQueryDTO));
    }
}
