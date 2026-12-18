package com.blog.gymserver.service;


import com.blog.pojo.dto.MemberLoginDTO;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberLoginVO;

//微信小程序登陆
public interface AuthService {
    MemberLoginVO login(MemberLoginDTO dto);

    //给指定会员签发token并写入redis登录态，登录和绑定手机号后换号复用
    MemberLoginVO issueToken(Member member);
}
