package com.controller;

import com.Result;
import com.entity.Comment;
import com.entity.Post;
import com.entity.User;
import com.mapper.CommentMapper;
import com.mapper.PostMapper;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AIController {

    @Value("${ai.api.key:eddeaea4-05d1-4c2e-8067-ea98f91416be}")
    private String apiKey;

    @Value("${ai.api.url:https://ark.cn-beijing.volces.com/api/v3/chat/completions}")
    private String apiUrl;

    @Resource
    private PostMapper postMapper;

    @Resource
    private CommentMapper commentMapper;

    @Resource
    private UserMapper userMapper;

    private static final Long AI_USER_ID = 5L;
    private static final String AI_USER_NAME = "AI小助手";

    @PostMapping("/reply/{postId}")
    public Result<?> aiReply(@PathVariable Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            return Result.error("帖子不存在");
        }

        String prompt = "根据贴主的帖子内容回复贴主，回复要友好、有帮助。帖子内容：\n标题：" + post.getTitle() + "\n内容：" + post.getContent();

        String aiResponse = callAI(prompt);
        if (aiResponse == null || aiResponse.isEmpty()) {
            return Result.error("AI生成回复失败");
        }

        User aiUser = userMapper.selectById(AI_USER_ID);
        
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(AI_USER_ID);
        comment.setUserName(AI_USER_NAME);
        comment.setContent(aiResponse);
        comment.setCreateTime(LocalDateTime.now());
        commentMapper.insert(comment);

        post.setAiReplied(1);
        post.setCommentCount((post.getCommentCount() == null ? 0 : post.getCommentCount()) + 1);
        postMapper.updateById(post);

        Map<String, Object> result = new HashMap<>();
        result.put("comment", comment);
        result.put("message", "AI回复成功");
        
        return Result.success(result);
    }

    private String callAI(String message) {
        try {
            RestTemplate restTemplate = new RestTemplate();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "doubao-seed-1-6-flash-250828");
            
            Map<String, Object> systemMsg = new HashMap<>();
            systemMsg.put("role", "system");
            systemMsg.put("content", "根据贴主的帖子内容回答贴主");
            
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", message);
            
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
                if (choicesObj instanceof java.util.List && !((java.util.List<?>) choicesObj).isEmpty()) {
                    Map<String, Object> firstChoice = (Map<String, Object>) ((java.util.List<?>) choicesObj).get(0);
                    Map<String, Object> messageObj = (Map<String, Object>) firstChoice.get("message");
                    return (String) messageObj.get("content");
                }
            }
            
            return "感谢您的发帖，期待看到其他用户的回复！";
        } catch (Exception e) {
            e.printStackTrace();
            return "感谢您的发帖，期待看到其他用户的回复！";
        }
    }
}
