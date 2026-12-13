package com.blog.gymserver.controller.admin;

import com.blog.gymserver.service.MemberService;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.Result;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/member")
public class MemberController {

    @Autowired
    private MemberService memberService;

    //根据Id查询用户
    @GetMapping("/{id}")
    public Result<MemberVO> getMemberById(@PathVariable Long id){
        return Result.success(memberService.getMemberById(id));
    }

    //新增会员并开卡，返回新会员的 id
    @PostMapping
    public Result<Long> createMember(@RequestBody @Valid MemberCreateDTO dto){
        return Result.success(memberService.createMember(dto));
    }

    //会员续费：在原到期日基础上叠加，已过期则从今天算
    @PutMapping("/{id}/renew")
    public Result<Void> renewMember(@PathVariable Long id, @RequestBody @Valid MemberRenewDTO dto){
        memberService.renewMember(id, dto);
        return Result.success();
    }
}
