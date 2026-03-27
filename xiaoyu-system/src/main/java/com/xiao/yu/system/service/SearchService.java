package com.xiao.yu.system.service;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.content.vo.ArticleBriefVO;

/**
 * 搜索服务接口
 */
public interface SearchService {
    PageResult<ArticleBriefVO> searchArticle(String keyword, Integer page, Integer size);
}
