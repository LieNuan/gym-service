package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.BookingService;
import com.blog.pojo.dto.BookingCancelDTO;
import com.blog.pojo.dto.BookingCreateDTO;
import com.blog.pojo.dto.BookingQueryDTO;
import com.blog.pojo.vo.BookingVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 小程序预约接口：预约、取消、我的预约
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "小程序预约", description = "课程预约、取消预约与我的预约列表")
@RequestMapping("/api/app/booking")
public class BookingAppController {

    private final BookingService bookingService;

    @Operation(summary = "预约课程")
    @PostMapping
    public Result<BookingVO> create(@RequestBody @Valid BookingCreateDTO bookingCreateDTO) {
        log.info("小程序预约课程，scheduleId={}", bookingCreateDTO.getScheduleId());
        return Result.success(bookingService.create(bookingCreateDTO));
    }

    @Operation(summary = "取消预约")
    @PostMapping("/{id}/cancel")
    public Result<BookingVO> cancel(@PathVariable Long id,
                                    @RequestBody(required = false) @Valid BookingCancelDTO bookingCancelDTO) {
        log.info("小程序取消预约，bookingId={}, reason={}", id,
                bookingCancelDTO == null ? null : bookingCancelDTO.getCancelReason());
        return Result.success(bookingService.cancel(id, bookingCancelDTO));
    }

    @Operation(summary = "我的预约分页查询")
    @GetMapping
    public Result<PageResult<BookingVO>> pageQuery(@ParameterObject BookingQueryDTO bookingQueryDTO) {
        log.info("我的预约分页查询，page={}, pageSize={}, status={}", bookingQueryDTO.getPage(),
                bookingQueryDTO.getPageSize(), bookingQueryDTO.getStatus());
        return Result.success(bookingService.pageQuery(bookingQueryDTO));
    }

    /**
     * 课程页打「已预约」标记用，日期为空取今天
     */
    @Operation(summary = "查询指定日期已预约的排期ID列表")
    @GetMapping("/booked")
    public Result<List<Long>> bookedScheduleIds(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        log.info("查询当前会员已预约的排期，date={}", date);
        return Result.success(bookingService.bookedScheduleIds(date));
    }
}
