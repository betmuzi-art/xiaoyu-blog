package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.content.dto.ArticlePublishDto;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.content.vo.ArticleDetailVO;

import java.util.List;

/**
 * 文章服务接口
 */
public interface ArticleService extends IService<Article> {

    /**
     * 发布/更新文章
     * 
     * @param dto    发布参数 (Markdown + HTML)
     * @param userId 作者ID
     * @return 文章ID
     */
    Long publishArticle(ArticlePublishDto dto, Long userId);

    /**
     * 获取文章详情
     * 
     * @param id            文章ID
     * @param currentUserId 当前登录用户ID (可为null)
     * @return 文章详情VO
     */
    ArticleDetailVO getArticleDetail(Long id, Long currentUserId);

    /**
     * 分页查询文章列表
     * 
     * @param page       页码
     * @param size       每页数量
     * @param categoryId 分类ID（可选）
     * @param keyword    搜索关键词（可选）
     * @param sortBy     排序方式：latest-最新, hot-最热, views-浏览量
     * @param tagName    标签名称（可选）
     * @return 文章列表
     */
    Page<ArticleBriefVO> getArticleList(Integer page, Integer size, Long categoryId, String keyword, String sortBy, Long currentUserId, String tagName);

    /**
     * 获取精选文章
     * 
     * @param limit 数量限制
     * @return 精选文章列表
     */
    List<ArticleBriefVO> getFeaturedArticles(Integer limit);

    /**
     * 点赞文章
     * 
     * @param articleId 文章ID
     * @param userId    用户ID
     */
    void likeArticle(Long articleId, Long userId);

    /**
     * 取消点赞
     * 
     * @param articleId 文章ID
     * @param userId    用户ID
     */
    void unlikeArticle(Long articleId, Long userId);

    /**
     * 收藏文章
     * 
     * @param articleId 文章ID
     * @param userId    用户ID
     */
    void collectArticle(Long articleId, Long userId);

    /**
     * 取消收藏
     * 
     * @param articleId 文章ID
     * @param userId    用户ID
     */
    void uncollectArticle(Long articleId, Long userId);

    /**
     * 删除文章（软删除）
     * 
     * @param articleId 文章ID
     * @param userId    用户ID
     */
    void deleteArticle(Long articleId, Long userId);

    /**
     * Author self-service toggle article top flag.
     *
     * @param articleId article id
     * @param userId    current user id
     * @param top       target top flag
     */
    void setArticleTopByAuthor(Long articleId, Long userId, Boolean top);

    /**
     * Author self-service toggle article featured flag.
     *
     * @param articleId article id
     * @param userId    current user id
     * @param featured  target featured flag
     */
    void setArticleFeaturedByAuthor(Long articleId, Long userId, Boolean featured);

    /**
     * 获取指定用户的文章列表
     * 
     * @param authorId 作者ID
     * @param page     页码
     * @param size     每页数量
     * @return 文章列表
     */
    Page<ArticleBriefVO> getUserArticles(Long authorId, Integer page, Integer size);
}
