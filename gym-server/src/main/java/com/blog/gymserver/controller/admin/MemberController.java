package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.MemberService;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberQueryDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.PageResult;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Tag(name = "会员管理", description = "后台会员开卡、续费、注销、查询")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/member")
public class MemberController {

    private final MemberService memberService;

    //根据手机号查询会员
    @Operation(summary = "根据手机号查询会员")
    @GetMapping("/{mobile}")
    public Result<MemberVO> getMemberByMobile(@PathVariable String mobile){
        log.info("查询会员，mobile={}", mobile);
        return Result.success(memberService.getMemberByMobile(mobile));
    }

    //新增会员并开卡，返回新会员的 id
    @Operation(summary = "新增会员并开卡")
    @PostMapping
    public Result<Long> createMember(@RequestBody @Valid MemberCreateDTO dto){
        log.info("新增会员，mobile={}, memberType={}, cardExpireDate={}",
                dto.getMobile(), dto.getMemberType(), dto.getCardExpireDate());
        return Result.success(memberService.createMember(dto));
    }

    //会员续费：在原到期日基础上叠加，已过期则从今天算
    @Operation(summary = "会员续费")
    @PutMapping("/{id}/renew")
    public Result<Void> renewMember(@PathVariable Long id, @RequestBody @Valid MemberRenewDTO dto){
        log.info("会员续费，id={}, memberType={}", id, dto.getMemberType());
        memberService.renewMember(id, dto);
        return Result.success();
    }

    //根据手机号注销会员：只改状态为注销，数据保留
    @Operation(summary = "注销会员")
    @PutMapping("/{mobile}/cancel")
    public Result<Void> cancelMember(@PathVariable String mobile){
        log.info("注销会员，mobile={}", mobile);
        memberService.cancelMemberByMobile(mobile);
        return Result.success();
    }

    //根据卡的类型、状态、关键字分页查询
    @Operation(summary = "分页查询会员")
    @GetMapping("/page")
    public Result<PageResult<MemberVO>> pageMembers(@Valid MemberQueryDTO dto){
        log.info("分页查询会员，page={}, pageSize={}, keyword={}, memberType={}, status={}",
                dto.getPage(), dto.getPageSize(), dto.getKeyword(), dto.getMemberType(), dto.getStatus());
        return Result.success(memberService.pageQuery(dto));
    }
}
