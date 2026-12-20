package com.blog.gymserver.service;

import com.blog.pojo.dto.CheckinEntryDTO;
import com.blog.pojo.dto.CheckinQueryDTO;
import com.blog.pojo.vo.CheckinVO;
import com.blog.result.PageResult;
import jakarta.validation.Valid;

public interface CheckinService {

    CheckinVO checkinByBooking(Long bookingId);

    CheckinVO entry(@Valid CheckinEntryDTO checkinEntryDTO);

    PageResult<CheckinVO> pageQuery(CheckinQueryDTO checkinQueryDTO);
}
