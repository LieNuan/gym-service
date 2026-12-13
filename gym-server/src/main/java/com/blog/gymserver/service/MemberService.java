package com.blog.gymserver.service;

import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.vo.MemberVO;

public interface MemberService {
    MemberVO getMemberById(Long id);

    Long createMember(MemberCreateDTO dto);

    void renewMember(Long id, MemberRenewDTO dto);
}
