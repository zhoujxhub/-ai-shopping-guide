package com.example.shopping.service;

import com.example.shopping.entity.Product;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LLM 生成结构化推荐卡片（封面 + 参数对比 + 推荐理由）
 */
@Service
public class CardService {

    private static final Logger log = LoggerFactory.getLogger(CardService.class);

    @Value("${deepseek.api-key:}")
    private String apiKey;

    @Value("${deepseek.api-url:https://api.deepseek.com/v1/chat/completions}")
    private String apiUrl;

    @Value("${deepseek.model:deepseek-chat}")
    private String model;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public CardService(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /** 生成推荐卡片（JSON 格式），失败回退简单模板 */
    public RecommendationCard generateCard(String userQuery, List<RrfService.ScoredProduct> products) {
        // 构造 Prompt
        StringBuilder productInfo = new StringBuilder();
        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i).product;
            productInfo.append(String.format(
                    "[%d] 名称: %s | 价格: ¥%.0f | 品类: %s | CPU: %s | GPU: %s | RAM: %sGB | 评分: %.1f\n",
                    i + 1, p.getName(), p.getPrice(), p.getCategory(),
                    p.getCpuModel(), p.getGpuModel(), p.getRamGb(), p.getRating()
            ));
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("DeepSeek API Key 未配置，返回 mock 推荐卡片");
            return mockCard(userQuery, products);
        }

        try {
            String jsonStr = callLlm(buildPrompt(userQuery, productInfo.toString()));
            return parseCardJson(jsonStr, userQuery, products);
        } catch (Exception e) {
            log.error("LLM 生成推荐卡片失败: {}，回退模板", e.getMessage());
            return mockCard(userQuery, products);
        }
    }

    private String callLlm(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + apiKey);

        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);

        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("messages", List.of(message));
        body.put("temperature", 0.5);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.postForEntity(apiUrl, request, Map.class);

        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            Object choices = response.getBody().get("choices");
            if (choices instanceof List<?> list && !list.isEmpty()) {
                Object msg = ((Map<?, ?>) list.get(0)).get("message");
                if (msg instanceof Map<?, ?> m) {
                    Object content = m.get("content");
                    return content != null ? content.toString() : "{}";
                }
            }
        }
        throw new RuntimeException("LLM API 调用失败: " + response.getStatusCode());
    }

    private String buildPrompt(String query, String productInfo) {
        return "你是一个电商导购助手。\n" +
                "用户需求：" + query + "\n" +
                "候选商品（按 RRF 融合分数降序）：\n" + productInfo + "\n" +
                "请从候选商品中选出最适合用户需求的 TOP 3，并为每个商品写一段推荐理由（30字以内）。\n" +
                "严格输出 JSON 格式，不要解释文字。JSON 结构：\n" +
                "{\n" +
                "  \"summary\": \"一句话总评，不超过30字\",\n" +
                "  \"items\": [\n" +
                "    {\"index\": 1, \"reason\": \"推荐理由30字内\", \"highlights\": [\"亮点1\", \"亮点2\"]},\n" +
                "    {\"index\": 2, \"reason\": \"...\", \"highlights\": []},\n" +
                "    {\"index\": 3, \"reason\": \"...\", \"highlights\": []}\n" +
                "  ]\n" +
                "}";
    }

    private RecommendationCard parseCardJson(String raw, String query, List<RrfService.ScoredProduct> products) {
        String cleaned = extractJson(raw);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(cleaned, Map.class);

            String summary = (String) map.getOrDefault("summary", "");

            List<RecommendationItem> items = new ArrayList<>();
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> llmItems = (List<Map<String, Object>>) map.getOrDefault("items", List.of());

            for (Map<String, Object> item : llmItems) {
                int idx = ((Number) item.getOrDefault("index", 0)).intValue() - 1;
                if (idx < 0 || idx >= products.size()) continue;
                Product p = products.get(idx).product;

                List<String> highlights = new ArrayList<>();
                Object hl = item.get("highlights");
                if (hl instanceof List<?> list) {
                    for (Object o : list) highlights.add(String.valueOf(o));
                }
                if (highlights.isEmpty()) {
                    // 自动生成亮点
                    if (p.getCpuModel() != null) highlights.add(p.getCpuModel());
                    if (p.getGpuModel() != null) highlights.add(p.getGpuModel());
                    if (p.getPrice() != null && p.getPrice() > 0) highlights.add("¥" + Math.round(p.getPrice()));
                }

                items.add(new RecommendationItem(
                        p.getId(), p.getName(), p.getPrice(), p.getCategory(),
                        (String) item.getOrDefault("reason", ""),
                        highlights,
                        products.get(idx).rrfScore
                ));
            }

            // 如果 LLM 返回太少，补充剩余商品
            for (int i = items.size(); i < Math.min(3, products.size()); i++) {
                Product p = products.get(i).product;
                List<String> hl = new ArrayList<>();
                if (p.getCpuModel() != null) hl.add(p.getCpuModel());
                if (p.getGpuModel() != null) hl.add(p.getGpuModel());
                items.add(new RecommendationItem(
                        p.getId(), p.getName(), p.getPrice(), p.getCategory(),
                        "综合评分 " + String.format("%.3f", products.get(i).rrfScore),
                        hl, products.get(i).rrfScore));
            }

            return new RecommendationCard(query, summary, items);

        } catch (Exception e) {
            log.warn("JSON 解析失败，回退模板: {}", e.getMessage());
            return mockCard(query, products);
        }
    }

    private String extractJson(String raw) {
        if (raw == null) return "{}";
        Matcher m = Pattern.compile("```(?:json)?\\s*(.*?)\\s*```", Pattern.DOTALL).matcher(raw);
        if (m.find()) return m.group(1).trim();
        int start = raw.indexOf('{');
        int end = raw.lastIndexOf('}');
        if (start >= 0 && end > start) return raw.substring(start, end + 1);
        return raw.trim();
    }

    private RecommendationCard mockCard(String query, List<RrfService.ScoredProduct> products) {
        List<RecommendationItem> items = new ArrayList<>();
        for (int i = 0; i < Math.min(3, products.size()); i++) {
            Product p = products.get(i).product;
            List<String> hl = new ArrayList<>();
            if (p.getCpuModel() != null) hl.add(p.getCpuModel());
            if (p.getGpuModel() != null) hl.add(p.getGpuModel());
            if (p.getPrice() != null && p.getPrice() > 0) hl.add("¥" + Math.round(p.getPrice()));
            items.add(new RecommendationItem(
                    p.getId(), p.getName(), p.getPrice(), p.getCategory(),
                    "RRF 综合排名 #" + (i + 1) + "，RRF 分 " + String.format("%.3f", products.get(i).rrfScore),
                    hl, products.get(i).rrfScore));
        }
        return new RecommendationCard(query, "为您推荐 TOP " + items.size() + " 件商品", items);
    }

    // ============ DTO ============

    public record RecommendationCard(String query, String summary, List<RecommendationItem> items) {}

    public record RecommendationItem(
            Long productId, String name, Double price, String category,
            String reason, List<String> highlights, double rrfScore
    ) {}
}
