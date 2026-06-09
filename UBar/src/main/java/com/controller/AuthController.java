package com.controller;


import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.entity.User;
import com.mapper.UserMapper;
import com.service.ExpService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;


@RestController
@RequestMapping("/auth")
public class AuthController {

    @Resource
    private UserMapper userMapper;

    @Resource
    private JwtUtil jwtUtil;
    
    @Resource
    private ExpService expService;

    // 登录 → 返回 token
    @PostMapping("/login")
    public Result<?> login(@RequestBody User user) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, user.getUsername())
                .eq(User::getPassword, user.getPassword());

        User loginUser = userMapper.selectOne(wrapper);
        if (loginUser == null) {
            return Result.error("用户名或密码错误");
        }

        // 生成 token
        String token = jwtUtil.generateToken(loginUser.getId());
        
        // 每日登录经验
        expService.addLoginExp(loginUser.getId());
        
        // 清除密码
        loginUser.setPassword(null);

        // 返回一个包含 token 和 user 的 Map
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("user", loginUser);

        return Result.success(result);
    }


    // 注册
    @PostMapping("/register")
    public Result<?> register(@RequestBody User user) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, user.getUsername());
        if (userMapper.selectOne(wrapper) != null) {
            return Result.error("用户名已存在");
        }
        user.setLevel(1);
        user.setExperience(0L);
        userMapper.insert(user);
        return Result.success("注册成功");
    }
}