package com.blog.gymserver.utils;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

//code2session返回的结果

@Data
public class WxSession {

    //用户唯一标识
    private String openid;

    //会话密钥
    @JsonProperty("session_key")
    private String session_key;

    //开放平台唯一标识,快捷登录,不用重新注册
    private String unionid;

    /** 错误码，0 或不存在表示成功 */
    private Integer errcode;

    /** 错误描述 */
    private String errmsg;

}
