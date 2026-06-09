package com.controller;

import com.JwtUtil;
import com.Result;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.entity.Friend;
import com.entity.Message;
import com.entity.Notification;
import com.entity.User;
import com.mapper.FriendMapper;
import com.mapper.MessageMapper;
import com.mapper.NotificationMapper;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/message")
public class MessageController {

    @Resource
    private MessageMapper messageMapper;
    @Resource
    private NotificationMapper notificationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private FriendMapper friendMapper;
    @Resource
    private JwtUtil jwtUtil;

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getConversationList(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        LambdaQueryWrapper<Friend> friendWrapper = new LambdaQueryWrapper<>();
        friendWrapper.eq(Friend::getUserId, userId).eq(Friend::getStatus, 1);
        List<Friend> friends = friendMapper.selectList(friendWrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        
        for (Friend f : friends) {
            User friend = userMapper.selectById(f.getFriendId());
            if (friend == null) continue;

            LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
            wrapper.and(w -> w.eq(Message::getSenderId, userId).eq(Message::getReceiverId, f.getFriendId())
                .or().eq(Message::getSenderId, f.getFriendId()).eq(Message::getReceiverId, userId));
            wrapper.orderByDesc(Message::getCreateTime);
            wrapper.last("limit 1");
            Message lastMessage = messageMapper.selectOne(wrapper);

            LambdaQueryWrapper<Message> unreadWrapper = new LambdaQueryWrapper<>();
            unreadWrapper.eq(Message::getReceiverId, userId)
                .eq(Message::getSenderId, f.getFriendId())
                .eq(Message::getIsRead, 0);
            Long unreadCount = messageMapper.selectCount(unreadWrapper);

            Map<String, Object> map = new HashMap<>();
            map.put("friendId", friend.getId());
            map.put("friendUsername", friend.getUsername());
            map.put("friendAvatar", friend.getAvatar());
            map.put("friendLevel", friend.getCalculatedLevel());
            map.put("lastMessage", lastMessage != null ? lastMessage.getContent() : "");
            map.put("lastTime", lastMessage != null ? lastMessage.getCreateTime() : null);
            map.put("unreadCount", unreadCount);
            result.add(map);
        }

        result.sort((a, b) -> {
            LocalDateTime t1 = (LocalDateTime) a.get("lastTime");
            LocalDateTime t2 = (LocalDateTime) b.get("lastTime");
            if (t1 == null) return 1;
            if (t2 == null) return -1;
            return t2.compareTo(t1);
        });

        return Result.success(result);
    }

    @GetMapping("/chat/{friendId}")
    public Result<List<Map<String, Object>>> getChatMessages(@PathVariable Long friendId, @RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(Message::getSenderId, userId).eq(Message::getReceiverId, friendId)
            .or().eq(Message::getSenderId, friendId).eq(Message::getReceiverId, userId));
        wrapper.orderByAsc(Message::getCreateTime);
        List<Message> messages = messageMapper.selectList(wrapper);

        for (Message m : messages) {
            if (m.getReceiverId().equals(userId) && m.getIsRead() == 0) {
                m.setIsRead(1);
                messageMapper.updateById(m);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Message m : messages) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", m.getId());
            map.put("senderId", m.getSenderId());
            map.put("content", m.getContent());
            map.put("image", m.getImage());
            map.put("createTime", m.getCreateTime());
            map.put("isMe", m.getSenderId().equals(userId));
            result.add(map);
        }
        return Result.success(result);
    }

    @PostMapping("/send/{friendId}")
    public Result<?> sendMessage(@PathVariable Long friendId, @RequestBody Map<String, String> params, @RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        String content = params.get("content");
        String image = params.get("image");
        
        if ((content == null || content.trim().isEmpty()) && (image == null || image.trim().isEmpty())) {
            return Result.error("消息内容不能为空");
        }

        Message message = new Message();
        message.setSenderId(userId);
        message.setReceiverId(friendId);
        message.setContent(content);
        message.setImage(image);
        message.setIsRead(0);
        message.setCreateTime(LocalDateTime.now());
        messageMapper.insert(message);

        Notification notification = new Notification();
        notification.setUserId(friendId);
        notification.setFromUserId(userId);
        notification.setType("chat");
        notification.setTargetId(userId);
        notification.setContent("给你发了一条私信：" + (content.length() > 20 ? content.substring(0, 20) + "..." : content));
        notification.setIsRead(0);
        notification.setCreateTime(LocalDateTime.now());
        notificationMapper.insert(notification);

        return Result.success("发送成功");
    }

    @GetMapping("/unread-total")
    public Result<Integer> getTotalUnread(@RequestHeader("Authorization") String token) {
        token = token.replace("Bearer ", "");
        Long userId = jwtUtil.getUserIdFromToken(token);

        Long count = messageMapper.selectCount(
            new LambdaQueryWrapper<Message>().eq(Message::getReceiverId, userId).eq(Message::getIsRead, 0)
        );
        return Result.success(count.intValue());
    }
}
