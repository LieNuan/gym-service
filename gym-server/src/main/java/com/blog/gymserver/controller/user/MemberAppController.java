package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.MemberService;
import com.blog.pojo.dto.MemberBindMobileDTO;
import com.blog.pojo.dto.MemberOpenCardDTO;
import com.blog.pojo.dto.MemberProfileUpdateDTO;
import com.blog.pojo.vo.MemberLoginVO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端会员接口
 * 类名与 admin 端 MemberController 区分，否则默认 bean 名冲突
 */
@Slf4j
@RestController
@RequestMapping("/api/app/member")
@RequiredArgsConstructor
@Tag(name = "小程序会员", description = "个人信息、绑定手机号、在线开卡")
public class MemberAppController {
    private final MemberService memberService;

    @Operation(summary = "查询个人信息")
    @GetMapping("/profile")
    public Result<MemberVO> getProfile() {
        return Result.success(memberService.getProfile());
    }

    //编辑个人资料：传了才更新，不传的字段保持原值
    @Operation(summary = "编辑个人资料")
    @PutMapping("/profile")
    public Result<MemberVO> updateProfile(@RequestBody @Valid MemberProfileUpdateDTO dto) {
        log.info("小程序编辑个人资料，nickname={}, gender={}", dto.getNickname(), dto.getGender());
        return Result.success(memberService.updateProfile(dto));
    }

    //绑定手机号认领后台已开卡的会员档案，返回新 token
    @Operation(summary = "绑定手机号认领会员档案")
    @PostMapping("/bind-mobile")
    public Result<MemberLoginVO> bindMobile(@RequestBody @Valid MemberBindMobileDTO dto) {
        log.info("小程序绑定手机号，mobile={}", dto.getMobile());
        return Result.success(memberService.bindMobile(dto));
    }

    //在线开卡（模拟支付），开卡成功后直接返回最新会员信息
    @Operation(summary = "在线开卡")
    @PostMapping("/open-card")
    public Result<MemberVO> openCard(@RequestBody @Valid MemberOpenCardDTO dto) {
        log.info("小程序在线开卡，memberType={}", dto.getMemberType());
        return Result.success(memberService.openCard(dto));
    }
}
