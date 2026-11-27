package cn.edu.nwpu.homesphere.lab06.rag;

import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.Citation;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.KnowledgeRequest;
import cn.edu.nwpu.homesphere.lab06.api.dto.ApiDtos.KnowledgeResponse;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class KnowledgeService {
    private static final String[] KNOWLEDGE_FILES = {
            "air-conditioner", "lighting", "smart-lock", "bathroom-scale", "device-status", "automation-scenes"
    };
    private static final Pattern TITLE_PATTERN = Pattern.compile("^#\\s+(.*)$", Pattern.MULTILINE);

    private final ApplicationContext applicationContext;
    private final ChatClient.Builder chatClientBuilder;
    private final VectorStore vectorStore;
    private boolean imported = false;

    public KnowledgeService(ApplicationContext applicationContext,
                            ChatClient.Builder chatClientBuilder,
                            VectorStore vectorStore) {
        this.applicationContext = applicationContext;
        this.chatClientBuilder = chatClientBuilder;
        this.vectorStore = vectorStore;
    }

    public KnowledgeResponse ask(KnowledgeRequest request) {
        String question = request == null ? null : request.question();
        if (question == null || question.isBlank()) {
            return new KnowledgeResponse("", "问题不能为空。", true, List.of());
        }
        ensureImported();
        List<Document> hits = vectorStore.similaritySearch(
                SearchRequest.builder().query(question).topK(3).build());
        if (hits == null || hits.isEmpty()) {
            return new KnowledgeResponse(question,
                    "课程知识库中没有找到足够依据来回答这个问题。", true, List.of());
        }

        LinkedHashMap<String, Citation> seen = new LinkedHashMap<>();
        StringBuilder context = new StringBuilder();
        for (Document doc : hits) {
            Map<String, Object> meta = doc.getMetadata();
            String sourceId = String.valueOf(meta.getOrDefault("sourceId", "unknown"));
            String title = String.valueOf(meta.getOrDefault("title", sourceId));
            String section = String.valueOf(meta.getOrDefault("section", ""));
            seen.putIfAbsent(sourceId, new Citation(sourceId, title, section));
            context.append("【").append(title).append(" / ").append(section).append("】\n")
                    .append(doc.getText()).append("\n\n");
        }
        List<Citation> citations = new ArrayList<>(seen.values());

        String answer;
        try {
            answer = chatClientBuilder.build().prompt()
                    .system("你是智能家居课程知识库助手，只能依据给定资料回答；资料不足时明确说明无法回答，不要编造来源。")
                    .user("问题：" + question + "\n\n参考资料：\n" + context)
                    .call().content();
        } catch (Exception e) {
            answer = "模型服务暂时不可用，以下为检索到的资料摘要：\n" + summarize(context.toString());
        }
        return new KnowledgeResponse(question, answer, false, citations);
    }

    private synchronized void ensureImported() {
        if (imported) {
            return;
        }
        List<Document> documents = new ArrayList<>();
        for (String sourceId : KNOWLEDGE_FILES) {
            documents.addAll(readDocument(sourceId));
        }
        vectorStore.add(documents);
        imported = true;
    }

    private List<Document> readDocument(String sourceId) {
        List<Document> documents = new ArrayList<>();
        ClassPathResource resource = new ClassPathResource("rag/knowledge/" + sourceId + ".md");
        if (!resource.exists()) {
            return documents;
        }
        String content = readAll(resource);
        String title = sourceId;
        Matcher matcher = TITLE_PATTERN.matcher(content);
        if (matcher.find()) {
            title = matcher.group(1).trim();
        }
        String[] sections = content.split("(?m)^##\\s+");
        for (String part : sections) {
            if (part.isBlank()) {
                continue;
            }
            int newline = part.indexOf('\n');
            if (newline < 0) {
                continue;
            }
            String section = part.substring(0, newline).trim();
            String body = part.substring(newline + 1).trim();
            if (body.isBlank()) {
                continue;
            }
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("sourceId", sourceId);
            metadata.put("title", title);
            metadata.put("section", section);
            documents.add(new Document(section + "\n" + body, metadata));
        }
        return documents;
    }

    private String readAll(ClassPathResource resource) {
        StringBuilder builder = new StringBuilder();
        try (InputStream stream = resource.getInputStream();
             InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            char[] buffer = new char[1024];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, read);
            }
        } catch (Exception e) {
            throw new IllegalStateException("读取知识文档失败：" + resource.getPath(), e);
        }
        return builder.toString();
    }

    private String summarize(String text) {
        String flat = text.replaceAll("\\s+", " ");
        return flat.length() <= 120 ? flat : flat.substring(0, 120) + "…";
    }
}
