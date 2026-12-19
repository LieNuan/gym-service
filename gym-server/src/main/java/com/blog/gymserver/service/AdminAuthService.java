package com.blog.gymserver.service;

import com.blog.pojo.dto.AdminLoginDTO;
import com.blog.pojo.vo.AdminLoginVO;

public interface AdminAuthService {

    AdminLoginVO login(AdminLoginDTO adminLoginDTO);
}
