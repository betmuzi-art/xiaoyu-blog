package com.xiao.yu.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.admin.dto.response.PendingContentVO;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.service.ArticleService;
import com.xiao.yu.message.entity.Message;
import com.xiao.yu.message.service.MessageService;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端内容审核服务
 * 处理文章和留言的审核业务逻辑
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminContentAuditService {

    private static final String TYPE_ARTICLE = "article";
    private static final String TYPE_MESSAGE = "message";

    private final ArticleService articleService;
    private final MessageService messageService;
    private final UserService userService;

    /**
     * 查询待审核内容（文章/留言）
     * @param type 内容类型
     * @param page 页码
     * @param pageSize 每页大小
     * @return 待审核内容分页结果
     */
    public PageResult<PendingContentVO> getPendingContent(String type, Integer page, Integer pageSize) {
        if (!TYPE_ARTICLE.equals(type) && !TYPE_MESSAGE.equals(type)) {
            throw new BusinessException("无效的内容类型");
        }

        if (TYPE_ARTICLE.equals(type)) {
            Page<Article> pageParam = new Page<>(page, pageSize);
            Page<Article> data = articleService.page(pageParam,
                    new LambdaQueryWrapper<Article>()
                            .eq(Article::getStatus, 0)
                            .orderByDesc(Article::getCreateTime));

            Map<Long, String> nicknameMap = getUserNicknameMap(
                    data.getRecords().stream().map(Article::getAuthorId).collect(Collectors.toSet()));

            List<PendingContentVO> records = data.getRecords().stream().map(article -> {
                PendingContentVO vo = new PendingContentVO();
                vo.setId(article.getId());
                vo.setContentType(TYPE_ARTICLE);
                vo.setTitle(article.getTitle());
                vo.setSummary(article.getSummary());
                vo.setAuthorId(article.getAuthorId());
                vo.setCategoryId(article.getCategoryId());
                vo.setCreateTime(article.getCreateTime());
                vo.setAuthorName(nicknameMap.getOrDefault(article.getAuthorId(), "未知用户"));
                return vo;
            }).toList();

            return PageResult.of(
                    records,
                    data.getTotal(),
                    data.getCurrent(),
                    data.getSize(),
                    data.getPages(),
                    data.hasPrevious(),
                    data.hasNext());
        }

        Page<Message> pageParam = new Page<>(page, pageSize);
        Page<Message> data = messageService.page(pageParam,
                new LambdaQueryWrapper<Message>()
                        .eq(Message::getStatus, 0)
                        .orderByDesc(Message::getCreateTime));

        Map<Long, String> nicknameMap = getUserNicknameMap(
                data.getRecords().stream().map(Message::getUserId).collect(Collectors.toSet()));

        List<PendingContentVO> records = data.getRecords().stream().map(msg -> {
            PendingContentVO vo = new PendingContentVO();
            vo.setId(msg.getId());
            vo.setContentType(TYPE_MESSAGE);
            vo.setContent(msg.getContent());
            vo.setUserId(msg.getUserId());
            vo.setCreateTime(msg.getCreateTime());
            vo.setAuthorName(nicknameMap.getOrDefault(msg.getUserId(), "未知用户"));
            return vo;
        }).toList();

        return PageResult.of(
                records,
                data.getTotal(),
                data.getCurrent(),
                data.getSize(),
                data.getPages(),
                data.hasPrevious(),
                data.hasNext());
    }

    /**
     * 审核单条内容
     * 说明：留言在拒绝（status=2）时采用物理删除
     * @param type 内容类型
     * @param id 内容ID
     * @param status 审核状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void auditContent(String type, Long id, Integer status) {
        if (status != 1 && status != 2) {
            throw new BusinessException("无效的审核状态");
        }
        if (!TYPE_ARTICLE.equals(type) && !TYPE_MESSAGE.equals(type)) {
            throw new BusinessException("无效的内容类型");
        }

        if (TYPE_ARTICLE.equals(type)) {
            Article article = articleService.getById(id);
            if (article == null) {
                throw new BusinessException("文章不存在");
            }
            if (article.getStatus() != 0) {
                throw new BusinessException("文章已审核，不能重复操作");
            }
            article.setStatus(status);
            articleService.updateById(article);
            return;
        }

        Message message = messageService.getById(id);
        if (message == null) {
            throw new BusinessException("留言不存在");
        }
        if (message.getStatus() != 0) {
            throw new BusinessException("留言已审核，不能重复操作");
        }
        if (status == 2) {
            messageService.removeById(id);
        } else {
            message.setStatus(status);
            messageService.updateById(message);
        }
    }

    /**
     * 批量审核内容
     * 说明：留言在拒绝（status=2）时采用批量删除
     * @param type 内容类型
     * @param ids 内容ID列表
     * @param status 审核状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchAuditContent(String type, List<Long> ids, Integer status) {
        if (ids == null || ids.isEmpty() || status == null) {
            throw new BusinessException("参数不完整");
        }
        if (!TYPE_ARTICLE.equals(type) && !TYPE_MESSAGE.equals(type)) {
            throw new BusinessException("无效的内容类型");
        }

        if (TYPE_ARTICLE.equals(type)) {
            // 检查所有文章是否都是待审核状态
            List<Article> articles = articleService.listByIds(ids);
            for (Article article : articles) {
                if (article.getStatus() != 0) {
                    throw new BusinessException("存在已审核的文章，不能重复操作");
                }
            }
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(Article::getId, ids)
                    .set(Article::getStatus, status);
            articleService.update(updateWrapper);
            return;
        }

        // 检查所有留言是否都是待审核状态
        List<Message> messages = messageService.listByIds(ids);
        for (Message message : messages) {
            if (message.getStatus() != 0) {
                throw new BusinessException("存在已审核的留言，不能重复操作");
            }
        }
        if (status == 2) {
            messageService.removeByIds(ids);
        } else {
            LambdaUpdateWrapper<Message> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.in(Message::getId, ids)
                    .set(Message::getStatus, status);
            messageService.update(updateWrapper);
        }
    }

    /**
     * 批量获取用户昵称映射，避免审核列表中的 N+1 查询
     * @param userIds 用户ID集合
     * @return 用户昵称映射
     */
    private Map<Long, String> getUserNicknameMap(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(userIds).stream().collect(Collectors.toMap(
                User::getId,
                user -> user.getNickname() != null ? user.getNickname() : user.getUsername(),
                (a, b) -> a
        ));
    }
}
