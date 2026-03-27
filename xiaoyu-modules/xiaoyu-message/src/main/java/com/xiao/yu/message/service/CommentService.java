package com.xiao.yu.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.message.entity.Comment;
import com.xiao.yu.message.dto.CommentDto;

public interface CommentService extends IService<Comment> {
    boolean postComment(CommentDto dto, Long currentUserId);
}
