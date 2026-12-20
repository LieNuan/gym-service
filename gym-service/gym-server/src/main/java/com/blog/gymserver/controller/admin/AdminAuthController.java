package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.AdminAuthService;
import com.blog.pojo.dto.AdminLoginDTO;
import com.blog.pojo.vo.AdminLoginVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台认证接口：登录接口本身必须放行，否则没人能登进来
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/auth")
@RequiredArgsConstructor
@Tag(name = "后台认证", description = "管理员账号登录")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @Operation(summary = "管理员登录")
    @PostMapping("/login")
    public Result<AdminLoginVO> login(@RequestBody @Valid AdminLoginDTO adminLoginDTO) {
        log.info("管理员登录，username={}", adminLoginDTO.getUsername());
        return Result.success(adminAuthService.login(adminLoginDTO));
    }
}
