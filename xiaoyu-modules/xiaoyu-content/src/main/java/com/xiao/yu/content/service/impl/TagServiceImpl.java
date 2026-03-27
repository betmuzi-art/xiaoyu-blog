package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.content.entity.Tag;
import com.xiao.yu.content.mapper.TagMapper;
import com.xiao.yu.content.service.TagService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    private final SysConfigService sysConfigService;

    @Override
    public List<Tag> getHotTags(Integer limit) {
        return baseMapper.selectList(
                new LambdaQueryWrapper<Tag>()
                        .orderByDesc(Tag::getArticleCount)
                        .last("LIMIT " + limit));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Tag createTag(String name) {
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String tagName = autoReplaceSensitiveWords ? SensitiveWordUtil.replace(name, sensitiveWords, sensitiveWordsReplaceChar) : name;
        if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(tagName, sensitiveWords)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "标签名称包含违规词汇");
        }
        Tag existingTag = baseMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, tagName));
        if (existingTag != null) return existingTag;
        Tag tag = Tag.builder().name(tagName).articleCount(0).build();
        baseMapper.insert(tag);
        return tag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Tag> getOrCreateTags(List<String> names) {
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        List<Tag> tags = new ArrayList<>();
        for (String name : names) {
            if (name == null || name.trim().isEmpty()) continue;
            String trimmedName = name.trim();
            if (autoReplaceSensitiveWords) {
                trimmedName = SensitiveWordUtil.replace(trimmedName, sensitiveWords, sensitiveWordsReplaceChar);
            }
            if (!autoReplaceSensitiveWords && SensitiveWordUtil.contains(trimmedName, sensitiveWords)) {
                throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "标签名称包含违规词汇");
            }
            Tag existingTag = baseMapper.selectOne(new LambdaQueryWrapper<Tag>().eq(Tag::getName, trimmedName));
            if (existingTag != null) {
                tags.add(existingTag);
            } else {
                Tag newTag = Tag.builder().name(trimmedName).articleCount(0).build();
                baseMapper.insert(newTag);
                tags.add(newTag);
            }
        }
        return tags;
    }
}
