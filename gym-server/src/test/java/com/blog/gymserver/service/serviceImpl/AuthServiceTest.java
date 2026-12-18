package com.blog.gymserver.service.serviceImpl;

import com.blog.constant.RedisKeyConstant;
import com.blog.gymserver.utils.WxApiClient;
import com.blog.gymserver.utils.WxSession;
import com.blog.pojo.dto.MemberLoginDTO;
import com.blog.pojo.vo.MemberLoginVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 登录链路测试：把微信那一层替换成假实现，只验证我们自己的业务
 */
@SpringBootTest
class AuthServiceTest {

    @Autowired
    private AuthServiceImpl authService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    /** 用假的微信客户端替换真实实现，避免真的去调微信 */
    @MockitoBean
    private WxApiClient wxApiClient;

    @Test
    void login_shouldReturnTokenAndWriteRedis() {
        // 每次跑用不同的 openid，保证走的是"首次登录即注册"分支
        WxSession session = new WxSession();
        session.setOpenid("test_openid_" + System.currentTimeMillis());
        when(wxApiClient.code2Session(anyString())).thenReturn(session);

        MemberLoginDTO dto = new MemberLoginDTO();
        dto.setCode("fake_code");
        dto.setNickname("测试会员");

        MemberLoginVO vo = authService.login(dto);

        assertNotNull(vo.getToken());
        assertNotNull(vo.getMemberId());
        // Redis 里必须能查到同一个 token
        assertEquals(vo.getToken(),
                redisTemplate.opsForValue().get(RedisKeyConstant.loginTokenKey(vo.getMemberId())));
    }
}
