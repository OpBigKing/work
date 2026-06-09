package com.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("user_daily_exp")
public class UserDailyExp {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private LocalDate date;
    private Integer loginExp;
    private Integer postExp;
    private Integer commentExp;
    private Integer likeExp;
    private Integer likedExp;
}
