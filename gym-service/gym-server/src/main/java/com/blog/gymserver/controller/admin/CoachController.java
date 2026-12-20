package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.CoachService;
import com.blog.pojo.dto.CoachCreateDTO;
import com.blog.pojo.dto.CoachQueryDTO;
import com.blog.pojo.dto.CoachUpdateDTO;
import com.blog.pojo.vo.CoachVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "教练管理",description = "教练的增删改查")
@RequestMapping("/api/admin/coach")
public class CoachController {

    private final CoachService coachService;

    @Operation(summary = "分页查询教练")
    @GetMapping("/page")
    public Result<PageResult<CoachVO>> pageQuery(@ParameterObject CoachQueryDTO coachQueryDTO){
        log.info("分页查询教练，page={}, pageSize={}, keyword={}, status={}",
                coachQueryDTO.getPage(), coachQueryDTO.getPageSize(),
                coachQueryDTO.getKeyword(), coachQueryDTO.getStatus());
        return Result.success(coachService.pageQuery(coachQueryDTO));
    }

    @Operation(summary = "新增教练")
    @PostMapping
    public Result<CoachVO> save(@RequestBody @Valid CoachCreateDTO coachCreateDTO){
        log.info("新增教练:name={},mobile={}",coachCreateDTO.getName(),coachCreateDTO.getMobile());
        return Result.success(coachService.save(coachCreateDTO));
    }

    @Operation(summary = "教练离职")
    @DeleteMapping("/{id}")
    public Result<CoachVO> delete(@PathVariable Long id){
        return Result.success(coachService.delete(id));
    }

    @Operation(summary = "修改教练")
    @PutMapping("/{id}")
    public Result<CoachVO> update(@PathVariable Long id,@RequestBody @Valid CoachUpdateDTO coachUpdateDTO){
        log.info("修改教练:name={},mobile={}",coachUpdateDTO.getName(),coachUpdateDTO.getMobile());
        return Result.success(coachService.update(id,coachUpdateDTO));
    }
}
