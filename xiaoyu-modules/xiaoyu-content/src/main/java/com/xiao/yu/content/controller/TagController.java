package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.entity.Tag;
import com.xiao.yu.content.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 标签控制器
 */
@RestController
@RequestMapping("/api/tag")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    /**
     * 获取所有标签
     */
    @GetMapping("/list")
    public Result<List<Tag>> getAllTags() {
        List<Tag> tags = tagService.list();
        return Result.success(tags);
    }

    /**
     * 获取热门标签
     */
    @GetMapping("/hot")
    public Result<List<Tag>> getHotTags(@RequestParam(defaultValue = "20") Integer limit) {
        List<Tag> tags = tagService.getHotTags(limit);
        return Result.success(tags);
    }

    /**
     * 创建标签
     */
    @PostMapping("/create")
    public Result<Tag> createTag(@RequestBody Map<String, String> request) {
        String name = request.get("name");
        if (name == null || name.trim().isEmpty()) {
            return Result.fail("标签名称不能为空");
        }
        Tag tag = tagService.createTag(name.trim());
        return Result.success(tag);
    }

    /**
     * 根据名称批量创建或获取标签
     */
    @PostMapping("/batch")
    public Result<List<Tag>> getOrCreateTags(@RequestBody Map<String, List<String>> request) {
        List<String> names = request.get("names");
        if (names == null || names.isEmpty()) {
            return Result.fail("标签名称列表不能为空");
        }
        List<Tag> tags = tagService.getOrCreateTags(names);
        return Result.success(tags);
    }
}
