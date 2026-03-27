package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xiao.yu.content.dto.AdminAlbumSaveDTO;
import com.xiao.yu.content.entity.Album;
import com.xiao.yu.content.vo.AdminAlbumVO;
import com.xiao.yu.content.vo.AlbumDetailVO;
import com.xiao.yu.content.vo.AlbumSummaryVO;

import java.util.List;

public interface AlbumService extends IService<Album> {

    List<AlbumSummaryVO> listPublicAlbums();

    AlbumDetailVO getPublicAlbumDetail(Long albumId);

    AlbumDetailVO accessAlbum(Long albumId, String password);

    List<AdminAlbumVO> listAdminAlbums();

    AdminAlbumVO getAdminAlbumDetail(Long albumId);

    void createAlbum(AdminAlbumSaveDTO dto);

    void updateAlbum(Long albumId, AdminAlbumSaveDTO dto);

    void deleteAlbum(Long albumId);
}
