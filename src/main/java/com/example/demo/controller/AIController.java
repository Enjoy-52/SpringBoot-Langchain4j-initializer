/*
 * @Author: CodeCaptain
 * @Date: 2026-11-11 15:16:19
 * @LastEditors: CodeCaptain
 * @LastEditTime: 2026-11-13 21:30:36
 * @Description: 
 * @FilePath: \test001\demo\src\main\java\com\example\demo\AiController.java
 */
package com.example.demo.controller;

import com.example.demo.config.AIConfig;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.service.TokenStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * @File AiController
 * @Package com.example.demo
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/11/11 15:16
 */
@RestController
@RequestMapping("/ai_other")
public class AIController {
    @Autowired
    StreamingChatModel qwenStreamingChatModel;

    @Autowired
    AIConfig.Assistant assistant;

    @Autowired
    AIConfig.AssistantUnique assistantUnique;

    @RequestMapping(value = "/stream_chat", produces = "text/plain;charset=UTF-8")
    public StreamingResponseBody test(@RequestParam(defaultValue = "你是谁") String message) {
        return outputStream -> {
            CountDownLatch latch = new CountDownLatch(1);

            qwenStreamingChatModel.chat(message, new StreamingChatResponseHandler() {
                @Override
                public void onPartialResponse(String partialResponse) {
                    writeToken(outputStream, partialResponse);  // 逐次写出部分响应
                }

                @Override
                public void onCompleteResponse(ChatResponse completeResponse) {
                    latch.countDown();
                }

                @Override
                public void onError(Throwable error) {
                    latch.countDown();
                }
            });

            awaitCompletion(latch);
        };
    }

    @RequestMapping("/assistant")
    public String memoryChat(@RequestParam(defaultValue = "我叫刘晔瑛") String message) {
        return assistant.chat(message);
    }

    @RequestMapping(value = "/memoryId_chat")
    public String memoryChat(@RequestParam(defaultValue="我是谁") String message, Integer userId) {
        return assistantUnique.chat(userId,message);
    }

    @RequestMapping(value = "/memory_stream_chat", produces = "text/plain;charset=UTF-8")
    public StreamingResponseBody memoryStreamChat(@RequestParam(defaultValue = "我是谁？") String message) {
        return outputStream -> {
            CountDownLatch latch = new CountDownLatch(1);
            TokenStream stream = assistant.stream(message, LocalDate.now().toString());

            stream.onPartialResponse(token -> writeToken(outputStream, token))
                    .onCompleteResponse(c -> latch.countDown())
                    .onError(e -> latch.countDown())
                    .start();

            awaitCompletion(latch);
        };
    }

    private void writeToken(OutputStream outputStream, String token) {
        try {
            outputStream.write(token.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
        } catch (IOException e) {
            // 客户端已断开，忽略
        }
    }

    private void awaitCompletion(CountDownLatch latch) {
        try {
            latch.await(300, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
