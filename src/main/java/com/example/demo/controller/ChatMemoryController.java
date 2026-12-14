package com.example.demo.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 多轮对话记忆：同一个 conversationId 下自动携带历史消息。
 */
@RestController
@RequestMapping("/memory")
public class ChatMemoryController {

    /** 每个会话最多保留的消息条数（用户与助手消息合计） */
    private static final int MAX_MESSAGES = 20;

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public ChatMemoryController(ChatClient.Builder builder) {
        this.chatMemory = MessageWindowChatMemory.builder()
                .maxMessages(MAX_MESSAGES)
                .build();
        this.chatClient = builder
                .defaultSystem("你是一个聊天助手，请结合上下文回答用户问题")
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /**
     * 多轮对话
     * localhost:8081/memory/chat?conversationId=user-1&message=我叫小明
     * localhost:8081/memory/chat?conversationId=user-1&message=我叫什么名字
     */
    @GetMapping("/chat")
    public String chat(@RequestParam(defaultValue = "default") String conversationId,
                       @RequestParam String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    /**
     * 查看会话历史
     * localhost:8081/memory/history?conversationId=user-1
     */
    @GetMapping("/history")
    public List<String> history(@RequestParam(defaultValue = "default") String conversationId) {
        return chatMemory.get(conversationId).stream()
                .map(message -> message.getMessageType() + ": " + message.getText())
                .toList();
    }

    /**
     * 清空会话记忆
     * DELETE localhost:8081/memory/history?conversationId=user-1
     */
    @DeleteMapping("/history")
    public String clear(@RequestParam(defaultValue = "default") String conversationId) {
        chatMemory.clear(conversationId);
        return "已清空会话记忆: " + conversationId;
    }
}
