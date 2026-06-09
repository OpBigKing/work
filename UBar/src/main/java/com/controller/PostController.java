package com.controller;
import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.entity.Notification;
import com.entity.Post;
import com.entity.User;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mapper.NotificationMapper;
import com.mapper.PostMapper;
import com.mapper.UserMapper;
import com.service.ExpService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/posts")
public class PostController {

    private final ObjectMapper objectMapper = new ObjectMapper();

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

    // 列表 + 分页 + 分类 + 关键词 + 排序
    @GetMapping
    public Result<Page<Post>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            String category, String keyword, String sort) {

        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        if(category != null) wrapper.eq(Post::getCategory, category);
        if(keyword != null) wrapper.like(Post::getTitle, keyword).or().like(Post::getContent, keyword);

        // 排序逻辑修正
        if (sort == null || "latest".equals(sort)) {
            // 默认按创建时间降序（最新）
            wrapper.orderByDesc(Post::getCreateTime);
        } else if ("hot".equals(sort)) {
            // 最热：按浏览量和评论数综合排序
            wrapper.orderByDesc(Post::getViewCount)
                    .orderByDesc(Post::getCommentCount);
        } else if ("mostLiked".equals(sort)) {
            // 最多点赞
            wrapper.orderByDesc(Post::getLikeCount);
        } else {
            // 兜底：默认最新
            wrapper.orderByDesc(Post::getCreateTime);
        }

        Page<Post> postPage = postMapper.selectPage(new Page<>(page, size), wrapper);
        
        // 填充作者信息和转换 images
        for (Post post : postPage.getRecords()) {
            // 转换 images 字段
            try {
                if (post.getImages() != null && !post.getImages().isEmpty()) {
                    List<String> imagesList = objectMapper.readValue(post.getImages(), new TypeReference<List<String>>() {});
                    post.setImagesList(imagesList);
                }
            } catch (Exception e) {
                post.setImagesList(new ArrayList<>());
            }
            
            if (post.getUserId() != null) {
                User author = userMapper.selectById(post.getUserId());
                if (author != null) {
                    Post.Author authorInfo = new Post.Author();
                    authorInfo.setId(author.getId());
                    authorInfo.setUsername(author.getUsername());
                    authorInfo.setAvatar(author.getAvatar());
                    authorInfo.setLevel(author.getCalculatedLevel());
                    post.setAuthor(authorInfo);
                }
            }
        }
        
        return Result.success(postPage);
    }

    // 帖子详情
    @GetMapping("/{id}")
    public Result<Post> detail(@PathVariable Long id) {
        Post post = postMapper.selectById(id);
        if (post != null) {
            post.setViewCount(post.getViewCount() + 1);
            postMapper.updateById(post);
            
            // 转换 images 字段
            try {
                if (post.getImages() != null && !post.getImages().isEmpty()) {
                    List<String> imagesList = objectMapper.readValue(post.getImages(), new TypeReference<List<String>>() {});
                    post.setImagesList(imagesList);
                }
            } catch (Exception e) {
                post.setImagesList(new ArrayList<>());
            }
            
            // 填充作者信息
            if (post.getUserId() != null) {
                User author = userMapper.selectById(post.getUserId());
                if (author != null) {
                    Post.Author authorInfo = new Post.Author();
                    authorInfo.setId(author.getId());
                    authorInfo.setUsername(author.getUsername());
                    authorInfo.setAvatar(author.getAvatar());
                    authorInfo.setLevel(author.getCalculatedLevel());
                    post.setAuthor(authorInfo);
                }
            }
        }
        return Result.success(post);
    }

    // 发布
    @PostMapping
    public Result<?> create(@RequestBody Map<String, Object> params, @RequestHeader(value = "Authorization", required = false) String token) {
        Post post = new Post();
        post.setTitle((String) params.get("title"));
        post.setContent((String) params.get("content"));
        post.setCategory((String) params.get("category"));
        post.setUserId(params.get("userId") != null ? Long.valueOf(params.get("userId").toString()) : null);
        post.setUserName((String) params.get("userName"));
        
        // 处理 tags
        Object tagsObj = params.get("tags");
        if (tagsObj instanceof List) {
            try {
                String tagsJson = objectMapper.writeValueAsString(tagsObj);
                post.setTags(objectMapper.readValue(tagsJson, new TypeReference<List<String>>() {}));
            } catch (Exception e) {}
        }
        
        // 处理 images - 将数组转换为 JSON 字符串
        Object imagesObj = params.get("images");
        if (imagesObj instanceof List) {
            try {
                String imagesJson = objectMapper.writeValueAsString(imagesObj);
                post.setImages(imagesJson);
            } catch (Exception e) {}
        }
        
        postMapper.insert(post);
        
        if (token != null && token.startsWith("Bearer ")) {
            token = token.replace("Bearer ", "");
            Long userId = jwtUtil.getUserIdFromToken(token);
            expService.addPostExp(userId);
        }
        
        return Result.success("发布成功");
    }

    // 修改
    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody Post post) {
        post.setId(id);
        postMapper.updateById(post);
        return Result.success();
    }

    // 删除
    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        postMapper.deleteById(id);
        return Result.success();
    }

    // 点赞
    @PostMapping("/{id}/like")
    public Result<?> like(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String token) {
        Post post = postMapper.selectById(id);
        
        boolean isLiked = false;
        if (token != null && token.startsWith("Bearer ")) {
            token = token.replace("Bearer ", "");
            Long fromUserId = jwtUtil.getUserIdFromToken(token);
            
            // 这里可以添加点赞记录逻辑，暂时只做点赞数增加
            post.setLikeCount(post.getLikeCount() + 1);
            isLiked = true;
        }
        
        postMapper.updateById(post);
        
        if (isLiked && token != null) {
            token = token.replace("Bearer ", "");
            Long fromUserId = jwtUtil.getUserIdFromToken(token);
            
            expService.addLikeExp(fromUserId);
            
            if (post.getUserId() != null && !post.getUserId().equals(fromUserId)) {
                expService.addLikedExp(post.getUserId());
                
                Notification notification = new Notification();
                notification.setUserId(post.getUserId());
                notification.setFromUserId(fromUserId);
                notification.setType("like");
                notification.setTargetId(id);
                notification.setContent("点赞了你的帖子：" + (post.getTitle() != null ? post.getTitle() : ""));
                notification.setIsRead(0);
                notification.setCreateTime(LocalDateTime.now());
                notificationMapper.insert(notification);
            }
        }
        
        return Result.success(post.getLikeCount());
    }

    // 搜索
    @GetMapping("/search")
    public Result<List<Post>> search(String keyword) {
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(Post::getTitle, keyword).or().like(Post::getContent, keyword);
        return Result.success(postMapper.selectList(wrapper));
    }

    // 热门
    @GetMapping("/hot")
    public Result<List<Post>> hot(@RequestParam(defaultValue = "5") Integer limit) {
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Post::getLikeCount).last("limit " + limit);
        return Result.success(postMapper.selectList(wrapper));
    }

}
