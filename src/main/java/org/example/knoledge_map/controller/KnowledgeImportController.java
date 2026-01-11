package org.example.knoledge_map.controller;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/ai")
public class KnowledgeImportController {

    private final VectorStore vectorStore;

    // 构造注入向量库
    public KnowledgeImportController(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostMapping(value="/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String importPdf(@RequestParam("file") MultipartFile file) {
        try {
            // 1. 获取上传文件的资源对象
            Resource pdfResource = file.getResource();

            // 2. 初始化 Tika 阅读器：负责从二进制流中提取文字
            TikaDocumentReader reader = new TikaDocumentReader(pdfResource);

            // 3. 读取内容：将 PDF 转为一组 Document 对象（通常一页或整个文件为一个 Document）
            List<Document> documents = reader.get();

            // 4. 文本切分：PDF 文字太长，必须切成小块才能做 RAG
            // default size 800 tokens, keep some overlap for context
            TokenTextSplitter splitter = new TokenTextSplitter();
            List<Document> splitDocuments = splitter.apply(documents);

            // 5. 存储到向量库：这里会自动调用你的 Ollama bge-m3 模型生成向量
            vectorStore.accept(splitDocuments);

            return "导入成功！文件名：" + file.getOriginalFilename() + "，切块数量：" + splitDocuments.size();

        } catch (Exception e) {
            e.printStackTrace();
            return "导入失败：" + e.getMessage();
        }
    }
}