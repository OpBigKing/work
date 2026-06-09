package com.controller;

import com.JwtUtil;
import com.Result;
import com.entity.User;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("")
public class UploadController {

    @Resource
    private UserMapper userMapper;
    @Resource
    private JwtUtil jwtUtil;

    @PostMapping("/upload/avatar")
    public Result<String> uploadAvatar(@RequestHeader("Authorization") String token, @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String filename = UUID.randomUUID().toString().replace("-", "") + suffix;

        String uploadPath = "D:/shixun/myvue/public/avatar/";
        File dir = new File(uploadPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try {
            file.transferTo(new File(uploadPath + filename));
        } catch (IOException e) {
            return Result.error("文件保存失败");
        }

        String avatarUrl = "/avatar/" + filename;

        User user = userMapper.selectById(userId);
        user.setAvatar(avatarUrl);
        userMapper.updateById(user);

        return Result.success(avatarUrl);
    }
    
    @PostMapping("/upload/image")
    public Result<String> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        String originalFilename = file.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        String filename = UUID.randomUUID().toString().replace("-", "") + suffix;

        String uploadPath = "D:/shixun/myvue/public/images/";
        File dir = new File(uploadPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        try {
            file.transferTo(new File(uploadPath + filename));
        } catch (IOException e) {
            return Result.error("文件保存失败");
        }

        String imageUrl = "/images/" + filename;
        return Result.success(imageUrl);
    }
}
