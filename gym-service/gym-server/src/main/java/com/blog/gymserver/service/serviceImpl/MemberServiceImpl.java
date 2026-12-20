package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.blog.constant.RedisKeyConstant;
import com.blog.context.UserContext;
import com.blog.enums.MemberStatusEnum;
import com.blog.enums.MemberTypeEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.AuthService;
import com.blog.gymserver.service.MemberService;
import com.blog.gymserver.utils.MemberNoUtil;
import com.blog.pojo.dto.MemberBindMobileDTO;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberOpenCardDTO;
import com.blog.pojo.dto.MemberProfileUpdateDTO;
import com.blog.pojo.dto.MemberQueryDTO;
import com.blog.pojo.dto.MemberRenewDTO;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberLoginVO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.PageResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    //后台按手机号开卡时 openid 的占位前缀，小程序绑定手机号时据此判断能否认领
    private static final String ADMIN_OPENID_PREFIX = "ADMIN_";
    //被认领后空壳记录的 openid 占位前缀，让出唯一索引给真实档案
    private static final String MERGED_OPENID_PREFIX = "MERGED_";

    private final MemberMapper memberMapper;
    private final AuthService authService;
    private final StringRedisTemplate redisTemplate;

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
        LocalDate start = dto.getCardStartDate() == null ? LocalDate.now() : dto.getCardStartDate();
        LocalDate expire = dto.getCardExpireDate() == null
                ? calcExpireDate(start, dto.getMemberType())
                : dto.getCardExpireDate();
        if (expire.isBefore(start)) {
            throw new BusinessException("到期日不能早于生效日");
        }

        // 手机号是会员唯一标识，先查重，避免落到数据库唯一索引报错
        Member exist = findMemberByMobile(dto.getMobile());
        if (exist != null) {
            // 小程序先绑定了手机号但还没开卡，直接在这条记录上开卡，不再新建
            if (!MemberTypeEnum.NONE.getCode().equals(exist.getMemberType())) {
                throw new BusinessException("该手机号已存在会员");
            }
            exist.setMemberType(dto.getMemberType());
            exist.setCardStartDate(start);
            exist.setCardExpireDate(expire);
            exist.setStatus(MemberStatusEnum.NORMAL.getCode());
            exist.setRemark(dto.getRemark());
            memberMapper.updateById(exist);
            log.info("为已绑定手机号的非会员开卡，memberId={}, mobile={}, memberType={}",
                    exist.getId(), exist.getMobile(), dto.getMemberType());
            return exist.getId();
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

    @Override
    public MemberVO getProfile() {
        // memberId 由拦截器写入，接口层不接受前端传 id
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            throw new BusinessException("未登录");
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        return toVO(member);
    }

    @Override
    public MemberVO updateProfile(MemberProfileUpdateDTO dto) {
        // memberId 由拦截器写入，接口层不接受前端传 id
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            throw new BusinessException("未登录");
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        // copyProperties 会把 null 字段也盖到 member 上，但 updateById 忽略 null 字段，
        // 等效于「传了才更新」的部分更新语义
        BeanUtils.copyProperties(dto, member);
        memberMapper.updateById(member);
        log.info("会员编辑资料，memberId={}", memberId);
        // 重新查一次再转 VO：内存里的 member 被 null 覆盖过，直接转会把没传的字段显示成空
        return toVO(memberMapper.selectById(memberId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberLoginVO bindMobile(MemberBindMobileDTO dto) {
        Long currentId = UserContext.getMemberId();
        if (currentId == null) {
            throw new BusinessException("未登录");
        }
        //当前登录记录：登录时按 openid 自动注册的那条，默认非会员
        Member current = memberMapper.selectById(currentId);
        if (current == null) {
            throw new BusinessException("会员不存在");
        }

        Member target = findMemberByMobile(dto.getMobile());
        //后台还没有这个手机号的档案：先登记手机号，会员类型仍是非会员，前台开卡时直接给这条记录开卡
        if (target == null || target.getId().equals(currentId)) {
            current.setMobile(dto.getMobile());
            memberMapper.updateById(current);
            log.info("绑定手机号，memberId={}, mobile={}", currentId, dto.getMobile());
            return authService.issueToken(current);
        }

        //手机号已经绑过真实微信，不能抢别人的档案
        if (!target.getOpenid().startsWith(ADMIN_OPENID_PREFIX)) {
            throw new BusinessException("该手机号已绑定其他微信");
        }
        if (MemberStatusEnum.CANCELLED.getCode().equals(target.getStatus())) {
            throw new BusinessException("该手机号会员已注销，请联系前台");
        }
        if (MemberStatusEnum.FROZEN.getCode().equals(target.getStatus())) {
            throw new BusinessException("该手机号会员已被冻结，请联系前台");
        }

        //当前微信的 openid 先存下来，后面空壳记录要改掉自己的 openid 让位
        String openid = current.getOpenid();

        //空壳记录的 openid 先让位：逻辑删除不会释放 uk_openid 唯一索引，直接迁移会撞唯一键
        current.setOpenid(MERGED_OPENID_PREFIX + currentId + "_" + System.currentTimeMillis());
        memberMapper.updateById(current);
        memberMapper.deleteById(currentId);

        //后台档案认领当前微信的 openid，会员类型、卡到期日全部继承
        target.setOpenid(openid);
        //档案上缺失的资料用微信侧资料补齐
        if (!StringUtils.hasText(target.getNickname())) {
            target.setNickname(current.getNickname());
        }
        if (!StringUtils.hasText(target.getAvatarUrl())) {
            target.setAvatarUrl(current.getAvatarUrl());
        }
        if (target.getGender() == null || target.getGender() == 0) {
            target.setGender(current.getGender());
        }
        target.setLastLoginTime(LocalDateTime.now());
        memberMapper.updateById(target);

        //旧 token 对应的登录态立即作废，前端要保存新返回的 token
        redisTemplate.delete(RedisKeyConstant.loginTokenKey(currentId));
        log.info("会员认领成功，空壳 memberId={} 合并到档案 memberId={}, memberType={}",
                currentId, target.getId(), target.getMemberType());
        return authService.issueToken(target);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberVO openCard(MemberOpenCardDTO dto) {
        Long memberId = UserContext.getMemberId();
        if (memberId == null) {
            throw new BusinessException("未登录");
        }
        Member member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new BusinessException("会员不存在");
        }
        if (MemberStatusEnum.CANCELLED.getCode().equals(member.getStatus())) {
            throw new BusinessException("账号已注销，请联系前台");
        }
        if (MemberStatusEnum.FROZEN.getCode().equals(member.getStatus())) {
            throw new BusinessException("账号已被冻结，请联系前台");
        }

        //未到期从原到期日往后叠加，非会员或已过期从今天算
        LocalDate base = member.getCardExpireDate() == null
                || member.getCardExpireDate().isBefore(LocalDate.now())
                ? LocalDate.now() : member.getCardExpireDate();
        member.setMemberType(dto.getMemberType());
        if (member.getCardStartDate() == null) {
            member.setCardStartDate(LocalDate.now());
        }
        member.setCardExpireDate(calcExpireDate(base, dto.getMemberType()));
        member.setStatus(MemberStatusEnum.NORMAL.getCode());
        memberMapper.updateById(member);
        //模拟支付：这里不接支付网关，直接开卡成功
        log.info("小程序在线开卡成功，memberId={}, memberType={}, cardExpireDate={}",
                memberId, dto.getMemberType(), member.getCardExpireDate());
        return toVO(member);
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
