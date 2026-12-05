package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.content.dto.CommentPublishDto;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.content.entity.ArticleComment;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.content.mapper.ArticleCommentMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.content.vo.ArticleCommentVO;
import com.xiao.yu.content.service.ArticleCommentService;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.service.AiAuditGateway;
import com.xiao.yu.common.utils.HtmlUtils;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.user.service.UserLevelPrivilegeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleCommentServiceImpl extends ServiceImpl<ArticleCommentMapper, ArticleComment>
        implements ArticleCommentService {

    private final UserMapper userMapper;
    private final SysConfigService sysConfigService;
    private final UserLevelPrivilegeService userLevelPrivilegeService;

    /**
     * AI 预审网关。使用 ObjectProvider 延迟注入：未部署 ai 模块时自动为空，
     * 不影响评论发布主链路。
     */
    private final ObjectProvider<AiAuditGateway> aiAuditGatewayProvider;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publishComment(CommentPublishDto dto, Long userId) {
        userLevelPrivilegeService.ensureCanPublishComment(userId);

        int maxLen = Integer.parseInt(sysConfigService.getConfigValue("frontend", "maxCommentLength", "500"));
        if (dto.getContent() != null && dto.getContent().length() > maxLen) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "评论内容不能超过" + maxLen + "字");
        }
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

        // AI 预审：默认 advisory 模式仅记录建议，不阻断；严格模式下高风险评论直接拒绝
        applyAiAudit(sanitizedCommentContent);

        ArticleComment comment = ArticleComment.builder()
                .articleId(dto.getArticleId())
                .userId(userId)
                .parentId(dto.getParentId())
                .content(sanitizedCommentContent)
                .likes(0)
                .isDeleted(false)
                .status("true".equals(sysConfigService.getConfigValue("frontend", "commentAudit", "false")) ? 0 : 1)
                .build();
        baseMapper.insert(comment);
        return comment.getId();
    }

    @Override
    public List<ArticleCommentVO> getArticleComments(Long articleId, Long currentUserId) {
        LambdaQueryWrapper<ArticleComment> wrapper = new LambdaQueryWrapper<ArticleComment>()
                .eq(ArticleComment::getArticleId, articleId)
                .eq(ArticleComment::getIsDeleted, false)
                .and(w -> {
                    w.eq(ArticleComment::getStatus, 1);
                    if (currentUserId != null) {
                        w.or(inner -> inner.eq(ArticleComment::getStatus, 0).eq(ArticleComment::getUserId, currentUserId));
                    }
                })
                .orderByAsc(ArticleComment::getCreateTime);
        List<ArticleComment> comments = baseMapper.selectList(wrapper);
        if (comments.isEmpty()) return new ArrayList<>();

        List<Long> userIds = comments.stream().map(ArticleComment::getUserId).distinct().collect(Collectors.toList());
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        List<ArticleCommentVO> voList = comments.stream().map(comment -> {
            ArticleCommentVO vo = new ArticleCommentVO();
            BeanUtils.copyProperties(comment, vo);
            vo.setContent(HtmlUtils.sanitizePlainText(comment.getContent()));
            vo.setHasLiked(false);
            User user = userMap.get(vo.getUserId());
            if (user != null) {
                vo.setUsername(user.getUsername());
                vo.setNickname(user.getNickname());
                vo.setAvatarUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(user.getAvatarUrl()));
                vo.setAvatarColor(user.getAvatarColor());
                vo.setUserLevel(user.getLevel());
            }
            return vo;
        }).collect(Collectors.toList());

        return buildCommentTree(voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long userId) {
        ArticleComment comment = getById(commentId);
        if (comment == null) throw new BusinessException(ErrorCode.COMMENT_NOT_FOUND);
        if (!comment.getUserId().equals(userId)) throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "无权删除该评论");
        baseMapper.update(null, new LambdaUpdateWrapper<ArticleComment>()
                .eq(ArticleComment::getId, commentId).set(ArticleComment::getIsDeleted, true));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void likeComment(Long commentId, Long userId) {
        baseMapper.update(null, new LambdaUpdateWrapper<ArticleComment>()
                .eq(ArticleComment::getId, commentId).setSql("likes = likes + 1"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlikeComment(Long commentId, Long userId) {
        baseMapper.update(null, new LambdaUpdateWrapper<ArticleComment>()
                .eq(ArticleComment::getId, commentId).setSql("likes = GREATEST(0, likes - 1)"));
    }

    private List<ArticleCommentVO> buildCommentTree(List<ArticleCommentVO> comments) {
        Map<Long, ArticleCommentVO> commentMap = comments.stream().collect(Collectors.toMap(ArticleCommentVO::getId, c -> c));
        List<ArticleCommentVO> rootComments = new ArrayList<>();
        for (ArticleCommentVO comment : comments) {
            if (comment.getParentId() == null) {
                rootComments.add(comment);
            } else {
                ArticleCommentVO root = findRootComment(comment, commentMap);
                if (root != null) {
                    if (root.getReplies() == null) root.setReplies(new ArrayList<>());
                    ArticleCommentVO directParent = commentMap.get(comment.getParentId());
                    if (directParent != null && directParent.getParentId() != null) {
                        comment.setReplyToNickname(directParent.getNickname() != null ? directParent.getNickname() : directParent.getUsername());
                    }
                    root.getReplies().add(comment);
                }
            }
        }
        return rootComments;
    }

    private ArticleCommentVO findRootComment(ArticleCommentVO comment, Map<Long, ArticleCommentVO> commentMap) {
        ArticleCommentVO current = commentMap.get(comment.getParentId());
        if (current == null) return null;
        int depth = 0;
        while (current.getParentId() != null && depth < 10) {
            ArticleCommentVO parent = commentMap.get(current.getParentId());
            if (parent == null) break;
            current = parent;
            depth++;
        }
        return current.getParentId() == null ? current : null;
    }

    /**
     * 对评论内容做 AI 预审。
     *
     * <p>advisory 模式下只记录日志供后台参考，不改变用户发布结果；
     * strict 模式下命中高风险或建议拒绝时抛出业务异常拦截。
     */
    private void applyAiAudit(String content) {
        AiAuditGateway gateway = aiAuditGatewayProvider.getIfAvailable();
        if (gateway == null) {
            return;
        }
        gateway.review(content, "comment").ifPresent(verdict -> {
            if (gateway.strictModeEnabled() && (verdict.isHighRisk() || verdict.shouldReject())) {
                log.warn("[AiAudit] 评论被 AI 预审拦截: level={}, reason={}", verdict.level(), verdict.reason());
                throw new BusinessException(ErrorCode.SYS_PARAM_INVALID,
                        "评论内容未通过安全检查，请修改后重试");
            }
            if (verdict.risky()) {
                log.info("[AiAudit] 评论命中风险提示(仅记录): level={}, suggestion={}, reason={}",
                        verdict.level(), verdict.suggestion(), verdict.reason());
            }
        });
    }
}
