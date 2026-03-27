package com.xiao.yu.admin.service;

import com.xiao.yu.content.dto.AdminAlbumSaveDTO;
import com.xiao.yu.content.service.AlbumService;
import com.xiao.yu.content.vo.AdminAlbumVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 管理端相册服务
 * 处理相册的增删改查业务逻辑
 */
@Service
@RequiredArgsConstructor
public class AdminAlbumService {

    private final AlbumService albumService;

    /**
     * 获取所有相册列表
     * @return 相册列表
     */
    public List<AdminAlbumVO> listAlbums() {
        return albumService.listAdminAlbums();
    }

    /**
     * 获取相册详情
     * @param albumId 相册ID
     * @return 相册详情
     */
    public AdminAlbumVO getAlbumDetail(Long albumId) {
        return albumService.getAdminAlbumDetail(albumId);
    }

    /**
     * 创建相册
     * @param dto 相册保存信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void createAlbum(AdminAlbumSaveDTO dto) {
        albumService.createAlbum(dto);
    }

    /**
     * 更新相册
     * @param albumId 相册ID
     * @param dto 相册保存信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateAlbum(Long albumId, AdminAlbumSaveDTO dto) {
        albumService.updateAlbum(albumId, dto);
    }

    /**
     * 删除相册
     * @param albumId 相册ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAlbum(Long albumId) {
        albumService.deleteAlbum(albumId);
    }
}