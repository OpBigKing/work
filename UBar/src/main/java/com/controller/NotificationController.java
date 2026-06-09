package com.controller;

import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.entity.Notification;
import com.entity.User;
import com.mapper.NotificationMapper;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    @Resource
    private NotificationMapper notificationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private JwtUtil jwtUtil;

    @GetMapping
    public Result<List<Map<String, Object>>> list(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId).orderByDesc(Notification::getCreateTime);
        List<Notification> notifications = notificationMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Notification n : notifications) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", n.getId());
            map.put("type", n.getType());
            map.put("content", n.getContent());
            map.put("isRead", n.getIsRead());
            map.put("createTime", n.getCreateTime());
            map.put("targetId", n.getTargetId());

            User fromUser = userMapper.selectById(n.getFromUserId());
            if (fromUser != null) {
                Map<String, Object> fromUserMap = new HashMap<>();
                fromUserMap.put("id", fromUser.getId());
                fromUserMap.put("username", fromUser.getUsername());
                fromUserMap.put("avatar", fromUser.getAvatar());
                map.put("fromUser", fromUserMap);
            }
            result.add(map);
        }
        return Result.success(result);
    }

    @GetMapping("/unread-count")
    public Result<Integer> unreadCount(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId).eq(Notification::getIsRead, 0);
        Long count = notificationMapper.selectCount(wrapper);
        return Result.success(count.intValue());
    }

    @PutMapping("/read-all")
    public Result<?> readAll(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        List<Notification> notifications = notificationMapper.selectList(
            new LambdaQueryWrapper<Notification>().eq(Notification::getUserId, userId)
        );
        for (Notification n : notifications) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
        return Result.success();
    }
}
