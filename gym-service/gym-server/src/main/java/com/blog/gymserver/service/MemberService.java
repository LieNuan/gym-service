package com.blog.gymserver.service;

import com.blog.pojo.dto.MemberBindMobileDTO;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberOpenCardDTO;
import com.blog.pojo.dto.MemberProfileUpdateDTO;
import com.blog.pojo.dto.MemberQueryDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.vo.MemberLoginVO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.PageResult;

public interface MemberService {
    MemberVO getMemberByMobile(String mobile);

    Long createMember(MemberCreateDTO dto);

    void renewMember(Long id, MemberRenewDTO dto);

    void cancelMemberByMobile(String mobile);

    PageResult<MemberVO> pageQuery(MemberQueryDTO memberQueryDTO);

    MemberVO getProfile();

    //小程序编辑个人资料：传了才更新，不传保持原值
    MemberVO updateProfile(MemberProfileUpdateDTO dto);

    //绑定手机号：后台已开卡的档案被当前微信认领，返回新token
    MemberLoginVO bindMobile(MemberBindMobileDTO dto);

    //小程序在线开卡（模拟支付），非会员开卡、已会员则顺延
    MemberVO openCard(MemberOpenCardDTO dto);
}
