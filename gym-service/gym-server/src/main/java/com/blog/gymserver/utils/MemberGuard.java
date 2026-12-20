package com.blog.gymserver.utils;

import com.blog.context.UserContext;
import com.blog.enums.MemberStatusEnum;
import com.blog.enums.MemberTypeEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.pojo.entity.Member;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 会员操作权限校验：非会员只读，浏览类接口不调用，操作类接口（选教练、预约课程等）开头调用一次
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemberGuard {

    private final MemberMapper memberMapper;

    /**
     * 校验当前登录会员是否具备操作资格，不通过直接抛业务异常
     *
     * @return 校验通过的会员，方法里可以直接用，省一次查询
     */
    public Member requireActiveMember() {
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            throw new BusinessException("未登录");
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        return validateMember(member);
    }

    /**
     * 校验会员档案本身的状态：冻结、注销、未开卡、卡过期都不放行
     * 小程序端从登录态取会员走 requireActiveMember，管理端（如入场核销）按手机号查出来后走这里，
     * 两端共用同一套规则，避免校验逻辑写两份以后改漏
     */
    public Member validateMember(Member member) {
        if (MemberStatusEnum.FROZEN.getCode().equals(member.getStatus())) {
            throw new BusinessException("账号已被冻结，请联系前台");
        }
        if (MemberStatusEnum.CANCELLED.getCode().equals(member.getStatus())) {
            throw new BusinessException("账号已注销");
        }
        if (MemberTypeEnum.NONE.getCode().equals(member.getMemberType())) {
            throw new BusinessException("请先到前台开通会员后再操作");
        }
        if (member.getCardExpireDate() == null || member.getCardExpireDate().isBefore(LocalDate.now())) {
            throw new BusinessException("会员卡已到期，请续费后再操作");
        }
        return member;
    }
}
