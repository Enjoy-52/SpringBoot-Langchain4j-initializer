package com.example.demo.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @File ChatV1Controller
 * @Package com.example.demo
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/9/18 10:54
 */
@RestController
public class ChatV1Controller {
    private final ChatClient chatClient;

    public ChatV1Controller(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    //localhost:8081/chat?input=你是谁
    @GetMapping("/chat")
    public String chat(String input) {
        return this.chatClient
                .prompt()
                .user(input)
                .call()
                .content();
    }

    //localhost:8081/chat/v2?input=AI时代程序员该如何提升自己
    @GetMapping("/chat/v2")
    public String chatV2(String input) {
        Prompt prompt = new Prompt(new UserMessage(input));
        return chatClient.prompt(prompt).call().content();
    }
}
