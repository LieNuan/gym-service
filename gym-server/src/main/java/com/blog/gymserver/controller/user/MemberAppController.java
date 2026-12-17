package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.MemberService;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序端会员接口
 * 类名与 admin 端 MemberController 区分，否则默认 bean 名冲突
 */
@RestController
@RequestMapping("/api/app/member")
@RequiredArgsConstructor
public class MemberAppController {
    private final MemberService memberService;

    @GetMapping("/profile")
    public Result<MemberVO> getProfile() {
        return Result.success(memberService.getProfile());
    }
}
