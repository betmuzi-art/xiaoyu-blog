package com.xiao.yu.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.constants.RedisKeyConstants;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.message.entity.Comment;
import com.xiao.yu.message.entity.Message;
import com.xiao.yu.message.entity.MessageLike;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.message.dto.MessageDto;
import com.xiao.yu.message.vo.CommentVO;
import com.xiao.yu.message.vo.MessageVO;
import com.xiao.yu.message.vo.QuoteVO;
import com.xiao.yu.message.mapper.CommentMapper;
import com.xiao.yu.message.mapper.MessageLikeMapper;
import com.xiao.yu.message.mapper.MessageMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.content.service.ContentVersionService;
import com.xiao.yu.message.service.MessageService;
import com.xiao.yu.chat.service.NotificationService;
import com.xiao.yu.content.enums.VersionContentType;
import com.xiao.yu.message.mapper.CategoryMapper;
import com.xiao.yu.chat.mapper.NotificationMapper;
import com.xiao.yu.message.entity.Category;
import com.xiao.yu.chat.entity.Notification;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.service.AiAuditGateway;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    private final UserMapper userMapper;
    private final CommentMapper commentMapper;
    private final MessageLikeMapper likeMapper;
    private final NotificationService notificationService;
    private final ContentVersionService contentVersionService;
    private final CategoryMapper categoryMapper;
    private final NotificationMapper notificationMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final SysConfigService sysConfigService;

    /**
     * AI 预审网关。延迟注入：未部署 ai 模块时为空，不影响留言主链路。
     */
    private final ObjectProvider<AiAuditGateway> aiAuditGatewayProvider;

    @Override
    public List<MessageVO> getMessageList(String category, String keyword, Long filterUserId, Boolean onlyLiked, Long currentUserId) {
        Long categoryId = null;
        if (category != null && !"\u5168\u90E8".equals(category)) {
            QueryWrapper<Category> catWrapper = new QueryWrapper<>();
            catWrapper.eq("name", category);
            Category cat = categoryMapper.selectOne(catWrapper);
            if (cat != null) categoryId = cat.getId();
        }
        List<Long> likedMessageIds = null;
        if (Boolean.TRUE.equals(onlyLiked) && currentUserId != null) {
            QueryWrapper<MessageLike> likeWrapper = new QueryWrapper<>();
            likeWrapper.eq("user_id", currentUserId);
            likedMessageIds = likeMapper.selectList(likeWrapper).stream().map(MessageLike::getMessageId).collect(Collectors.toList());
            if (likedMessageIds.isEmpty()) return new ArrayList<>();
        }
        List<Map<String, Object>> messageMapList = baseMapper.selectMessageWithDetails(categoryId, keyword, filterUserId, likedMessageIds, currentUserId);
        if (messageMapList.isEmpty()) return new ArrayList<>();
        return batchConvertToVO(messageMapList, currentUserId);
    }

    @Override
    public Page<MessageVO> getMessageListPage(String category, String keyword, Long filterUserId, Boolean onlyLiked, Long currentUserId, int page, int pageSize) {
        Long categoryId = null;
        if (category != null && !"\u5168\u90E8".equals(category)) {
            QueryWrapper<Category> catWrapper = new QueryWrapper<>();
            catWrapper.eq("name", category);
            Category cat = categoryMapper.selectOne(catWrapper);
            if (cat != null) categoryId = cat.getId();
        }
        List<Long> likedMessageIds = null;
        if (Boolean.TRUE.equals(onlyLiked) && currentUserId != null) {
            QueryWrapper<MessageLike> likeWrapper = new QueryWrapper<>();
            likeWrapper.eq("user_id", currentUserId);
            likedMessageIds = likeMapper.selectList(likeWrapper).stream().map(MessageLike::getMessageId).collect(Collectors.toList());
            if (likedMessageIds.isEmpty()) {
                Page<MessageVO> emptyPage = new Page<>(page, pageSize, 0);
                emptyPage.setRecords(new ArrayList<>());
                return emptyPage;
            }
        }
        Page<Map<String, Object>> mapPage = new Page<>(page, pageSize);
        Page<Map<String, Object>> result = baseMapper.selectMessageWithDetailsPage(mapPage, categoryId, keyword, filterUserId, likedMessageIds, currentUserId);
        if (result.getRecords().isEmpty()) {
            Page<MessageVO> emptyPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
            emptyPage.setRecords(new ArrayList<>());
            return emptyPage;
        }
        List<MessageVO> voList = batchConvertToVO(result.getRecords(), currentUserId);
        Page<MessageVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public MessageVO getMessageById(Long messageId, Long currentUserId) {
        Message message = baseMapper.selectById(messageId);
        if (message == null) return null;
        incrementViewCountAsync(messageId);
        return convertToVO(message, currentUserId);
    }

    private void incrementViewCountAsync(Long messageId) {
        try {
            String key = RedisKeyConstants.MESSAGE_VIEWS + messageId;
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1) redisTemplate.expire(key, 7, java.util.concurrent.TimeUnit.DAYS);
        } catch (Exception e) { log.error("[MessageService] 增加浏览量失败: messageId={}", messageId, e); }
    }

    private Integer getActualViewCount(Long messageId, Integer dbViews) {
        try {
            String key = RedisKeyConstants.MESSAGE_VIEWS + messageId;
            Object redisIncrement = redisTemplate.opsForValue().get(key);
            int baseViews = dbViews != null ? dbViews : 0;
            if (redisIncrement != null) return baseViews + Integer.parseInt(redisIncrement.toString());
            return baseViews;
        } catch (Exception e) { return dbViews != null ? dbViews : 0; }
    }

    private List<MessageVO> batchConvertToVO(List<Map<String, Object>> messageMapList, Long currentUserId) {
        List<Long> messageIds = messageMapList.stream().map(map -> ((Number) map.get("id")).longValue()).collect(Collectors.toList());
        QueryWrapper<Comment> commentWrapper = new QueryWrapper<>();
        commentWrapper.in("message_id", messageIds).and(w -> { w.eq("status", 1); if (currentUserId != null) w.or(inner -> inner.eq("status", 0).eq("user_id", currentUserId)); }).orderByDesc("create_time");
        List<Comment> allComments = commentMapper.selectList(commentWrapper);
        Map<Long, List<Comment>> commentsByMessageId = allComments.stream().collect(Collectors.groupingBy(Comment::getMessageId));
        QueryWrapper<MessageLike> likeWrapper = new QueryWrapper<>();
        likeWrapper.in("message_id", messageIds);
        List<MessageLike> allLikes = likeMapper.selectList(likeWrapper);
        Map<Long, List<MessageLike>> likesByMessageId = allLikes.stream().collect(Collectors.groupingBy(MessageLike::getMessageId));
        List<Long> allUserIds = new ArrayList<>();
        allComments.forEach(c -> allUserIds.add(c.getUserId()));
        allLikes.forEach(l -> allUserIds.add(l.getUserId()));
        Map<Long, User> userMap = new java.util.HashMap<>();
        if (!allUserIds.isEmpty()) {
            List<Long> distinctUserIds = allUserIds.stream().distinct().collect(Collectors.toList());
            QueryWrapper<User> userWrapper = new QueryWrapper<>();
            userWrapper.in("id", distinctUserIds);
            List<User> users = userMapper.selectList(userWrapper);
            userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));
        }
        final Map<Long, User> finalUserMap = userMap;
        return messageMapList.stream().map(map -> {
            MessageVO vo = new MessageVO();
            Long messageId = ((Number) map.get("id")).longValue();
            vo.setId(messageId);
            vo.setContent(HtmlUtils.sanitizePlainText((String) map.get("content")));
            vo.setColor((String) map.get("color"));
            Object viewsObj = map.get("views");
            vo.setViews(viewsObj != null ? ((Number) viewsObj).intValue() : 0);
            Object statusObj = map.get("status");
            vo.setStatus(statusObj != null ? ((Number) statusObj).intValue() : 1);
            Object createTimeObj = map.get("create_time");
            if (createTimeObj != null) vo.setTimestamp(((LocalDateTime) createTimeObj).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            Object userIdObj = map.get("user_id");
            if (userIdObj != null) vo.setUserId(((Number) userIdObj).longValue());
            vo.setAuthor((String) map.get("author_nickname"));
            vo.setAuthorColor((String) map.get("author_color"));
            vo.setAuthorAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl((String) map.get("author_avatar_url")));
            String categoryName = (String) map.get("category_name");
            vo.setCategory(categoryName != null ? categoryName : "未分类");
            List<MessageLike> likes = likesByMessageId.getOrDefault(messageId, new ArrayList<>());
            vo.setLikes(likes.size());
            List<String> likedByNicknames = new ArrayList<>();
            boolean isLikedByMe = false;
            for (MessageLike like : likes) {
                User u = finalUserMap.get(like.getUserId());
                if (u != null) { likedByNicknames.add(u.getNickname()); if (currentUserId != null && u.getId().equals(currentUserId)) isLikedByMe = true; }
            }
            vo.setLikedBy(likedByNicknames);
            vo.setLikedByCurrentUser(isLikedByMe);
            List<Comment> comments = commentsByMessageId.getOrDefault(messageId, new ArrayList<>());
            vo.setComments(comments.stream().map(comment -> convertCommentToVO(comment, finalUserMap)).collect(Collectors.toList()));
            return vo;
        }).collect(Collectors.toList());
    }

    private MessageVO convertToVO(Message msg, Long currentUserId) {
        MessageVO vo = new MessageVO();
        BeanUtils.copyProperties(msg, vo);
        vo.setContent(HtmlUtils.sanitizePlainText(msg.getContent()));
        if (msg.getCreateTime() != null) vo.setTimestamp(msg.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        vo.setViews(getActualViewCount(msg.getId(), msg.getViews()));
        vo.setStatus(msg.getStatus() != null ? msg.getStatus() : 1);
        User author = userMapper.selectById(msg.getUserId());
        vo.setUserId(msg.getUserId());
        vo.setAuthor(author != null ? author.getNickname() : "未知用户");
        vo.setAuthorColor(author != null ? author.getAvatarColor() : "bg-gray-500");
        vo.setAuthorAvatarUrl(author != null ? SafeUrlUtils.normalizeHttpOrRelativeUrl(author.getAvatarUrl()) : null);
        if (msg.getCategoryId() != null) { Category category = categoryMapper.selectById(msg.getCategoryId()); vo.setCategory(category != null ? category.getName() : "未分类"); } else { vo.setCategory("未分类"); }
        QueryWrapper<MessageLike> likeWrapper = new QueryWrapper<>();
        likeWrapper.eq("message_id", msg.getId());
        List<MessageLike> likes = likeMapper.selectList(likeWrapper);
        vo.setLikes(likes.size());
        List<String> likedByNicknames = new ArrayList<>();
        boolean isLikedByMe = false;
        if (!likes.isEmpty()) {
            List<Long> likeUserIds = likes.stream().map(MessageLike::getUserId).distinct().collect(Collectors.toList());
            Map<Long, User> likeUserMap = userMapper.selectBatchIds(likeUserIds).stream().collect(Collectors.toMap(User::getId, u -> u));
            for (MessageLike like : likes) { User u = likeUserMap.get(like.getUserId()); if (u != null) { likedByNicknames.add(u.getNickname()); if (currentUserId != null && u.getId().equals(currentUserId)) isLikedByMe = true; } }
        }
        vo.setLikedBy(likedByNicknames);
        vo.setLikedByCurrentUser(isLikedByMe);
        List<Comment> comments = commentMapper.selectCommentsByMsgIdWithPending(msg.getId(), currentUserId);
        if (!comments.isEmpty()) {
            List<Long> commentUserIds = comments.stream().map(Comment::getUserId).distinct().collect(Collectors.toList());
            Map<Long, User> commentUserMap = userMapper.selectBatchIds(commentUserIds).stream().collect(Collectors.toMap(User::getId, u -> u));
            vo.setComments(comments.stream().map(comment -> convertCommentToVO(comment, commentUserMap)).collect(Collectors.toList()));
        } else { vo.setComments(new ArrayList<>()); }
        return vo;
    }

    private CommentVO convertCommentToVO(Comment comment, Map<Long, User> userMap) {
        CommentVO cvo = new CommentVO();
        BeanUtils.copyProperties(comment, cvo);
        cvo.setContent(HtmlUtils.sanitizePlainText(comment.getContent()));
        User user = userMap.get(comment.getUserId());
        cvo.setUserId(comment.getUserId());
        cvo.setAuthor(user != null ? user.getNickname() : "未知用户");
        cvo.setAuthorColor(user != null ? user.getAvatarColor() : "bg-gray-500");
        cvo.setAuthorAvatarUrl(user != null ? SafeUrlUtils.normalizeHttpOrRelativeUrl(user.getAvatarUrl()) : null);
        if (comment.getCreateTime() != null) cvo.setTimestamp(comment.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        if (comment.getQuoteContent() != null) {
            QuoteVO quote = new QuoteVO();
            quote.setAuthor(comment.getQuoteAuthor());
            quote.setContent(HtmlUtils.sanitizePlainText(comment.getQuoteContent()));
            cvo.setQuote(quote);
        }
        return cvo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean saveMessage(MessageDto dto, Long userId) {
        int maxLen = Integer.parseInt(sysConfigService.getConfigValue("frontend", "maxMessageLength", "1000"));
        if (dto.getContent() != null && dto.getContent().length() > maxLen) throw new BusinessException(ErrorCode.MESSAGE_CONTENT_TOO_LONG, "留言内容不能超过 " + maxLen + " 个字符");
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String messageContent = autoReplaceSensitiveWords
                ? SensitiveWordUtil.replace(dto.getContent(), sensitiveWords, sensitiveWordsReplaceChar)
                : dto.getContent();
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(messageContent, sensitiveWords)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "留言失败：内容包含违规词汇");
        }

        String sanitizedContent = HtmlUtils.sanitizePlainText(messageContent);

        applyAiAudit(sanitizedContent);

        Message message = new Message();
        message.setUserId(userId);
        message.setContent(sanitizedContent);
        message.setCategoryId(dto.getCategoryId());
        message.setColor(dto.getColor());
        boolean messageAuditEnabled = "true".equals(sysConfigService.getConfigValue("frontend", "messageAudit", "false"));
        message.setStatus(messageAuditEnabled ? 0 : 1);
        boolean saved = save(message);
        if (saved) contentVersionService.createInitialVersion(VersionContentType.MESSAGE, message.getId(), userId);
        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMessage(Long messageId, String content, Long userId, String editReason) {
        Message message = getById(messageId);
        if (message == null) throw new BusinessException(ErrorCode.MSG_NOT_FOUND);
        int maxLen = Integer.parseInt(sysConfigService.getConfigValue("frontend", "maxMessageLength", "1000"));
        if (content != null && content.length() > maxLen) throw new BusinessException(ErrorCode.MESSAGE_CONTENT_TOO_LONG, "留言内容不能超过 " + maxLen + " 个字符");
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String nextContent = autoReplaceSensitiveWords
                ? SensitiveWordUtil.replace(content, sensitiveWords, sensitiveWordsReplaceChar)
                : content;
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(nextContent, sensitiveWords)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "留言更新失败：内容包含违规词汇");
        }

        String sanitizedContent = HtmlUtils.sanitizePlainText(nextContent);
        message.setContent(sanitizedContent);

        applyAiAudit(sanitizedContent);

        boolean updated = updateById(message);
        if (updated) contentVersionService.saveVersion(VersionContentType.MESSAGE, messageId, userId, editReason);
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteMessage(Long messageId, Long userId) {
        Message message = getById(messageId);
        if (message == null) return false;
        boolean hasPermission = message.getUserId().equals(userId);
        if (!hasPermission) { try { hasPermission = cn.dev33.satoken.stp.StpUtil.hasRole("ROLE_ADMIN"); } catch (Exception e) { log.error("检查管理员角色失败", e); } }
        if (!hasPermission) return false;
        try {
            commentMapper.delete(new QueryWrapper<Comment>().eq("message_id", messageId));
            likeMapper.delete(new QueryWrapper<MessageLike>().eq("message_id", messageId));
            notificationMapper.delete(new QueryWrapper<Notification>().eq("message_id", messageId));
            return removeById(messageId);
        } catch (Exception e) { throw new BusinessException(ErrorCode.SYS_INTERNAL_ERROR, "删除留言失败: " + e.getMessage(), e); }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(Long messageId, Long userId) {
        QueryWrapper<MessageLike> wrapper = new QueryWrapper<>();
        wrapper.eq("message_id", messageId).eq("user_id", userId);
        Message message = getById(messageId);
        if (message == null) return false;
        if (likeMapper.exists(wrapper)) { likeMapper.delete(wrapper); return false; }
        else {
            MessageLike like = new MessageLike();
            like.setMessageId(messageId);
            like.setUserId(userId);
            likeMapper.insert(like);
            notificationService.createLikeNotification(
                    messageId,
                    message.getUserId(),
                    userId,
                    HtmlUtils.sanitizePlainText(message.getContent()));
            return true;
        }
    }

    /**
     * 对留言内容做 AI 预审。
     *
     * <p>advisory 模式只记录风险日志；strict 模式下高风险内容直接拦截。
     */
    private void applyAiAudit(String content) {
        AiAuditGateway gateway = aiAuditGatewayProvider.getIfAvailable();
        if (gateway == null) {
            return;
        }
        gateway.review(content, "message").ifPresent(verdict -> {
            if (gateway.strictModeEnabled() && (verdict.isHighRisk() || verdict.shouldReject())) {
                log.warn("[AiAudit] 留言被 AI 预审拦截: level={}, reason={}", verdict.level(), verdict.reason());
                throw new BusinessException(ErrorCode.SYS_PARAM_INVALID,
                        "留言内容未通过安全检查，请修改后重试");
            }
            if (verdict.risky()) {
                log.info("[AiAudit] 留言命中风险提示(仅记录): level={}, suggestion={}, reason={}",
                        verdict.level(), verdict.suggestion(), verdict.reason());
            }
        });
    }
}
