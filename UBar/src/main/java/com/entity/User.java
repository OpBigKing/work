package com.entity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String email;
    private String avatar;
    private String bio;
    private Integer level;
    private Long experience;
    private String grade;
    private String gender;
    private LocalDateTime createTime;

    public Integer getCalculatedLevel() {
        if (experience == null) return 1;
        long exp = experience;
        if (exp >= 6800) return 7;
        if (exp >= 2500) return 6;
        if (exp >= 1120) return 5;
        if (exp >= 500) return 4;
        if (exp >= 100) return 3;
        if (exp >= 20) return 2;
        return 1;
    }
}