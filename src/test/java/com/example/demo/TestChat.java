/*
 * @Author: CodeCaptain
 * @Date: 2026-11-10 14:54:59
 * @LastEditors: CodeCaptain
 * @LastEditTime: 2026-11-11 14:28:34
 * @Description:
 * @FilePath: \test001\demo\src\test\java\com\example\demo\TestChat.java
 */
package com.example.demo;

import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenEmbeddingModel;
import dev.langchain4j.community.model.dashscope.WanxImageModel;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.image.Image;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

/**
 * @File TestChat
 * @Package com.example.demo
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/11/10 14:54
 */
@SpringBootTest
public class TestChat {

    // 硅基流动配置：spring.ai.openai
    @Value("${spring.ai.openai.api-key}")
    private String openAiApiKey;

    @Value("${spring.ai.openai.base-url}")
    private String openAiBaseUrl;

    @Value("${spring.ai.openai.chat.options.model}")
    private String openAiModel;

    // 阿里百炼配置：spring.ai.dashscope
    @Value("${spring.ai.dashscope.api-key}")
    private String dashScopeApiKeyAliyunBailian;

    @Value("${spring.ai.dashscope.base-url:}")
    private String dashScopeBaseUrl;

    @Value("${spring.ai.dashscope.chat.options.model}")
    private String dashScopeModel;

    @Value("${spring.ai.dashscope.chat.options.model-wanx}")
    private String dashScopeWanxModel;

    @Value("${test.chat.prompt}")
    private String prompt;

    // Ollama 本地配置：spring.ai.ollama（yml 未配置时使用默认值）
    @Value("${spring.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    // 百度地图 AK（来自 .env 的 BAIDU_MAP_AK，经 application.yml 注入）
    @Value("${baidu.map.ak:}")
    private String baiduMapAk;

    @Value("${spring.ai.ollama.chat.options.model:qwen2.5}")
    private String ollamaModel;

    @Test
    void testOpenAi() {
        ChatModel model = OpenAiChatModel.builder()
                .apiKey(openAiApiKey)
                .baseUrl(openAiBaseUrl)
                .modelName(openAiModel)
                .build();

        String answer = model.chat(prompt);

        System.out.println(answer);
    }

    @Test
    void testQwen() {
        QwenChatModel.QwenChatModelBuilder builder = QwenChatModel.builder()
                .apiKey(dashScopeApiKeyAliyunBailian)
                .modelName(dashScopeModel);
        if (!dashScopeBaseUrl.isBlank()) {
            builder.baseUrl(dashScopeBaseUrl);
        }
        ChatModel model = builder.build();

        String answer = model.chat(prompt);

        System.out.println(answer);
    }

    @Test
    void testWanxImage() {
        WanxImageModel wanxImageModel = WanxImageModel.builder()
                .modelName(dashScopeWanxModel)
                .apiKey(dashScopeApiKeyAliyunBailian)
                .build();

        Response<Image> response = wanxImageModel.generate("长腿黑丝性感美女，长发，现代风格");

        System.out.println(response.content().url());
    }

    @Test
    void testWanxPoster() {
        WanxImageModel wanxImageModel = WanxImageModel.builder()
                .modelName(dashScopeWanxModel)
                .apiKey(dashScopeApiKeyAliyunBailian)
                .build();

        Response<Image> response = wanxImageModel.generate("生成mt-soft.com上海骞熙网络科技有限公司的宣传海报");

        System.out.println(response.content().url());
    }

    @Test
    void testOllama() {
        ChatModel model = OllamaChatModel.builder()
                .baseUrl(ollamaBaseUrl)
                .modelName(ollamaModel)
                .build();

        String answer = model.chat(prompt);

        System.out.println(answer);
    }

    /**
     * 测试嵌入检索
     */
    @Test
    public void testEmbedding() {
        // -------------------------------Embedding阶段--------------------------------
        InMemoryEmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();

        QwenEmbeddingModel embeddingModel = QwenEmbeddingModel.builder()
                .apiKey(dashScopeApiKeyAliyunBailian)
                .build();

        // 利用向量模型进行向量化，然后存储向量到向量数据库
        TextSegment segment1 = TextSegment.from("""
                预定航班：
                - 通过我们的网站或移动应用程序预定。
                - 预定时需要全额付款。
                - 确保个人信息（姓名、ID等）的准确性，因为更正可能会产生25美元的费用。
                """);

        Embedding embedding1 = embeddingModel.embed(segment1).content();
        // 存入向量数据库
        embeddingStore.add(embedding1, segment1);

        // 利用向量模型进行向量化，然后存储向量到向量数据库
        TextSegment segment2 = TextSegment.from("""
                取消预定：
                - 最晚在航班起飞前48小时取消。
                - 取消费用：经济舱75美元，豪华经济舱50美元，商务舱25美元。
                - 退款将在7个工作日内处理。
                """);

        Embedding embedding2 = embeddingModel.embed(segment2).content();
        embeddingStore.add(embedding2, segment2);

        // -------------------------------数据检索阶段--------------------------------

        // 需要查询的内容向量化
        Embedding queryEmbedding = embeddingModel.embed("退票要多少钱？").content();

        // 去向量数据库查询
        // 构建查询条件
        EmbeddingSearchRequest embeddingSearchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
//                .maxResults(1)
                .build();

        // 查询
        EmbeddingSearchResult<TextSegment> segmentEmbeddingSearchResult = embeddingStore.search(embeddingSearchRequest);

        segmentEmbeddingSearchResult.matches().forEach(textSegmentEmbeddingMatch -> {
            System.out.println(textSegmentEmbeddingMatch.score());
            System.out.println(textSegmentEmbeddingMatch.embedded().text());
        });
    }

    /**
     * 通过MCP Server使用百度地图规划路线
     * @throws Exception
     */
    @Test
    public void testMCPClient() throws Exception {
        // .env 只进 Spring 配置，不会自动变成 System.getenv；这里必须显式传给 MCP 子进程
        if (baiduMapAk == null || baiduMapAk.isBlank() || baiduMapAk.contains("你的")) {
            throw new IllegalStateException("baidu.map.ak 为空，请在 demo/.env 配置 BAIDU_MAP_AK");
        }

        // 1.构建模型
        ChatModel chatModel = QwenChatModel
                .builder()
                .apiKey(dashScopeApiKeyAliyunBailian)
                .modelName("qwen-max")
                .build();

        // 2.构建 MCP 传输（Windows 下用 npx.cmd，避免 cmd /c 包装导致 stdio 异常退出）
        McpTransport transport = StdioMcpTransport.builder()
                .command(List.of(
                        "npx.cmd", "-y", "@baidumap/mcp-server-baidu-map"
                ))
                .environment(Map.of(
                        "BAIDU_MAP_API_KEY", baiduMapAk
                ))
                .logEvents(true)
                .build();

        // 3.构建 MCP 客户端：百度 MCP 多为 2025-11-25，显式指定可跳过 2026-07-28 协议探测
        McpClient mcpClient = DefaultMcpClient.builder()
                .key("baidu-map")
                .transport(transport)
                .protocolVersion("2025-11-25")
                .build();

        // 4.把 MCP 工具挂到 AiServices
        McpToolProvider toolProvider = McpToolProvider.builder()
                .mcpClients(mcpClient)
                .build();

        interface MapAssistant {
            String chat(String userMessage);
        }

        MapAssistant assistant = AiServices.builder(MapAssistant.class)
                .chatModel(chatModel)
                .toolProvider(toolProvider)
                .build();

        String answer = assistant.chat("天安门附近有什么知名景点？");
        System.out.println(answer);

        mcpClient.close();
    }
}
