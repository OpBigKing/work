package com.controller;

import com.Result;
import com.entity.Comment;
import com.entity.Post;
import com.mapper.CommentMapper;
import com.mapper.PostMapper;
import com.mapper.UserMapper;
import com.service.AIService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/ai")
public class AIController {

    @Resource
    private PostMapper postMapper;

    @Resource
    private CommentMapper commentMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private AIService aiService;

    private static final Long AI_USER_ID = 5L;
    private static final String AI_USER_NAME = "AI小助手";

    @PostMapping("/reply/{postId}")
    public Result<?> aiReply(@PathVariable Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            return Result.error("帖子不存在");
        }

        String systemPrompt = "根据贴主的帖子内容回答贴主";
        String userMessage = "根据贴主的帖子内容回复贴主，回复要友好、有帮助。帖子内容：\n标题："
                + post.getTitle() + "\n内容：" + post.getContent();

        String aiResponse = aiService.callAI(systemPrompt, userMessage);
        if (aiResponse == null || aiResponse.isEmpty()) {
            return Result.error("AI生成回复失败，请稍后重试");
        }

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
}
