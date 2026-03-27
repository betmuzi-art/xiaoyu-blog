package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.common.utils.ArticleHtmlSanitizer;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.entity.ContentVersion;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.content.enums.VersionContentType;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.content.mapper.ContentVersionMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.content.vo.ContentVersionVO;
import com.xiao.yu.content.vo.DiffLine;
import com.xiao.yu.content.vo.VersionDiffVO;
import com.xiao.yu.content.service.ContentVersionService;
import com.xiao.yu.user.service.UserService;
import com.xiao.yu.content.util.DiffUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContentVersionServiceImpl implements ContentVersionService {

    private static final String SQL_SELECT_MESSAGE_CONTENT_BY_ID = "SELECT id, content FROM tb_message WHERE id = ?";
    private static final String SQL_SELECT_MESSAGE_AUTHOR_BY_ID = "SELECT id, user_id FROM tb_message WHERE id = ?";
    private static final String SQL_UPDATE_MESSAGE_CONTENT_BY_ID = "UPDATE tb_message SET content = ?, status = 1 WHERE id = ?";

    private final ContentVersionMapper contentVersionMapper;
    private final ArticleMapper articleMapper;
    private final JdbcTemplate jdbcTemplate;
    private final UserMapper userMapper;
    private final UserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createInitialVersion(VersionContentType contentType, Long contentId, Long editorId) {
        ContentVersion version = ContentVersion.builder()
                .contentType(contentType.name()).contentId(contentId).versionNumber(1)
                .editorId(editorId).isRollback(false).build();
        if (contentType == VersionContentType.ARTICLE) {
            Article article = articleMapper.selectById(contentId);
            if (article == null) throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
            version.setTitle(article.getTitle());
            version.setContentMd(article.getContentMd());
            version.setContentHtml(ArticleHtmlSanitizer.sanitize(article.getContentHtml()));
        } else {
            Map<String, Object> msgRow = jdbcTemplate.queryForMap(SQL_SELECT_MESSAGE_CONTENT_BY_ID, contentId);
            if (msgRow == null || msgRow.isEmpty()) throw new BusinessException(ErrorCode.MSG_NOT_FOUND);
            version.setContentMd((String) msgRow.get("content"));
        }
        contentVersionMapper.insert(version);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveVersion(VersionContentType contentType, Long contentId, Long editorId, String editReason) {
        String currentTitle = null; String currentContentMd; String currentContentHtml = null;
        if (contentType == VersionContentType.ARTICLE) {
            Article article = articleMapper.selectById(contentId);
            if (article == null) throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
            currentTitle = article.getTitle();
            currentContentMd = article.getContentMd();
            currentContentHtml = ArticleHtmlSanitizer.sanitize(article.getContentHtml());
        } else {
            Map<String, Object> msgRow = jdbcTemplate.queryForMap(SQL_SELECT_MESSAGE_CONTENT_BY_ID, contentId);
            if (msgRow == null || msgRow.isEmpty()) throw new BusinessException(ErrorCode.MSG_NOT_FOUND);
            currentContentMd = (String) msgRow.get("content");
        }
        ContentVersion latestVersion = getLatestVersion(contentType, contentId);
        if (latestVersion != null && Objects.equals(latestVersion.getContentMd(), currentContentMd)) return;
        int newVersionNumber = (latestVersion == null) ? 1 : latestVersion.getVersionNumber() + 1;
        contentVersionMapper.insert(ContentVersion.builder()
                .contentType(contentType.name()).contentId(contentId).versionNumber(newVersionNumber)
                .title(currentTitle).contentMd(currentContentMd).contentHtml(currentContentHtml)
                .editorId(editorId).editReason(editReason).isRollback(false).build());
    }

    private ContentVersion getLatestVersion(VersionContentType contentType, Long contentId) {
        return contentVersionMapper.selectOne(new LambdaQueryWrapper<ContentVersion>()
                .eq(ContentVersion::getContentType, contentType.name()).eq(ContentVersion::getContentId, contentId)
                .orderByDesc(ContentVersion::getVersionNumber).last("LIMIT 1"));
    }

    private ContentVersion getVersionByNumber(VersionContentType contentType, Long contentId, Integer versionNumber) {
        return contentVersionMapper.selectOne(new LambdaQueryWrapper<ContentVersion>()
                .eq(ContentVersion::getContentType, contentType.name()).eq(ContentVersion::getContentId, contentId)
                .eq(ContentVersion::getVersionNumber, versionNumber));
    }

    @Override
    public Page<ContentVersionVO> getVersionList(VersionContentType contentType, Long contentId, Integer page, Integer size) {
        Page<ContentVersion> result = contentVersionMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ContentVersion>().eq(ContentVersion::getContentType, contentType.name())
                        .eq(ContentVersion::getContentId, contentId).orderByDesc(ContentVersion::getVersionNumber));
        Set<Long> editorIds = result.getRecords().stream().map(ContentVersion::getEditorId).collect(Collectors.toSet());
        Map<Long, User> editorMap = editorIds.isEmpty() ? Map.of() :
                userMapper.selectBatchIds(editorIds).stream().collect(Collectors.toMap(User::getId, u -> u));
        Page<ContentVersionVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        voPage.setRecords(result.getRecords().stream().map(v -> convertToVO(v, editorMap)).toList());
        return voPage;
    }

    @Override
    public ContentVersionVO getVersion(VersionContentType contentType, Long contentId, Integer versionNumber) {
        ContentVersion version = getVersionByNumber(contentType, contentId, versionNumber);
        if (version == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "版本不存在");
        return convertToVO(version);
    }

    private ContentVersionVO convertToVO(ContentVersion version) { return convertToVO(version, null); }

    private ContentVersionVO convertToVO(ContentVersion version, Map<Long, User> editorMap) {
        ContentVersionVO vo = new ContentVersionVO();
        BeanUtils.copyProperties(version, vo);
        if (VersionContentType.ARTICLE.name().equals(version.getContentType())) {
            vo.setContentHtml(ArticleHtmlSanitizer.sanitize(version.getContentHtml()));
        }
        User editor = (editorMap != null) ? editorMap.get(version.getEditorId()) : userMapper.selectById(version.getEditorId());
        if (editor != null) { vo.setEditorNickname(editor.getNickname()); vo.setEditorAvatar(editor.getAvatarUrl()); }
        return vo;
    }

    @Override
    public VersionDiffVO diffVersions(VersionContentType contentType, Long contentId, Integer fromVersion, Integer toVersion) {
        ContentVersion from = getVersionByNumber(contentType, contentId, fromVersion);
        if (from == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "版本不存在: " + fromVersion);
        ContentVersion to = getVersionByNumber(contentType, contentId, toVersion);
        if (to == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "版本不存在: " + toVersion);
        List<DiffLine> diffLines = DiffUtil.computeDiff(from.getContentMd(), to.getContentMd());
        VersionDiffVO diffVO = new VersionDiffVO();
        diffVO.setFromVersion(fromVersion); diffVO.setToVersion(toVersion); diffVO.setDiffLines(diffLines);
        return diffVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @Caching(evict = {
            @CacheEvict(value = "article", key = "#contentId", condition = "#contentType.name() == 'ARTICLE'"),
            @CacheEvict(value = "hotArticles", allEntries = true, condition = "#contentType.name() == 'ARTICLE'"),
            @CacheEvict(value = "userStats", key = "#operatorId"),
            @CacheEvict(value = "hotMessages", allEntries = true, condition = "#contentType.name() == 'MESSAGE'")
    })
    public void rollbackToVersion(VersionContentType contentType, Long contentId, Integer targetVersion, Long operatorId, String editReason) {
        ContentVersion target = getVersionByNumber(contentType, contentId, targetVersion);
        if (target == null) throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "目标版本不存在");
        ContentVersion latestVersion = getLatestVersion(contentType, contentId);
        if (latestVersion != null && Objects.equals(latestVersion.getVersionNumber(), targetVersion))
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "已经是当前版本，无需回滚");
        checkRollbackPermission(contentType, contentId, operatorId);
        restoreContent(contentType, contentId, target);
        int newVersionNumber = (latestVersion == null) ? 1 : latestVersion.getVersionNumber() + 1;
        insertRollbackVersion(contentType, contentId, target, operatorId, editReason, targetVersion, newVersionNumber);
    }

    private void restoreContent(VersionContentType contentType, Long contentId, ContentVersion target) {
        if (contentType == VersionContentType.ARTICLE) {
            String sanitizedHtml = ArticleHtmlSanitizer.sanitize(target.getContentHtml());
            articleMapper.update(null, new LambdaUpdateWrapper<Article>().eq(Article::getId, contentId)
                    .set(Article::getTitle, target.getTitle()).set(Article::getContentMd, target.getContentMd())
                    .set(Article::getContentHtml, sanitizedHtml).set(Article::getUpdateTime, LocalDateTime.now()));
        } else {
            jdbcTemplate.update(SQL_UPDATE_MESSAGE_CONTENT_BY_ID, target.getContentMd(), contentId);
        }
    }

    private void insertRollbackVersion(VersionContentType contentType, Long contentId, ContentVersion target,
                                        Long operatorId, String editReason, Integer targetVersion, int newVersionNumber) {
        ContentVersion rollbackVersion = ContentVersion.builder()
                .contentType(contentType.name()).contentId(contentId).versionNumber(newVersionNumber)
                .title(target.getTitle()).contentMd(target.getContentMd())
                .contentHtml(ArticleHtmlSanitizer.sanitize(target.getContentHtml()))
                .editorId(operatorId).editReason(editReason).isRollback(true).rollbackFromVersion(targetVersion).build();
        try { contentVersionMapper.insert(rollbackVersion); }
        catch (DuplicateKeyException e) {
            ContentVersion retry = getLatestVersion(contentType, contentId);
            rollbackVersion.setId(null);
            rollbackVersion.setVersionNumber((retry == null ? 0 : retry.getVersionNumber()) + 1);
            contentVersionMapper.insert(rollbackVersion);
        }
    }

    private void checkRollbackPermission(VersionContentType contentType, Long contentId, Long operatorId) {
        Long authorId;
        if (contentType == VersionContentType.ARTICLE) {
            Article article = articleMapper.selectById(contentId);
            if (article == null) throw new BusinessException(ErrorCode.ARTICLE_NOT_FOUND);
            authorId = article.getAuthorId();
        } else {
            Map<String, Object> message = jdbcTemplate.queryForMap(SQL_SELECT_MESSAGE_AUTHOR_BY_ID, contentId);
            if (message == null || message.isEmpty()) throw new BusinessException(ErrorCode.MSG_NOT_FOUND);
            authorId = ((Number) message.get("user_id")).longValue();
        }
        if (Objects.equals(authorId, operatorId)) return;
        List<String> roles = userService.getUserRoles(operatorId);
        if (roles != null && roles.contains("ROLE_ADMIN")) return;
        throw new ForbiddenException("没有权限回滚该内容");
    }
}
