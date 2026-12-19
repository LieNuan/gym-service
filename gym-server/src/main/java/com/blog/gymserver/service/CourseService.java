package com.blog.gymserver.service;

import com.blog.pojo.dto.CourseCreateDTO;
import com.blog.pojo.dto.CourseQueryDTO;
import com.blog.pojo.dto.CourseUpdateDTO;
import com.blog.pojo.vo.CourseVO;
import com.blog.result.PageResult;
import jakarta.validation.Valid;

public interface CourseService {
    PageResult<CourseVO> pageQuery(CourseQueryDTO courseQueryDTO);

    CourseVO save(@Valid CourseCreateDTO courseCreateDTO);

    CourseVO delete(Long id);

    CourseVO update(Long id,@Valid CourseUpdateDTO courseUpdateDTO);
}
