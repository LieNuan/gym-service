package com.blog.gymserver.utils;

import com.blog.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class WxApiClientTest {

    @Autowired
    private WxApiClient wxApiClient;

    @Test
    void code2Session_withFakeCode_shouldThrowBusinessException() {
        assertThrows(BusinessException.class, () -> wxApiClient.code2Session("fake_code_for_test"));
    }
}
