package com.blog.gymserver.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI 配置：创建带默认人设的 ChatClient
 */
@Configuration
public class AiConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("你是 24hFitness 健身房小程序的智能助手，回答要简洁、友好。"
                        + "不要编造课程、教练、预约等业务信息，涉及个人数据时提示用户在小程序对应页面查看。")
                .build();
    }
}
