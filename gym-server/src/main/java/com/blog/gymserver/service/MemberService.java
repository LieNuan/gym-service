package com.blog.gymserver.service;

import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberQueryDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.PageResult;

public interface MemberService {
    MemberVO getMemberByMobile(String mobile);

    Long createMember(MemberCreateDTO dto);

    void renewMember(Long id, MemberRenewDTO dto);

    void cancelMemberByMobile(String mobile);

    PageResult<MemberVO> pageQuery(MemberQueryDTO memberQueryDTO);

    MemberVO getProfile();
}
