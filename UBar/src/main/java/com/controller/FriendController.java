package com.controller;

import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.entity.Friend;
import com.entity.Notification;
import com.entity.User;
import com.mapper.FriendMapper;
import com.mapper.NotificationMapper;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/friend")
public class FriendController {

    @Resource
    private FriendMapper friendMapper;
    @Resource
    private NotificationMapper notificationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private JwtUtil jwtUtil;

    @PostMapping("/apply/{friendId}")
    public Result<?> applyFriend(@PathVariable Long friendId, @RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        if (userId.equals(friendId)) {
            return Result.error("不能添加自己为好友");
        }

        LambdaQueryWrapper<Friend> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Friend::getUserId, userId).eq(Friend::getFriendId, friendId);
        wrapper.last("limit 1");
        Friend existing = friendMapper.selectOne(wrapper);
        if (existing != null) {
            return Result.error("你们已经是好友或已发送过申请");
        }

        Friend friend = new Friend();
        friend.setUserId(userId);
        friend.setFriendId(friendId);
        friend.setStatus(0);
        friend.setCreateTime(LocalDateTime.now());
        friendMapper.insert(friend);

        User friendUser = userMapper.selectById(friendId);
        Notification notification = new Notification();
        notification.setUserId(friendId);
        notification.setFromUserId(userId);
        notification.setType("friend_apply");
        notification.setTargetId(friendId);
        notification.setContent("申请加你为好友");
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(notification);

        return Result.success("好友申请已发送");
    }

    @PostMapping("/handle")
    public Result<?> handleFriend(@RequestBody Map<String, Object> params, @RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        Long fromUserId = Long.parseLong(params.get("fromUserId").toString());
        Integer action = Integer.parseInt(params.get("action").toString());

        LambdaQueryWrapper<Friend> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Friend::getUserId, fromUserId).eq(Friend::getFriendId, userId);
        wrapper.last("limit 1");
        Friend friendRequest = friendMapper.selectOne(wrapper);

        if (friendRequest == null) {
            return Result.error("不存在的好友申请");
        }

        if (action == 1) {
            friendRequest.setStatus(1);
            friendRequest.setUpdateTime(LocalDateTime.now());
            friendMapper.updateById(friendRequest);

            Friend friend = new Friend();
            friend.setUserId(userId);
            friend.setFriendId(fromUserId);
            friend.setStatus(1);
            friend.setCreateTime(LocalDateTime.now());
            friend.setUpdateTime(LocalDateTime.now());
            friendMapper.insert(friend);

            User fromUser = userMapper.selectById(fromUserId);
            Notification notification = new Notification();
            notification.setUserId(fromUserId);
            notification.setFromUserId(userId);
            notification.setType("friend_agree");
            notification.setTargetId(userId);
            notification.setContent("同意了你的好友申请");
            notification.setIsRead(0);
            notification.setCreateTime(LocalDateTime.now());
            notificationMapper.insert(notification);

            return Result.success("已同意好友申请");
        } else {
            friendRequest.setStatus(2);
            friendRequest.setUpdateTime(LocalDateTime.now());
            friendMapper.updateById(friendRequest);
            return Result.success("已拒绝好友申请");
        }
    }

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getFriends(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        LambdaQueryWrapper<Friend> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Friend::getUserId, userId).eq(Friend::getStatus, 1);
        List<Friend> friends = friendMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Friend f : friends) {
            User friendUser = userMapper.selectById(f.getFriendId());
            if (friendUser != null) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", friendUser.getId());
                map.put("username", friendUser.getUsername());
                map.put("avatar", friendUser.getAvatar());
                result.add(map);
            }
        }
        return Result.success(result);
    }

    @GetMapping("/status/{friendId}")
    public Result<Integer> getFriendStatus(@PathVariable Long friendId, @RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        LambdaQueryWrapper<Friend> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Friend::getUserId, userId).eq(Friend::getFriendId, friendId);
        wrapper.last("limit 1");
        Friend friend = friendMapper.selectOne(wrapper);

        if (friend == null) {
            return Result.success(0);
        }
        return Result.success(friend.getStatus());
    }
}
