package com.controller;

import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.entity.Comment;
import com.entity.Notification;
import com.entity.Post;
import com.entity.User;
import com.mapper.CommentMapper;
import com.mapper.NotificationMapper;
import com.mapper.PostMapper;
import com.mapper.UserMapper;
import com.service.AIService;
import com.service.ExpService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/posts/{postId}/comments")
public class CommentController {

    @Resource
    private CommentMapper commentMapper;

    @Resource
    private PostMapper postMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private NotificationMapper notificationMapper;

    @Resource
    private JwtUtil jwtUtil;

    @Resource
    private ExpService expService;

    @Resource
    private AIService aiService;

    private static final Long AI_USER_ID = 5L;
    private static final String AI_USER_NAME = "AI小助手";

    // 获取评论列表
    @GetMapping
    public Result<Page<Comment>> list(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getPostId, postId);
        wrapper.orderByDesc(Comment::getCreateTime);

        Page<Comment> commentPage = commentMapper.selectPage(new Page<>(page, size), wrapper);

        // 填充作者信息
        for (Comment comment : commentPage.getRecords()) {
            if (comment.getUserId() != null) {
                User author = userMapper.selectById(comment.getUserId());
                if (author != null) {
                    Comment.Author authorInfo = new Comment.Author();
                    authorInfo.setId(author.getId());
                    authorInfo.setUsername(author.getUsername());
                    authorInfo.setAvatar(author.getAvatar());
                    authorInfo.setLevel(author.getCalculatedLevel());
                    comment.setAuthor(authorInfo);
                }
            }
        }

        return Result.success(commentPage);
    }

    // 发布评论
    @PostMapping
    public Result<?> create(
            @PathVariable Long postId,
            @RequestBody Comment comment,
            @RequestHeader(value = "Authorization", required = false) String token
    ) {
        comment.setPostId(postId);

        Long fromUserId = null;
        if (token != null && token.startsWith("Bearer ")) {
            token = token.replace("Bearer ", "");
            fromUserId = jwtUtil.getUserIdFromToken(token);
            comment.setUserId(fromUserId);
            User fromUser = userMapper.selectById(fromUserId);
            if (fromUser != null) {
                comment.setUserName(fromUser.getUsername());
            }

            expService.addCommentExp(fromUserId);
        }

        commentMapper.insert(comment);

        // 检测评论内容是否包含@AI小助手，如果是则调用AI回复
        String commentContent = comment.getContent();
        if (commentContent != null && commentContent.contains("@AI小助手")) {
            Post post = postMapper.selectById(postId);
            if (post != null) {
                String systemPrompt = "你是AI小助手，请友好地回复用户的问题。";
                String userMessage = "用户在你的帖子标题【" + post.getTitle() + "】下评论，内容为："
                        + commentContent.replace("@AI小助手", "").trim()
                        + "。请作为AI小助手回复这个用户，回复要友好、有帮助。";
                String aiResponse = aiService.callAI(systemPrompt, userMessage);
                if (aiResponse != null && !aiResponse.isEmpty()) {
                    Comment aiComment = new Comment();
                    aiComment.setPostId(postId);
                    aiComment.setUserId(AI_USER_ID);
                    aiComment.setUserName(AI_USER_NAME);
                    aiComment.setContent(aiResponse);
                    aiComment.setCreateTime(LocalDateTime.now());
                    commentMapper.insert(aiComment);

                    post.setCommentCount(post.getCommentCount() + 1);
                    postMapper.updateById(post);
                }
            }
        }

        // 更新帖子的评论数
        Post post = postMapper.selectById(postId);
        if (post != null) {
            post.setCommentCount(post.getCommentCount() + 1);
            postMapper.updateById(post);

            // 创建通知
            if (post.getUserId() != null && fromUserId != null && !post.getUserId().equals(fromUserId)) {
                Notification notification = new Notification();
                notification.setUserId(post.getUserId());
                notification.setFromUserId(fromUserId);
                notification.setType("comment");
                notification.setTargetId(postId);
                notification.setContent("评论了你的帖子：" + (post.getTitle() != null ? post.getTitle() : ""));
                notification.setIsRead(0);
                notification.setCreateTime(LocalDateTime.now());
                notificationMapper.insert(notification);
            }
        }

        return Result.success("发表成功");
    }
}
