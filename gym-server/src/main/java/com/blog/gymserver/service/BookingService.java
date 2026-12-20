package com.blog.gymserver.service;

import com.blog.pojo.dto.BookingAdminQueryDTO;
import com.blog.pojo.dto.BookingCancelDTO;
import com.blog.pojo.dto.BookingCreateDTO;
import com.blog.pojo.dto.BookingQueryDTO;
import com.blog.pojo.vo.BookingAdminVO;
import com.blog.pojo.vo.BookingVO;
import com.blog.result.PageResult;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

public interface BookingService {

    /**
     * 小程序预约课程
     */
    BookingVO create(@Valid BookingCreateDTO bookingCreateDTO);

    /**
     * 小程序取消预约，cancelDTO 可以为空
     */
    BookingVO cancel(Long bookingId, @Valid BookingCancelDTO bookingCancelDTO);

    /**
     * 我的预约分页查询
     */
    PageResult<BookingVO> pageQuery(BookingQueryDTO bookingQueryDTO);

    /**
     * 指定日期下当前会员已预约（含已签到）的排期ID，课程页用来打「已预约」标记
     */
    List<Long> bookedScheduleIds(LocalDate date);

    /**
     * 管理端预约分页查询，按上课日期/课程/会员手机号/状态筛选
     */
    PageResult<BookingAdminVO> adminPageQuery(BookingAdminQueryDTO bookingAdminQueryDTO);
}
