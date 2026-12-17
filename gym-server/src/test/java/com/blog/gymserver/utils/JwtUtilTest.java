package com.blog.gymserver.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "test-only-jwt-secret-for-unit-tests";

    @Test
    void createAndParse_shouldReturnMemberId() {
        String token = JwtUtil.createJWT(SECRET, 60_000L, 1001L);
        Claims claims = JwtUtil.parseJWT(SECRET, token);
        assertEquals(1001L, ((Number) claims.get(JwtUtil.CLAIM_MEMBER_ID)).longValue());
    }

    @Test
    void parse_withWrongSecret_shouldThrow() {
        String token = JwtUtil.createJWT(SECRET, 60_000L, 1001L);
        assertThrows(JwtException.class,
                () -> JwtUtil.parseJWT("another-secret-another-secret-another-secret", token));
    }
}
