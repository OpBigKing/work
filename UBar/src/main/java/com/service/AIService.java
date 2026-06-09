package com.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 调用服务 — 统一管理 AI API 调用逻辑
 * 消除了 CommentController 和 AIController 中的重复代码
 */
@Service
public class AIService {

    @Value("${ai.api.key:}")
    private String apiKey;

    @Value("${ai.api.url:https://ark.cn-beijing.volces.com/api/v3/chat/completions}")
    private String apiUrl;

    private static final String MODEL = "doubao-seed-1-6-flash-250828";

    /**
     * 调用 AI 生成回复
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @return AI 回复内容，失败时返回 null
     */
    public String callAI(String systemPrompt, String userMessage) {
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("[AIService] 未配置 API Key");
            return null;
        }

        try {
            RestTemplate restTemplate = new RestTemplate();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            Map<String, Object> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", systemPrompt);

            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", userMessage);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", MODEL);
            requestBody.put("messages", new Object[]{systemMsg, userMsg});
            requestBody.put("max_tokens", 30000);
            requestBody.put("temperature", 0.7);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response = restTemplate.exchange(
                    apiUrl,
                    HttpMethod.POST,
                    entity,
                    Map.class
            );

            if (response.getBody() != null && response.getBody().containsKey("choices")) {
                Object choicesObj = response.getBody().get("choices");
                if (choicesObj instanceof List && !((List<?>) choicesObj).isEmpty()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> firstChoice = (Map<String, Object>) ((List<?>) choicesObj).get(0);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> messageObj = (Map<String, Object>) firstChoice.get("message");
                    return (String) messageObj.get("content");
                }
            }

            return null;
        } catch (Exception e) {
            System.err.println("[AIService] 调用失败: " + e.getMessage());
            return null;
        }
    }
}
