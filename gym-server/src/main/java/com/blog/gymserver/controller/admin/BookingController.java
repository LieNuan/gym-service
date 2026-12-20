package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.BookingService;
import com.blog.pojo.dto.BookingAdminQueryDTO;
import com.blog.pojo.vo.BookingAdminVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端预约查询：前台课程签到核销时按日期/手机号找待核销的预约
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/booking")
@Tag(name = "预约管理", description = "管理端预约查询，供前台签到核销使用")
public class BookingController {

    private final BookingService bookingService;

    @Operation(summary = "分页查询预约")
    @GetMapping("/page")
    public Result<PageResult<BookingAdminVO>> pageQuery(@ParameterObject BookingAdminQueryDTO bookingAdminQueryDTO) {
        log.info("管理端分页查询预约，page={}, pageSize={}, date={}, courseId={}, mobile={}, status={}",
                bookingAdminQueryDTO.getPage(), bookingAdminQueryDTO.getPageSize(),
                bookingAdminQueryDTO.getDate(), bookingAdminQueryDTO.getCourseId(),
                bookingAdminQueryDTO.getMobile(), bookingAdminQueryDTO.getStatus());
        return Result.success(bookingService.adminPageQuery(bookingAdminQueryDTO));
    }
}
