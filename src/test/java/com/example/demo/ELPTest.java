package com.example.demo;

import dev.langchain4j.community.model.dashscope.QwenEmbeddingModel;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.loader.FileSystemDocumentLoader;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentByLineSplitter;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * @File ELPTest
 * @Package com.example.demo
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/11/30 11:06
 */
@SpringBootTest
public class ELPTest {
    // 阿里百炼配置：spring.ai.dashscope
    @Value("${spring.ai.dashscope.api-key}")
    private String dashScopeApiKeyAliyunBailian;

    @Test
    public void test01() {
        Document document = ClassPathDocumentLoader.loadDocument("rag/terms-of-service.txt", new TextDocumentParser());

        System.out.println(document.text());
    }

    @Test
    public void test03() throws URISyntaxException {
        // 读取
        URL resource = ELPTest.class.getClassLoader().getResource("rag/terms-of-service.txt");
        assert resource != null;
        Path documentPath = Paths.get(resource.toURI());

        DocumentParser documentParser = new TextDocumentParser();
        Document document = FileSystemDocumentLoader.loadDocument(documentPath, documentParser);

        DocumentByLineSplitter documentByLineSplitter = new DocumentByLineSplitter(50, 10);

        List<TextSegment> textSegmentList = documentByLineSplitter.split(document);
        QwenEmbeddingModel embeddingModel = QwenEmbeddingModel.builder()
                .apiKey(dashScopeApiKeyAliyunBailian)
                .build();

        // 向量化
        List<Embedding> embeddingList = embeddingModel.embedAll(textSegmentList).content();

        // 存入
        InMemoryEmbeddingStore<TextSegment> inMemoryEmbeddingStore = new InMemoryEmbeddingStore<>();
        inMemoryEmbeddingStore.addAll(embeddingList, textSegmentList);

        // 生成向量
        Response<Embedding> embeddingResponse = embeddingModel.embed("退费费用");
        EmbeddingSearchRequest embeddingSearchResult = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingResponse.content())
                .build();

        // 查询
        EmbeddingSearchResult<TextSegment> results = inMemoryEmbeddingStore.search(embeddingSearchResult);

        for (EmbeddingMatch<TextSegment> textSegmentEmbeddingMatch : results.matches()) {
            System.out.println(textSegmentEmbeddingMatch.embedded().text() + ",分数为：" + textSegmentEmbeddingMatch.score());
        }
    }
}
