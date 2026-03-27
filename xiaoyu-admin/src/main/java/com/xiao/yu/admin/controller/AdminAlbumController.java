package com.xiao.yu.admin.controller;

import com.xiao.yu.admin.service.AdminAlbumService;
import com.xiao.yu.common.result.Result;
import com.xiao.yu.content.dto.AdminAlbumSaveDTO;
import com.xiao.yu.content.vo.AdminAlbumVO;
import com.xiao.yu.framework.web.BaseController;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端相册管理控制器
 * 提供相册的增删改查功能
 */
@RestController
@RequestMapping("/api/admin/albums")
@RequiredArgsConstructor
public class AdminAlbumController extends BaseController {

    private final AdminAlbumService adminAlbumService;

    /**
     * 获取相册列表
     * @return 相册列表
     */
    @GetMapping
    public Result<List<AdminAlbumVO>> list() {
        return Result.success(adminAlbumService.listAlbums());
    }

    /**
     * 获取相册详情
     * @param id 相册ID
     * @return 相册详情
     */
    @GetMapping("/{id}")
    public Result<AdminAlbumVO> detail(@PathVariable Long id) {
        return Result.success(adminAlbumService.getAlbumDetail(id));
    }

    /**
     * 创建相册
     * @param dto 相册保存信息
     * @return 创建结果
     */
    @PostMapping
    public Result<Void> create(@Valid @RequestBody AdminAlbumSaveDTO dto) {
        adminAlbumService.createAlbum(dto);
        return Result.success(null);
    }

    /**
     * 更新相册
     * @param id 相册ID
     * @param dto 相册保存信息
     * @return 更新结果
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AdminAlbumSaveDTO dto) {
        adminAlbumService.updateAlbum(id, dto);
        return Result.success(null);
    }

    /**
     * 删除相册
     * @param id 相册ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        adminAlbumService.deleteAlbum(id);
        return Result.success(null);
    }
}