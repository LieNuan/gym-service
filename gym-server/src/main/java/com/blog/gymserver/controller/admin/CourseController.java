package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.CourseService;
import com.blog.pojo.dto.CourseCreateDTO;
import com.blog.pojo.dto.CourseQueryDTO;
import com.blog.pojo.dto.CourseUpdateDTO;
import com.blog.pojo.vo.CourseVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "课程管理",description = "课程模板的增删改查")
@RequestMapping("/api/admin/course")
public class CourseController {

    private final CourseService courseService;

    @GetMapping("/page")
    public Result<PageResult<CourseVO>> pageQuery(@ParameterObject CourseQueryDTO courseQueryDTO){
        log.info("分页查询课程，page={}, pageSize={}, keyword={}, type={}, coachId={}, level={}, status={}",
                courseQueryDTO.getPage(), courseQueryDTO.getPageSize(), courseQueryDTO.getKeyword(),
                courseQueryDTO.getType(), courseQueryDTO.getCoachId(),
                courseQueryDTO.getLevel(), courseQueryDTO.getStatus());
        return Result.success(courseService.pageQuery(courseQueryDTO));
    }

    @PostMapping
    public Result<CourseVO> save(@RequestBody @Valid CourseCreateDTO courseCreateDTO){
        log.info("新增课程:name={},type={},coachId={}",courseCreateDTO.getName(),courseCreateDTO.getType(),courseCreateDTO.getCoachId());
        return Result.success(courseService.save(courseCreateDTO));
    }

    @DeleteMapping("/{id}")
    public Result<CourseVO> delete(@PathVariable Long id){
        log.info("下架课程:id={}",id);
        return Result.success(courseService.delete(id));
    }

    @PutMapping("/{id}")
    public Result<CourseVO> update(@PathVariable Long id,@RequestBody @Valid CourseUpdateDTO courseUpdateDTO){
        log.info("修改课程:id={},name={},type={},coachId={}",id,courseUpdateDTO.getName(),courseUpdateDTO.getType(),courseUpdateDTO.getCoachId());
        return Result.success(courseService.update(id,courseUpdateDTO));
    }
}
