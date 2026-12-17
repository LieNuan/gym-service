package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.enums.MemberStatusEnum;
import com.blog.enums.MemberTypeEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.MemberService;
import com.blog.gymserver.utils.MemberNoUtil;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberQueryDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final MemberMapper memberMapper;

    @Override
    public MemberVO getMemberByMobile(String mobile) {
        Member member = findMemberByMobile(mobile);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        return toVO(member);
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
        String memberNo = MemberNoUtil.generate();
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

    @Override
    public void cancelMemberByMobile(String mobile) {
        Member member = findMemberByMobile(mobile);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        if (MemberStatusEnum.CANCELLED.getCode().equals(member.getStatus())) {
            throw new BusinessException("该会员已注销");
        }
        // 只改状态，会员数据、消费记录都保留
        member.setStatus(MemberStatusEnum.CANCELLED.getCode());
        memberMapper.updateById(member);
    }

    @Override
    public PageResult<MemberVO> pageQuery(MemberQueryDTO dto) {
        // GET 传空值或非法值会绑成 null/0/负数，这里统一兜底
        long pageNum = dto.getPage() == null || dto.getPage() < 1 ? 1 : dto.getPage();
        long pageSize = dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : dto.getPageSize();
        if (pageSize > 100) {
            pageSize = 100;
        }

        LambdaQueryWrapper<Member> wrapper = new LambdaQueryWrapper<>();
        // 关键字：卡号 / 手机号 / 昵称 任一命中，必须用 and 包成一组
        if (StringUtils.hasText(dto.getKeyword())) {
            String keyword = dto.getKeyword().trim();
            wrapper.and(w -> w.like(Member::getMemberNo, keyword)
                    .or().like(Member::getMobile, keyword)
                    .or().like(Member::getNickname, keyword));
        }
        // 条件成立才拼进 SQL
        wrapper.eq(dto.getMemberType() != null, Member::getMemberType, dto.getMemberType())
                .eq(dto.getStatus() != null, Member::getStatus, dto.getStatus())
                .orderByDesc(Member::getId);

        Page<Member> page = memberMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<MemberVO> voList = page.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(voList, page.getTotal(), page.getCurrent(), page.getSize());
    }

    //TODO


    @Override
    public MemberVO getProfile() {
        return null;
    }

    // 实体转 VO：翻译枚举、计算剩余天数
    private MemberVO toVO(Member member) {
        MemberVO memberVO = new MemberVO();
        BeanUtils.copyProperties(member, memberVO);
        memberVO.setMemberTypeName(MemberTypeEnum.descOf(member.getMemberType()));
        memberVO.setStatusName(MemberStatusEnum.descOf(member.getStatus()));
        if (member.getCardExpireDate() != null) {
            long days = ChronoUnit.DAYS.between(LocalDate.now(), member.getCardExpireDate());
            memberVO.setRemainDays(Math.max(days, 0));
        }
        return memberVO;
    }

    private Member findMemberByMobile(String mobile) {
        return memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getMobile, mobile)
                .last("limit 1"));
    }

    // 月卡+1月，季卡+3月，年卡+1年
    private LocalDate calcExpireDate(LocalDate start, Integer memberType)       {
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
}
