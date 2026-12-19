package com.blog.gymserver.service;

import com.blog.pojo.dto.CoachCreateDTO;
import com.blog.pojo.dto.CoachQueryDTO;
import com.blog.pojo.dto.CoachUpdateDTO;
import com.blog.pojo.vo.CoachVO;
import com.blog.result.PageResult;
import jakarta.validation.Valid;

public interface CoachService {
    PageResult<CoachVO> pageQuery(CoachQueryDTO coachQueryDTO);

    CoachVO save(@Valid CoachCreateDTO coachCreateDTO);

    CoachVO delete(Long id);

    CoachVO update(Long id,@Valid CoachUpdateDTO coachUpdateDTO);
}
