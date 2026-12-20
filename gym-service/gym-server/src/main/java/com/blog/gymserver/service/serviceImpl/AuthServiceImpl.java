package com.blog.gymserver.service.serviceImpl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.blog.constant.RedisKeyConstant;
import com.blog.enums.MemberStatusEnum;
import com.blog.enums.MemberTypeEnum;
import com.blog.exception.BusinessException;
import com.blog.gymserver.config.JWTProperties;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.AuthService;
import com.blog.gymserver.utils.JwtUtil;
import com.blog.gymserver.utils.MemberNoUtil;
import com.blog.gymserver.utils.WxApiClient;
import com.blog.gymserver.utils.WxSession;
import com.blog.pojo.dto.MemberLoginDTO;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberLoginVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@RequiredArgsConstructor
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private final WxApiClient wxApiClient;
    private final MemberMapper memberMapper;
    private final JWTProperties jwtProperties;
    private final StringRedisTemplate redisTemplate;


    @Override
    public MemberLoginVO login(MemberLoginDTO dto) {
        if(!StringUtils.hasText(dto.getCode())){
            throw new BusinessException("登陆凭证不能为空");
        }
        //code换openid
        WxSession session = wxApiClient.code2Session(dto.getCode());
        String openId = session.getOpenid();
        log.info("微信登陆,openid:{}",openId);

        //按openid查会员
        Member member = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getOpenid, openId)
                .last("limit 1"));
        if(member==null){
            //首次登陆直接注册
            member = register(dto,openId);
        }else{
            checkStatus(member);
            refreshLoginInfo(member,dto);
        }
        //签发token并写入redis登录态
        return issueToken(member);
    }

    @Override
    public MemberLoginVO issueToken(Member member) {
        //签发token,payload只放memberId
        String token = JwtUtil.createJWT(jwtProperties.getSecret()
                ,jwtProperties.getExpire().toMillis()
                ,member.getId());

        //写入redis,存允许访问的名单
        redisTemplate.opsForValue().set(RedisKeyConstant.loginTokenKey(member.getId()),token
                ,jwtProperties.getExpire());

        //返回VO
        MemberLoginVO vo = new MemberLoginVO();
        vo.setMemberId(member.getId());
        vo.setToken(token);
        vo.setNickname(member.getNickname());
        vo.setAvatarUrl(member.getAvatarUrl());
        return vo;
    }

    private Member register(MemberLoginDTO dto,String openId){
        Member member = new Member();
        member.setOpenid(openId);
        member.setMemberNo(MemberNoUtil.generate());
        member.setNickname(StringUtils.hasText(dto.getNickname()) ? dto.getNickname() : "健身会员");
        member.setAvatarUrl(dto.getAvatarUrl());
        member.setGender(dto.getGender() == null ? 0 : dto.getGender());

        //开卡后才知道
        member.setMemberType(MemberTypeEnum.NONE.getCode());
        member.setStatus(MemberStatusEnum.NORMAL.getCode());
        member.setLastLoginTime(LocalDateTime.now());
        memberMapper.insert(member);
        log.info("新会员注册成功，memberId={}, memberNo={}", member.getId(), member.getMemberNo());
        return member;
    }

    private void refreshLoginInfo(Member member,MemberLoginDTO dto){
        if(StringUtils.hasText(dto.getNickname())){
            member.setNickname(dto.getNickname());
        }
        if(StringUtils.hasText(dto.getAvatarUrl())){
            member.setAvatarUrl(dto.getAvatarUrl());
        }
        if(dto.getGender()!=null){
            member.setGender(dto.getGender());
        }
        member.setLastLoginTime(LocalDateTime.now());
        memberMapper.updateById(member);
    }

    private void checkStatus(Member member){
        if (MemberStatusEnum.FROZEN.getCode().equals(member.getStatus())) {
            throw new BusinessException("账号已被冻结，请联系前台");
        }
        if (MemberStatusEnum.CANCELLED.getCode().equals(member.getStatus())) {
            throw new BusinessException("账号已注销");
        }
    }

}
