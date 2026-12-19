package com.blog.gymserver.config;

import com.blog.enums.AdminUserStatusEnum;
import com.blog.gymserver.mapper.AdminUserMapper;
import com.blog.pojo.entity.AdminUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 启动时保证至少有一个可登录的管理员账号：
 * 表里一个管理员都没有时自动创建默认账号，避免首次部署后没人能登录后台
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final AdminUserMapper adminUserMapper;

    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        Long count = adminUserMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        AdminUser admin = new AdminUser();
        admin.setUsername("admin");
        //默认密码 admin123，生产环境登录后应立即修改
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setNickname("超级管理员");
        admin.setStatus(AdminUserStatusEnum.ENABLED.getCode());
        admin.setCreatedAt(LocalDateTime.now());
        admin.setUpdatedAt(LocalDateTime.now());
        adminUserMapper.insert(admin);
        log.warn("未检测到管理员账号，已创建默认管理员：admin / admin123，请登录后尽快修改密码");
    }
}
