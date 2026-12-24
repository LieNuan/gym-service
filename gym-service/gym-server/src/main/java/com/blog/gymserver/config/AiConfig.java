package com.blog.gymserver.config;

import com.blog.gymserver.tool.CourseTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring AI 配置：创建带默认人设的 ChatClient
 */
@Configuration
public class AiConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, CourseTool courseTool) {
        return builder
                .defaultSystem("你是 24hFitness 健身房小程序的智能助手，回答要简洁、友好。"
                        + "涉及课程、教练、排期等公开信息时，必须先调用提供的工具查询真实数据再回答，不要凭空编造。"
                        + "涉及个人数据（如我的预约、会员卡）时提示用户在小程序对应页面查看。")
                // 把工具类注册进 ChatClient，模型才会在需要时调用里面带 @Tool 注解的方法查库
                // 注意：这里必须传入 Spring 管理的 Bean（通过方法参数注入），不能 new CourseTool()，否则里面的 Mapper 为 null
                .defaultTools(courseTool)
                .build();
    }
}
