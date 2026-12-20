package com.blog.gymserver.controller.user;

import com.blog.gymserver.service.AuthService;
import com.blog.pojo.dto.MemberLoginDTO;
import com.blog.pojo.vo.MemberLoginVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序认证接口
 */
@Slf4j
@RestController
@RequestMapping("/api/app/auth")
@RequiredArgsConstructor
@Tag(name = "会员端-认证", description = "微信登录、退出登录")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "微信登录")
    @PostMapping("/login")
    public Result<MemberLoginVO> login(@RequestBody MemberLoginDTO dto) {
        log.info("小程序登录，code={}", dto.getCode());
        return Result.success(authService.login(dto));
    }
}
