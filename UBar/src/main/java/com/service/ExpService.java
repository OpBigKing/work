package com.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.entity.User;
import com.entity.UserDailyExp;
import com.mapper.UserDailyExpMapper;
import com.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class ExpService {

    @Resource
    private UserDailyExpMapper userDailyExpMapper;
    @Resource
    private UserMapper userMapper;

    private static final int LOGIN_EXP = 5;
    private static final int POST_EXP = 5;
    private static final int COMMENT_EXP = 3;
    private static final int LIKE_EXP = 2;
    private static final int LIKED_EXP = 2;

    private static final int MAX_LOGIN_EXP = 5;
    private static final int MAX_POST_EXP = 15;
    private static final int MAX_COMMENT_EXP = 15;
    private static final int MAX_LIKE_EXP = 10;
    private static final int MAX_LIKED_EXP = 50;

    public void addLoginExp(Long userId) {
        UserDailyExp dailyExp = getOrCreateDailyExp(userId);
        if (dailyExp.getLoginExp() < MAX_LOGIN_EXP) {
            dailyExp.setLoginExp(dailyExp.getLoginExp() + LOGIN_EXP);
            userDailyExpMapper.updateById(dailyExp);
            addExpToUser(userId, LOGIN_EXP);
        }
    }

    public void addPostExp(Long userId) {
        UserDailyExp dailyExp = getOrCreateDailyExp(userId);
        if (dailyExp.getPostExp() < MAX_POST_EXP) {
            dailyExp.setPostExp(dailyExp.getPostExp() + POST_EXP);
            userDailyExpMapper.updateById(dailyExp);
            addExpToUser(userId, POST_EXP);
        }
    }

    public void addCommentExp(Long userId) {
        UserDailyExp dailyExp = getOrCreateDailyExp(userId);
        if (dailyExp.getCommentExp() < MAX_COMMENT_EXP) {
            dailyExp.setCommentExp(dailyExp.getCommentExp() + COMMENT_EXP);
            userDailyExpMapper.updateById(dailyExp);
            addExpToUser(userId, COMMENT_EXP);
        }
    }

    public void addLikeExp(Long userId) {
        UserDailyExp dailyExp = getOrCreateDailyExp(userId);
        if (dailyExp.getLikeExp() < MAX_LIKE_EXP) {
            dailyExp.setLikeExp(dailyExp.getLikeExp() + LIKE_EXP);
            userDailyExpMapper.updateById(dailyExp);
            addExpToUser(userId, LIKE_EXP);
        }
    }

    public void addLikedExp(Long userId) {
        UserDailyExp dailyExp = getOrCreateDailyExp(userId);
        if (dailyExp.getLikedExp() < MAX_LIKED_EXP) {
            dailyExp.setLikedExp(dailyExp.getLikedExp() + LIKED_EXP);
            userDailyExpMapper.updateById(dailyExp);
            addExpToUser(userId, LIKED_EXP);
        }
    }

    private UserDailyExp getOrCreateDailyExp(Long userId) {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<UserDailyExp> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserDailyExp::getUserId, userId).eq(UserDailyExp::getDate, today);
        UserDailyExp dailyExp = userDailyExpMapper.selectOne(wrapper);

        if (dailyExp == null) {
            dailyExp = new UserDailyExp();
            dailyExp.setUserId(userId);
            dailyExp.setDate(today);
            dailyExp.setLoginExp(0);
            dailyExp.setPostExp(0);
            dailyExp.setCommentExp(0);
            dailyExp.setLikeExp(0);
            dailyExp.setLikedExp(0);
            userDailyExpMapper.insert(dailyExp);
        }
        return dailyExp;
    }

    private void addExpToUser(Long userId, int exp) {
        User user = userMapper.selectById(userId);
        if (user != null) {
            user.setExperience((user.getExperience() == null ? 0 : user.getExperience()) + exp);
            user.setLevel(user.getCalculatedLevel());
            userMapper.updateById(user);
        }
    }
}
