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
    //payload里面的adminid的键名，与会员端区分开，两套token互不通用
    public static final String CLAIM_ADMIN_ID = "adminId";

    private JwtUtil() {}

    public static String createJWT(String secret,long ttlMillis,Long memberId) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .claim(CLAIM_MEMBER_ID,memberId)
                .signWith(key)
                .expiration(new Date(System.currentTimeMillis()+ttlMillis))
                .compact();
    }

    //管理端token：claim键用adminId，配合独立密钥，就算密钥泄露也不会和小程序端身份互认
    public static String createAdminJWT(String secret,long ttlMillis,Long adminId) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .claim(CLAIM_ADMIN_ID,adminId)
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
