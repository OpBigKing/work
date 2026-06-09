package com.controller;

import com.Result;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.entity.Comment;
import com.entity.Post;
import com.mapper.CommentMapper;
import com.mapper.PostMapper;
import jakarta.annotation.Resource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/comments")
public class CommentOperateController {

    @Resource
    private CommentMapper commentMapper;

    @Resource
    private PostMapper postMapper;

    @DeleteMapping("/{id}")
    @Transactional
    public Result<?> delete(@PathVariable Long id) {
        // 先获取评论信息（获取 postId）
        Comment comment = commentMapper.selectById(id);
        if (comment != null) {
            // 删除评论
            commentMapper.deleteById(id);

            // 更新帖子的评论数（减少1）
            LambdaUpdateWrapper<Post> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Post::getId, comment.getPostId())
                    .setSql("comment_count = GREATEST(comment_count - 1, 0)");  // 防止负数
            postMapper.update(null, updateWrapper);
        }

        return Result.success("删除成功");
    }

    @PostMapping("/{id}/like")
    public Result<?> like(@PathVariable Long id) {
        Comment comment = commentMapper.selectById(id);
        comment.setLikeCount(comment.getLikeCount() + 1);
        commentMapper.updateById(comment);
        return Result.success("点赞成功");
    }
}