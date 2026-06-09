package com.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long postId;
    private Long userId;
    private String content;
    private String image;
    private Long parentId;
    private String userName;
    private Integer likeCount;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private Author author;

    @Data
    public static class Author {
        private Long id;
        private String username;
        private String avatar;
        private Integer level;
    }

}
