package com.blog.gymserver.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

//生成和解析JWT
public class JwtUtil {
    //payload里面的memberid的键名
    public static final String CLAIM_MEMBER_ID = "memberId";

    private JwtUtil() {}

    public static String createJWT(String secret,long ttlMillis,Long memberId) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .claim(CLAIM_MEMBER_ID,memberId)
                .signWith(key)
                .expiration(new Date(System.currentTimeMillis()+ttlMillis))
                .compact();
    }
    public static Claims parseJWT(String secret,String token) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
