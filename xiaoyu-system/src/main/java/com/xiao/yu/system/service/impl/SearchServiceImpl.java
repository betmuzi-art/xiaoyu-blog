package com.xiao.yu.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.user.entity.User;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.user.mapper.UserMapper;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.system.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final ArticleMapper articleMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<ArticleBriefVO> searchArticle(String keyword, Integer page, Integer size) {
        Page<Article> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            wrapper.and(w -> w.like(Article::getTitle, keyword).or().like(Article::getSummary, keyword));
        }
        wrapper.eq(Article::getStatus, 1).orderByDesc(Article::getCreateTime);
        Page<Article> result = articleMapper.selectPage(pageParam, wrapper);
        if (result.getRecords().isEmpty()) return new PageResult<>(result.getTotal(), result.getPages(), List.of());

        Map<Long, User> authorMap = userMapper.selectBatchIds(
                result.getRecords().stream().map(Article::getAuthorId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(User::getId, u -> u));

        List<ArticleBriefVO> vos = result.getRecords().stream().map(article -> {
            ArticleBriefVO vo = new ArticleBriefVO();
            vo.setId(article.getId()); vo.setTitle(highlight(article.getTitle(), keyword));
            vo.setSummary(highlight(article.getSummary(), keyword)); vo.setCover(article.getCover());
            vo.setViews(article.getViews()); vo.setLikes(article.getLikes()); vo.setComments(article.getComments());
            vo.setCreateTime(article.getCreateTime()); vo.setAuthorId(article.getAuthorId());
            User author = authorMap.get(article.getAuthorId());
            if (author != null) { vo.setAuthorName(author.getNickname()); vo.setAuthorAvatar(author.getAvatarUrl()); }
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<>(result.getTotal(), result.getPages(), vos);
    }

    private String highlight(String text, String keyword) {
        if (text == null || keyword == null || keyword.isEmpty()) return text;
        String safeText = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        String safeKeyword = keyword.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return safeText.replace(safeKeyword, "<span style='color:red'>" + safeKeyword + "</span>");
    }
}
