package com.example.demo.controller;

import com.congge.tool.DateTimeTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * @File DeepSeekChatController
 * @Package com.example.demo
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/9/16 14:52
 */
@RestController
@RequestMapping("/deepseek")
public class DeepSeekChatController {
    private final ChatClient chatClient;

    public DeepSeekChatController(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultSystem("你是一个聊天助手，请根据用户提问回答")
                .defaultTools(new DateTimeTools())
                .build();
    }

    /**
     * localhost:8081/deepseek/tool?prompt=今天是几号
     * @param prompt
     * @return
     */
    @GetMapping("/tool")
    public String get(@RequestParam(value = "prompt", required = false) String prompt) {
        // DateTimeTools 已在 ChatClient 构造时通过 defaultTools 注册，此处不要再 .tools()，否则会报同名工具重复
        return chatClient
                .prompt(prompt)
                .call()
                .content();
    }

    //localhost:8081/deepseek/ai/chat?message=你是如何看待拜登这个人的
    @GetMapping(value = "/ai/chat")
    public String chatApi(@RequestParam("message") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    /**
     * ChatClient 流式调用（SSE，Postman 可逐段看到输出）
     * localhost:8081/deepseek/stream/chat?message=生成一首歌咏春天的现代诗
     */
    @GetMapping(value = "/stream/chat", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter streamChat(@RequestParam String message) {
        return streamAsSse(message);
    }

    /**
     * ChatClient 流式响应
     */
    @GetMapping(value = "/stream/response", produces = "text/event-stream;charset=UTF-8")
    public SseEmitter streamResponse(@RequestParam String message) {
        return streamAsSse(message);
    }

    private SseEmitter streamAsSse(String message) {
        SseEmitter emitter = new SseEmitter(300_000L);
        Disposable subscription = chatClient.prompt()
                .user(message)
                .stream()
                .content()
                .subscribe(
                        token -> sendSseData(emitter, token),
                        emitter::completeWithError,
                        emitter::complete
                );
        emitter.onCompletion(subscription::dispose);
        emitter.onTimeout(subscription::dispose);
        emitter.onError(e -> subscription.dispose());
        return emitter;
    }

    private void sendSseData(SseEmitter emitter, String token) {
        try {
            emitter.send(SseEmitter.event()
                    .data(token, MediaType.parseMediaType("text/plain;charset=" + StandardCharsets.UTF_8)));
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }
}
