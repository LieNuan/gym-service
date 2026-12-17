package com.blog.gymserver.service;


import com.blog.pojo.dto.MemberLoginDTO;
import com.blog.pojo.vo.MemberLoginVO;

//微信小程序登陆
public interface AuthService {
    MemberLoginVO login(MemberLoginDTO dto);
}
