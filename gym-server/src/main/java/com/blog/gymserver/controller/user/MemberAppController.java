package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.MemberService;
import com.blog.pojo.dto.MemberBindMobileDTO;
import com.blog.pojo.dto.MemberOpenCardDTO;
import com.blog.pojo.vo.MemberLoginVO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.Result;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
public class MemberAppController {
    private final MemberService memberService;

    @GetMapping("/profile")
    public Result<MemberVO> getProfile() {
        return Result.success(memberService.getProfile());
    }

    //绑定手机号认领后台已开卡的会员档案，返回新 token
    @PostMapping("/bind-mobile")
    public Result<MemberLoginVO> bindMobile(@RequestBody @Valid MemberBindMobileDTO dto) {
        log.info("小程序绑定手机号，mobile={}", dto.getMobile());
        return Result.success(memberService.bindMobile(dto));
    }

    //在线开卡（模拟支付），开卡成功后直接返回最新会员信息
    @PostMapping("/open-card")
    public Result<MemberVO> openCard(@RequestBody @Valid MemberOpenCardDTO dto) {
        log.info("小程序在线开卡，memberType={}", dto.getMemberType());
        return Result.success(memberService.openCard(dto));
    }
}
