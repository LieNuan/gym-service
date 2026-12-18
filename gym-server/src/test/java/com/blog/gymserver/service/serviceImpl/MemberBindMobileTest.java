package com.blog.gymserver.service.serviceImpl;

import com.blog.constant.RedisKeyConstant;
import com.blog.context.UserContext;
import com.blog.exception.BusinessException;
import com.blog.gymserver.mapper.MemberMapper;
import com.blog.gymserver.service.MemberService;
import com.blog.gymserver.utils.MemberGuard;
import com.blog.gymserver.utils.WxApiClient;
import com.blog.gymserver.utils.WxSession;
import com.blog.pojo.dto.MemberBindMobileDTO;
import com.blog.pojo.dto.MemberCreateDTO;
import com.blog.pojo.dto.MemberLoginDTO;
import com.blog.pojo.dto.MemberOpenCardDTO;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberLoginVO;
import com.blog.pojo.vo.MemberVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 绑定手机号认领后台档案的链路测试：微信和后台开卡都用真实业务的入口，只把微信接口换成假实现
 */
@SpringBootTest
class MemberBindMobileTest {

    @Autowired
    private AuthServiceImpl authService;

    @Autowired
    private MemberService memberService;

    @Autowired
    private MemberMapper memberMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private MemberGuard memberGuard;

    @MockitoBean
    private WxApiClient wxApiClient;

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    /** 先绑手机号但没开卡：仍然是非会员，操作被拦；前台开卡直接落在这条记录上 */
    @Test
    void bindMobile_withoutCard_shouldStayNoneAndRejectOperate() {
        String openid = "test_nocard_openid_" + System.currentTimeMillis();
        Long memberId = loginAsNewMember(openid);

        String mobile = "137" + String.valueOf(System.currentTimeMillis()).substring(3);
        UserContext.setMemberId(memberId);
        MemberBindMobileDTO bindDTO = new MemberBindMobileDTO();
        bindDTO.setMobile(mobile);
        MemberLoginVO bindVO = memberService.bindMobile(bindDTO);

        // 没开卡的手机号只登记，会员类型还是非会员
        assertEquals(memberId, bindVO.getMemberId());
        Member bound = memberMapper.selectById(memberId);
        assertEquals(mobile, bound.getMobile());
        assertEquals(0, bound.getMemberType());

        // 非会员只能看，选教练/预约这类操作被拦
        BusinessException ex = assertThrows(BusinessException.class, () -> memberGuard.requireActiveMember());
        assertEquals("请先到前台开通会员后再操作", ex.getMessage());

        // 前台按同一手机号开卡：落在原记录上，不新建也不报重复
        MemberCreateDTO createDTO = new MemberCreateDTO();
        createDTO.setMobile(mobile);
        createDTO.setMemberType(2);
        Long createdId = memberService.createMember(createDTO);
        assertEquals(memberId, createdId);
        assertEquals(2, memberMapper.selectById(createdId).getMemberType());

        // 开卡后同一个会员可以正常操作
        UserContext.setMemberId(createdId);
        assertEquals(createdId, memberGuard.requireActiveMember().getId());

        // 清理：逻辑删除这条测试记录
        memberMapper.deleteById(createdId);
        redisTemplate.delete(RedisKeyConstant.loginTokenKey(memberId));
    }

    /** 非会员在线开卡：开卡后立刻变成有效会员，操作校验放行 */
    @Test
    void openCard_shouldUpgradeNoneMemberAndPassGuard() {
        String openid = "test_opencard_openid_" + System.currentTimeMillis();
        Long memberId = loginAsNewMember(openid);
        UserContext.setMemberId(memberId);

        // 开卡前是非会员，操作被拦
        assertThrows(BusinessException.class, () -> memberGuard.requireActiveMember());

        // 在线开年卡（模拟支付）
        MemberOpenCardDTO dto = new MemberOpenCardDTO();
        dto.setMemberType(3);
        MemberVO vo = memberService.openCard(dto);
        assertEquals(3, vo.getMemberType());
        assertEquals("年卡", vo.getMemberTypeName());
        assertEquals(0, vo.getStatus());
        assertNotNull(vo.getCardExpireDate());
        assertTrue(vo.getRemainDays() > 0);

        // 开卡后同一个会员可以正常操作
        assertEquals(memberId, memberGuard.requireActiveMember().getId());

        // 清理：逻辑删除这条测试记录
        memberMapper.deleteById(memberId);
        redisTemplate.delete(RedisKeyConstant.loginTokenKey(memberId));
    }

    private Long loginAsNewMember(String openid) {
        WxSession session = new WxSession();
        session.setOpenid(openid);
        when(wxApiClient.code2Session(anyString())).thenReturn(session);

        MemberLoginDTO loginDTO = new MemberLoginDTO();
        loginDTO.setCode("fake_code");
        loginDTO.setNickname("小程序用户");
        return authService.login(loginDTO).getMemberId();
    }

    @Test
    void bindMobile_shouldClaimAdminMemberAndRenewToken() {
        //1.小程序首次登录，生成非会员空壳记录
        String openid = "test_bind_openid_" + System.currentTimeMillis();
        WxSession session = new WxSession();
        session.setOpenid(openid);
        when(wxApiClient.code2Session(anyString())).thenReturn(session);

        MemberLoginDTO loginDTO = new MemberLoginDTO();
        loginDTO.setCode("fake_code");
        loginDTO.setNickname("小程序用户");
        MemberLoginVO loginVO = authService.login(loginDTO);
        Long shellId = loginVO.getMemberId();
        assertEquals(0, memberMapper.selectById(shellId).getMemberType());

        //2.后台按手机号开月卡
        String mobile = "139" + String.valueOf(System.currentTimeMillis()).substring(3);
        MemberCreateDTO createDTO = new MemberCreateDTO();
        createDTO.setMobile(mobile);
        createDTO.setMemberType(1);
        Long targetId = memberService.createMember(createDTO);
        assertNotNull(memberMapper.selectById(targetId).getOpenid().startsWith("ADMIN_"));

        //3.小程序端带token绑定手机号
        UserContext.setMemberId(shellId);
        MemberBindMobileDTO bindDTO = new MemberBindMobileDTO();
        bindDTO.setMobile(mobile);
        MemberLoginVO bindVO = memberService.bindMobile(bindDTO);

        //认领到后台档案：memberId 换成档案 id，token 重新签发
        assertEquals(targetId, bindVO.getMemberId());
        assertNotNull(bindVO.getToken());
        assertEquals(bindVO.getToken(),
                redisTemplate.opsForValue().get(RedisKeyConstant.loginTokenKey(targetId)));
        //空壳记录删除、旧登录态作废
        assertNull(memberMapper.selectById(shellId));
        assertNull(redisTemplate.opsForValue().get(RedisKeyConstant.loginTokenKey(shellId)));

        //档案接管 openid 并保留开卡信息
        Member merged = memberMapper.selectById(targetId);
        assertEquals(openid, merged.getOpenid());
        assertEquals(1, merged.getMemberType());
        assertNotNull(merged.getCardExpireDate());

        //4.清理测试数据
        memberMapper.deleteById(targetId);
        redisTemplate.delete(RedisKeyConstant.loginTokenKey(targetId));
    }
}
