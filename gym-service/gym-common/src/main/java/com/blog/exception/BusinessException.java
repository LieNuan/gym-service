package com.blog.exception;

/**
 * 业务异常：可预期的错误，例如会员不存在、余额不足
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
