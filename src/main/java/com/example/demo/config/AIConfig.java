package com.example.demo.config;

import com.example.demo.service.ToolsService;
import dev.langchain4j.community.model.dashscope.QwenEmbeddingModel;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentByLineSplitter;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.*;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.print.attribute.URISyntax;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;

/**
 * @File AIConfig
 * @Package com.example.demo.config
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/11/18 11:34
 */
@Configuration
public class AIConfig {
    public interface Assistant {
        String chat(String message);

        // 流式响应
        TokenStream stream(String message);

        @SystemMessage("""
                您是“Tuling”航空公司的客户聊天支持代理。请以友好、乐于助人且愉快的方式来回复。
                您正在通过在线聊天系统与客户互动。\s
                在提供有关预订或取消预订的信息之前，您必须始终从用户处获取以下信息：预订号、客户姓名。
                请讲中文。
                今天的日期是 {{current_date}}.
                """)
        TokenStream stream(@UserMessage String message,
                           // 动态参数设定
                           @V("current_date") String currentDate);
    }

    public interface AssistantUnique {
        String chat(@MemoryId int memoryId, @UserMessage String userMessage);

        // 流式响应
        TokenStream stream(@MemoryId int memoryId, @UserMessage String userMessage);
    }

//    @Bean
//    public Assistant assistant(ChatModel qwenChatModel,
//                               StreamingChatModel qwenStreamingChatModel) {
//        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(10);
//
//        Assistant assistant = AiServices
//                .builder(Assistant.class)
//                .chatModel(qwenChatModel)
//                .streamingChatModel(qwenStreamingChatModel)
//                .chatMemory(chatMemory)
//                .build();
//
//        return assistant;
//    }

    /**
     * 读取文本，存入向量库
     * @param qwenEmbeddingModel
     * @param embeddingStore
     * @return
     * @throws URISyntaxException
     */
    @Bean
    CommandLineRunner ingestTermOfServiceToVectorStore(QwenEmbeddingModel qwenEmbeddingModel,
                                                       EmbeddingStore embeddingStore) throws URISyntaxException {
        return args -> {
            // 1.读取
            Document document = ClassPathDocumentLoader.loadDocument("rag/terms-of-service.txt", new TextDocumentParser());

            // 2.切分
            DocumentByLineSplitter documentByLineSplitter = new DocumentByLineSplitter(50, 10);
            List<TextSegment> segmentList = documentByLineSplitter.split(document);

            // 3.向量化
            List<Embedding> embeddingList = qwenEmbeddingModel.embedAll(segmentList).content();

            // 4.写入注入的EmbeddingStore（无需再new）
            embeddingStore.addAll(embeddingList, segmentList);

            System.out.println("已入库： segments 数量：" + segmentList.size());
        };
    }

    @Bean
    public EmbeddingStore embeddingStore() {
        return new InMemoryEmbeddingStore();
    }

    @Bean
    public Assistant assistant(ChatModel qwenChatModel,
                               StreamingChatModel qwenStreamingChatModel,
                               ToolsService toolsService,
                               EmbeddingStore embeddingStore) {
        ChatMemory chatMemory = MessageWindowChatMemory.withMaxMessages(10);

        Assistant assistant = AiServices
                .builder(Assistant.class)
                .chatModel(qwenChatModel)
                .streamingChatModel(qwenStreamingChatModel)
                .tools(toolsService)
                .chatMemory(chatMemory)
                .build();

        return assistant;
    }

    @Bean
    public AssistantUnique assistantUnique(ChatModel qwenChatModel,
                                           StreamingChatModel qwenStreamingChatModel) {
        PersistentChatMemoryStore store = new PersistentChatMemoryStore();

        ChatMemoryProvider chatMemoryProvider = memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(10)
                .chatMemoryStore(store)
                .build();

        AssistantUnique assistantUnique = AiServices
                .builder(AssistantUnique.class)
                .chatModel(qwenChatModel)
                .streamingChatModel(qwenStreamingChatModel)
                .chatMemoryProvider(memoryId ->
                        MessageWindowChatMemory
                                .builder()
                                .maxMessages(10)
                                .id(memoryId).build())
                .build();

        return assistantUnique;
    }
}
