package com.xiao.yu.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.message.entity.Message;
import com.xiao.yu.message.dto.MessageDto;
import com.xiao.yu.message.vo.MessageVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;

public interface MessageService extends IService<Message> {
    List<MessageVO> getMessageList(String category, String keyword, Long filterUserId, Boolean onlyLiked, Long currentUserId);
    Page<MessageVO> getMessageListPage(String category, String keyword, Long filterUserId, Boolean onlyLiked, Long currentUserId, int page, int pageSize);
    MessageVO getMessageById(Long messageId, Long currentUserId);
    boolean saveMessage(MessageDto dto, Long userId);
    boolean updateMessage(Long messageId, String content, Long userId, String editReason);
    boolean deleteMessage(Long messageId, Long userId);
    boolean toggleLike(Long messageId, Long userId);
}
