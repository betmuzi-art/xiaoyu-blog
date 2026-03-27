package com.xiao.yu.system.controller;

import com.xiao.yu.common.result.PageResult;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.vo.ArticleBriefVO;
import com.xiao.yu.system.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 搜索控制器
 */
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    /**
     * 搜索文章
     */
    @GetMapping("/article")
    public Result<PageResult<ArticleBriefVO>> search(@RequestParam String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        PageResult<ArticleBriefVO> result = searchService.searchArticle(keyword, page, size);
        return Result.success(result);
    }
}
