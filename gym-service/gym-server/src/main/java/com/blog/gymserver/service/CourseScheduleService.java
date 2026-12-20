package com.blog.gymserver.service;

import com.blog.pojo.dto.ScheduleBatchCreateDTO;
import com.blog.pojo.dto.ScheduleCreateDTO;
import com.blog.pojo.dto.ScheduleQueryDTO;
import com.blog.pojo.vo.ScheduleBatchResultVO;
import com.blog.pojo.vo.ScheduleVO;
import com.blog.result.PageResult;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

public interface CourseScheduleService {

    PageResult<ScheduleVO> pageQuery(ScheduleQueryDTO scheduleQueryDTO);

    ScheduleVO save(@Valid ScheduleCreateDTO scheduleCreateDTO);

    ScheduleBatchResultVO batchCreate(@Valid ScheduleBatchCreateDTO scheduleBatchCreateDTO);

    ScheduleVO cancel(Long id);

    /**
     * 小程序课程页：按日期查排期，date 为空取今天
     */
    List<ScheduleVO> listByDate(LocalDate date, Integer type);
}
