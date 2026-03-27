package com.xiao.yu.content.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.dto.AlbumAccessDTO;
import com.xiao.yu.content.service.AlbumService;
import com.xiao.yu.content.vo.AlbumDetailVO;
import com.xiao.yu.content.vo.AlbumSummaryVO;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 相册控制器
 * 提供相册浏览和访问功能
 */
@RestController
@RequestMapping("/api/albums")
@RequiredArgsConstructor
public class AlbumController extends BaseController {

    private final AlbumService albumService;

    /**
     * 获取公开相册列表
     * @return 公开相册摘要列表
     */
    @GetMapping
    public Result<List<AlbumSummaryVO>> list() {
        return Result.success(albumService.listPublicAlbums());
    }

    /**
     * 获取相册详情
     * @param id 相册ID
     * @return 相册详情
     */
    @GetMapping("/{id}")
    public Result<AlbumDetailVO> getDetail(@PathVariable Long id) {
        return Result.success(albumService.getPublicAlbumDetail(id));
    }

    /**
     * 访问受保护的相册
     * @param id 相册ID
     * @param dto 访问凭证DTO
     * @return 相册详情
     */
    @PostMapping("/{id}/access")
    public Result<AlbumDetailVO> access(@PathVariable Long id, @Valid @RequestBody AlbumAccessDTO dto) {
        return Result.success(albumService.accessAlbum(id, dto.getPassword()));
    }
}