package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.constant.RedisKeyConstant;
import com.blog.enums.AdminUserStatusEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.config.AdminJWTProperties;
import com.blog.gymserver.mapper.AdminUserMapper;
import com.blog.gymserver.service.AdminAuthService;
import com.blog.gymserver.utils.JwtUtil;
import com.blog.pojo.dto.AdminLoginDTO;
import com.blog.pojo.entity.AdminUser;
import com.blog.pojo.vo.AdminLoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Slf4j
@Service
public class AdminAuthServiceImpl implements AdminAuthService {

    private final AdminUserMapper adminUserMapper;

    private final AdminJWTProperties adminJwtProperties;

    private final StringRedisTemplate redisTemplate;

    private final PasswordEncoder passwordEncoder;

    @Override
    public AdminLoginVO login(AdminLoginDTO adminLoginDTO) {
        AdminUser admin = adminUserMapper.selectOne(new LambdaQueryWrapper<AdminUser>()
                .eq(AdminUser::getUsername, adminLoginDTO.getUsername()));
        // 账号不存在和密码错误给同一个提示，避免别人探测账号是否注册过
        if (admin == null || !passwordEncoder.matches(adminLoginDTO.getPassword(), admin.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (AdminUserStatusEnum.DISABLED.getCode().equals(admin.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系系统管理员");
        }

        // 管理端独立密钥签发 token，claim 用 adminId，与小程序端身份体系完全隔离
        String token = JwtUtil.createAdminJWT(adminJwtProperties.getSecret(),
                adminJwtProperties.getExpire().toMillis(), admin.getId());
        // Redis 存登录态花名册：重新登录会覆盖旧值，旧 token 随之作废
        redisTemplate.opsForValue().set(RedisKeyConstant.adminTokenKey(admin.getId()), token,
                adminJwtProperties.getExpire());

        AdminLoginVO vo = new AdminLoginVO();
        vo.setAdminId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setNickname(admin.getNickname());
        vo.setToken(token);
        log.info("管理员登录成功，adminId={}, username={}", admin.getId(), admin.getUsername());
        return vo;
    }
}
