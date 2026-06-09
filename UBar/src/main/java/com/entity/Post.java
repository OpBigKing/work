package com.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
    @TableName("post")
    public class Post {
        @TableId(type = IdType.AUTO)
        private Long id;
        private String title;
        private String content;
        private String category;

        @TableField(typeHandler = JacksonTypeHandler.class)
        private List<String> tags;
        
        private String images;
        
        @TableField(exist = false)
        private List<String> imagesList;
        
        private Long userId;
    private String userName;
    private Integer viewCount;
        private Integer likeCount;
        private Integer commentCount;
        private Integer aiReplied;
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
