package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.message.entity.Comment;
import com.xiao.yu.message.entity.Message;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.message.dto.CommentDto;
import com.xiao.yu.message.mapper.CommentMapper;
import com.xiao.yu.message.mapper.MessageMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.user.service.UserLevelPrivilegeService;
import com.xiao.yu.message.service.CommentService;
import com.xiao.yu.chat.service.NotificationService;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements CommentService {

    private final UserMapper userMapper;
    private final MessageMapper messageMapper;
    private final NotificationService notificationService;
    private final SysConfigService sysConfigService;
    private final UserLevelPrivilegeService userLevelPrivilegeService;

    @Override
    public boolean postComment(CommentDto dto, Long currentUserId) {
        userLevelPrivilegeService.ensureCanPublishComment(currentUserId);

        int maxLen = Integer.parseInt(sysConfigService.getConfigValue("frontend", "maxCommentLength", "500"));
        if (dto.getContent() != null && dto.getContent().length() > maxLen)
            throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND, "评论内容不能超过" + maxLen + "字");
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String commentContent = autoReplaceSensitiveWords
                ? SensitiveWordUtil.replace(dto.getContent(), sensitiveWords, sensitiveWordsReplaceChar)
                : dto.getContent();
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(commentContent, sensitiveWords)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "评论失败：内容包含违规词汇");
        }
        String sanitizedCommentContent = HtmlUtils.sanitizePlainText(commentContent);

        Comment comment = new Comment();
        comment.setMessageId(dto.getMessageId());
        comment.setUserId(currentUserId);
        comment.setContent(sanitizedCommentContent);
        comment.setCreateTime(LocalDateTime.now());

        boolean commentAuditEnabled = "true".equals(sysConfigService.getConfigValue("frontend", "commentAudit", "false"));
        comment.setStatus(commentAuditEnabled ? 0 : 1);

        if (dto.getQuoteCommentId() != null) {
            Comment quotedComment = baseMapper.selectById(dto.getQuoteCommentId());
            if (quotedComment != null) {
                User quotedUser = userMapper.selectById(quotedComment.getUserId());
                comment.setQuoteContent(HtmlUtils.sanitizePlainText(quotedComment.getContent()));
                comment.setQuoteAuthor(quotedUser != null ? quotedUser.getNickname() : "未知用户");
            }
        }

        boolean result = save(comment);
        if (result) {
            Message message = messageMapper.selectById(dto.getMessageId());
            if (message != null) {
                notificationService.createCommentNotification(
                        dto.getMessageId(),
                        message.getUserId(),
                        currentUserId,
                        HtmlUtils.sanitizePlainText(message.getContent()),
                        sanitizedCommentContent);
            }
        }
        return result;
    }
}
