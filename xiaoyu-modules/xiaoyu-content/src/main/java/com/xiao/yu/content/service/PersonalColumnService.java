package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.content.entity.PersonalColumn;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.content.vo.PersonalColumnVO;

import java.util.List;

/**
 * 个人专栏服务接口
 */
public interface PersonalColumnService extends IService<PersonalColumn> {

    Long createColumn(String name, String description, String cover, Boolean isPublic, Long userId);
    void addArticleToColumn(Long columnId, Long articleId, Long userId);
    List<PersonalColumnVO> getUserColumns(Long userId, Long currentUserId);
    PersonalColumnVO getColumnDetail(Long columnId, Long currentUserId);
    List<ArticleBriefVO> getColumnArticles(Long columnId);
    void removeArticleFromColumn(Long columnId, Long articleId, Long userId);
    void updateColumn(Long columnId, String name, String description, String cover, Boolean isPublic, Long userId);
    void deleteColumn(Long columnId, Long userId);
    List<PersonalColumnVO> getHotColumns(Integer limit, Long currentUserId);
    void subscribe(Long columnId, Long userId);
    void unsubscribe(Long columnId, Long userId);
    boolean isSubscribed(Long columnId, Long userId);
    int getSubscriberCount(Long columnId);
    List<PersonalColumnVO> getSubscribedColumns(Long userId);
}
