package com.blog.gymserver.controller.user;

import com.blog.context.UserContext;
import com.blog.gymserver.service.AiChatService;
import com.blog.pojo.dto.AiChatDTO;
import com.blog.pojo.vo.AiChatVO;
import com.blog.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序 AI 助手对话
 */
@RestController
@RequiredArgsConstructor
@Slf4j
@Tag(name = "小程序AI助手", description = "小程序端与健身房智能助手对话")
@RequestMapping("/api/app/ai")
public class AiChatController {

    private final AiChatService aiChatService;

    @Operation(summary = "发送消息给 AI 助手")
    @PostMapping("/chat")
    public Result<AiChatVO> chat(@Valid @RequestBody AiChatDTO dto) {
        log.info("小程序AI对话：memberId={}, sessionId={}, message={}",
                UserContext.getMemberId(), dto.getSessionId(), dto.getMessage());
        return Result.success(aiChatService.chat(dto));
    }

    @Operation(summary = "清空当前会话记忆")
    @DeleteMapping("/memory")
    public Result<Void> clearMemory(@RequestParam String sessionId) {
        log.info("小程序清空AI对话记忆：memberId={}, sessionId={}", UserContext.getMemberId(), sessionId);
        aiChatService.clearMemory(sessionId);
        return Result.success();
    }
}
