package com.controller;

import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.entity.Comment;
import com.entity.Post;
import com.entity.User;
import com.mapper.CommentMapper;
import com.mapper.PostMapper;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserMapper userMapper;
    @Resource
    private PostMapper postMapper;
    @Resource
    private CommentMapper commentMapper;
    @Resource
    private JwtUtil jwtUtil;

    // 获取当前用户信息
    @GetMapping("/info")
    public Result<User> info(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        User user = userMapper.selectById(userId);
        user.setPassword(null);
        user.setLevel(user.getCalculatedLevel());
        return Result.success(user);
    }

    // 根据ID获取用户信息（公开信息）
    @GetMapping("/{userId}")
    public Result<User> getUserById(@PathVariable Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setPassword(null);
        return Result.success(user);
    }

    // 更新用户信息
    @PutMapping("/info")
    public Result<?> updateInfo(@RequestHeader("Authorization") String token, @RequestBody User user) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);
        
        User existingUser = userMapper.selectById(userId);
        
        if (user.getUsername() != null && !user.getUsername().equals(existingUser.getUsername())) {
            String newUsername = user.getUsername().trim();
            if (newUsername.length() < 2 || newUsername.length() > 20) {
                return Result.error("用户名长度需在2-20个字符之间");
            }
            if (!newUsername.matches("^[a-zA-Z0-9_\\u4e00-\\u9fa5]+$")) {
                return Result.error("用户名只能包含字母、数字、下划线和中文");
            }
            
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, newUsername).ne(User::getId, userId);
            User existing = userMapper.selectOne(wrapper);
            if (existing != null) {
                return Result.error("用户名已被注册");
            }
            
            existingUser.setUsername(newUsername);
        }
        
        if (user.getEmail() != null) {
            existingUser.setEmail(user.getEmail());
        }
        if (user.getBio() != null) {
            existingUser.setBio(user.getBio());
        }
        if (user.getAvatar() != null) {
            existingUser.setAvatar(user.getAvatar());
        }
        if (user.getGrade() != null) {
            existingUser.setGrade(user.getGrade());
        }
        if (user.getGender() != null) {
            existingUser.setGender(user.getGender());
        }
        
        userMapper.updateById(existingUser);
        return Result.success();
    }

    // 修改密码
    @PutMapping("/password")
    public Result<?> updatePassword(@RequestHeader("Authorization") String token, @RequestBody Map<String, String> params) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);
        
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");
        
        if (oldPassword == null || newPassword == null) {
            return Result.error("请填写完整信息");
        }
        
        if (newPassword.length() < 6 || newPassword.length() > 20) {
            return Result.error("新密码长度需在6-20个字符之间");
        }
        
        User user = userMapper.selectById(userId);
        if (!user.getPassword().equals(oldPassword)) {
            return Result.error("原密码错误");
        }
        
        user.setPassword(newPassword);
        userMapper.updateById(user);
        return Result.success("密码修改成功");
    }

    // 获取用户发布的帖子
    @GetMapping("/{userId}/posts")
    public Result<List<Post>> getUserPosts(@PathVariable Long userId) {
        LambdaQueryWrapper<Post> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Post::getUserId, userId).orderByDesc(Post::getCreateTime);
        List<Post> posts = postMapper.selectList(wrapper);
        return Result.success(posts);
    }

    // 获取用户评论
    @GetMapping("/{userId}/comments")
    public Result<List<Comment>> getUserComments(@PathVariable Long userId) {
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Comment::getUserId, userId).orderByDesc(Comment::getCreateTime);
        List<Comment> comments = commentMapper.selectList(wrapper);
        return Result.success(comments);
    }
}