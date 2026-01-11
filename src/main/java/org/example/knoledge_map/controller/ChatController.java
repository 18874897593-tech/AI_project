package org.example.knoledge_map.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name="智能问答", description="基于向量库检索的AI助手")
@RestController
public class ChatController {
    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    // 只有一个构造函数，Spring 就不再纠结了
    public ChatController(OpenAiChatModel chatModel, VectorStore vectorStore) {
        // .defaultAdvisors 可以帮你自动处理聊天历史（可选）
        this.chatClient=ChatClient.builder(chatModel).build();
        this.vectorStore=vectorStore;
    }

    @Operation(summary="检索省考知识库并回答")
    @GetMapping("/ai/chat")
    public String chat(@RequestParam String message) {
        // 1. 检索
        List<Document> similarDocuments = vectorStore.similaritySearch(
                SearchRequest.query(message).withTopK(3)
        );

        String context = similarDocuments.stream()
                .map(Document::getContent)
                .collect(Collectors.joining("\n"));

        // 2. 构造 Prompt
        String prompt = """
                你是一个专业的省考助教。请根据以下提供的参考资料来回答用户的问题。
                
                参考资料：
                %s
                
                用户问题：
                %s
                """.formatted(context, message);
        // 3. 调用 (这里会触发 404 如果配置没改对)
        return chatClient.prompt()
                .user(prompt)
                .call()
                .content();
    }
}