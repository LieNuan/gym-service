package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.enums.MemberStatusEnum;
import com.blog.enums.MemberTypeEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.MemberService;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MemberServiceImpl implements MemberService {
    @Autowired
    private MemberMapper memberMapper;

    @Override
    public MemberVO getMemberById(Long id) {
        Member member = memberMapper.selectById(id);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        MemberVO memberVO = new MemberVO();
        BeanUtils.copyProperties(member, memberVO);
        // 编码翻译成文案
        memberVO.setMemberTypeName(MemberTypeEnum.descOf(member.getMemberType()));
        memberVO.setStatusName(MemberStatusEnum.descOf(member.getStatus()));
        // 计算距离到期还剩几天，已过期按 0 算
        if (member.getCardExpireDate() != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), member.getCardExpireDate());
            memberVO.setRemainDays(Math.max(days, 0));
        }
        return memberVO;
    }

    @Override
    public Long createMember(MemberCreateDTO dto) {
        // 手机号是会员唯一标识，先查重，避免落到数据库唯一索引报错
        Long count = memberMapper.selectCount(
                new LambdaQueryWrapper<Member>().eq(Member::getMobile, dto.getMobile()));
        if (count > 0) {
            throw new BusinessException("该手机号已存在会员");
        }
        LocalDate start = dto.getCardStartDate() == null ? LocalDate.now() : dto.getCardStartDate();
        LocalDate expire = dto.getCardExpireDate() == null
                ? calcExpireDate(start, dto.getMemberType())
                : dto.getCardExpireDate();
        if (expire.isBefore(start)) {
            throw new BusinessException("到期日不能早于生效日");
        }

        Member member = new Member();
        String memberNo = generateMemberNo();
        member.setMemberNo(memberNo);
        member.setMobile(dto.getMobile());
        // 后台新建的会员还没绑定微信，openid 列是 NOT NULL + 唯一索引，先用占位值
        member.setOpenid("ADMIN_" + memberNo);
        member.setMemberType(dto.getMemberType());
        member.setCardStartDate(start);
        member.setCardExpireDate(expire);
        member.setStatus(MemberStatusEnum.NORMAL.getCode());
        member.setRemark(dto.getRemark());
        memberMapper.insert(member);
        return member.getId();
    }

    @Override
    public void renewMember(Long id, MemberRenewDTO dto) {
        Member member = memberMapper.selectById(id);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        if (MemberStatusEnum.CANCELLED.getCode().equals(member.getStatus())) {
            throw new BusinessException("已注销的会员不能续费");
        }
        // 未到期从原到期日往后叠加，已过期或没有到期日则从今天算
        LocalDate base = member.getCardExpireDate() == null
                || member.getCardExpireDate().isBefore(LocalDate.now())
                ? LocalDate.now() : member.getCardExpireDate();
        member.setMemberType(dto.getMemberType());
        member.setCardExpireDate(calcExpireDate(base, dto.getMemberType()));
        member.setStatus(MemberStatusEnum.NORMAL.getCode());
        if (dto.getRemark() != null) {
            member.setRemark(dto.getRemark());
        }
        memberMapper.updateById(member);
    }

    // 月卡+1月，季卡+3月，年卡+1年
    private LocalDate calcExpireDate(LocalDate start, Integer memberType) {
        if (MemberTypeEnum.MONTH.getCode().equals(memberType)) {
            return start.plusMonths(1);
        }
        if (MemberTypeEnum.QUARTER.getCode().equals(memberType)) {
            return start.plusMonths(3);
        }
        if (MemberTypeEnum.YEAR.getCode().equals(memberType)) {
            return start.plusYears(1);
        }
        throw new BusinessException("会员类型不正确");
    }

    // 卡号规则：M + 年月日时分秒 + 3位随机数，例如 M20261213203015123
    private String generateMemberNo() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "M" + time + ThreadLocalRandom.current().nextInt(100, 1000);
    }
}
