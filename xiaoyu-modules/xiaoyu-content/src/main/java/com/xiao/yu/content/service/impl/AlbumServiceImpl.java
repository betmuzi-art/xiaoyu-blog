package com.xiao.yu.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import com.xiao.yu.common.service.SysConfigService;
import com.xiao.yu.common.utils.SafeUrlUtils;
import com.xiao.yu.common.utils.SensitiveWordUtil;
import com.xiao.yu.content.dto.AdminAlbumPhotoDTO;
import com.xiao.yu.content.dto.AdminAlbumSaveDTO;
import com.xiao.yu.content.entity.Album;
import com.xiao.yu.content.entity.AlbumPhoto;
import com.xiao.yu.content.mapper.AlbumMapper;
import com.xiao.yu.content.mapper.AlbumPhotoMapper;
import com.xiao.yu.content.service.AlbumService;
import com.xiao.yu.content.support.AlbumTableInitializer;
import com.xiao.yu.content.vo.AdminAlbumVO;
import com.xiao.yu.content.vo.AlbumDetailVO;
import com.xiao.yu.content.vo.AlbumPhotoVO;
import com.xiao.yu.content.vo.AlbumSummaryVO;
import com.xiao.yu.user.service.PublicMediaProxyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlbumServiceImpl extends ServiceImpl<AlbumMapper, Album> implements AlbumService {

    private final AlbumPhotoMapper albumPhotoMapper;
    private final PasswordEncoder passwordEncoder;
    private final AlbumTableInitializer albumTableInitializer;
    private final SysConfigService sysConfigService;
    private final PublicMediaProxyService publicMediaProxyService;

    @Override
    public List<AlbumSummaryVO> listPublicAlbums() {
        ensureTableReady();
        List<Album> albums = list(new LambdaQueryWrapper<Album>()
                .eq(Album::getIsPublic, true)
                .orderByAsc(Album::getSortOrder)
                .orderByDesc(Album::getCreateTime)
                .orderByDesc(Album::getId));
        Map<Long, List<AlbumPhoto>> photoMap = getPhotoMap(albums.stream().map(Album::getId).collect(Collectors.toSet()));
        return albums.stream().map(album -> buildSummary(album, photoMap.get(album.getId()))).toList();
    }

    @Override
    public AlbumDetailVO getPublicAlbumDetail(Long albumId) {
        ensureTableReady();
        Album album = getPublicAlbumOrThrow(albumId);
        if (Boolean.TRUE.equals(album.getPasswordProtected()) && StringUtils.hasText(album.getPasswordHash())) {
            throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "该相册已加密，请输入访问密码");
        }
        return buildDetail(album, getAlbumPhotos(albumId));
    }

    @Override
    public AlbumDetailVO accessAlbum(Long albumId, String password) {
        ensureTableReady();
        Album album = getPublicAlbumOrThrow(albumId);
        if (Boolean.TRUE.equals(album.getPasswordProtected()) && StringUtils.hasText(album.getPasswordHash())) {
            if (!StringUtils.hasText(password) || !passwordEncoder.matches(password.trim(), album.getPasswordHash())) {
                throw new BusinessException(ErrorCode.SYS_FORBIDDEN, "相册访问密码错误");
            }
        }
        return buildDetail(album, getAlbumPhotos(albumId));
    }

    @Override
    public List<AdminAlbumVO> listAdminAlbums() {
        ensureTableReady();
        List<Album> albums = list(new LambdaQueryWrapper<Album>()
                .orderByAsc(Album::getSortOrder)
                .orderByDesc(Album::getCreateTime)
                .orderByDesc(Album::getId));
        Map<Long, List<AlbumPhoto>> photoMap = getPhotoMap(albums.stream().map(Album::getId).collect(Collectors.toSet()));
        return albums.stream().map(album -> buildAdminVO(album, photoMap.get(album.getId()), false)).toList();
    }

    @Override
    public AdminAlbumVO getAdminAlbumDetail(Long albumId) {
        ensureTableReady();
        Album album = getById(albumId);
        if (album == null) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册不存在");
        }
        return buildAdminVO(album, getAlbumPhotos(albumId), true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createAlbum(AdminAlbumSaveDTO dto) {
        ensureTableReady();
        Album album = new Album();
        applyAlbumFields(album, dto, true);
        save(album);
        replaceAlbumPhotos(album.getId(), dto.getPhotos());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAlbum(Long albumId, AdminAlbumSaveDTO dto) {
        ensureTableReady();
        Album album = getById(albumId);
        if (album == null) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册不存在");
        }
        applyAlbumFields(album, dto, false);
        updateById(album);
        replaceAlbumPhotos(albumId, dto.getPhotos());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAlbum(Long albumId) {
        ensureTableReady();
        boolean removed = removeById(albumId);
        if (!removed) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册不存在或已删除");
        }
        albumPhotoMapper.delete(new LambdaQueryWrapper<AlbumPhoto>().eq(AlbumPhoto::getAlbumId, albumId));
    }

    private void ensureTableReady() {
        albumTableInitializer.ensureInitialized();
    }

    private Album getPublicAlbumOrThrow(Long albumId) {
        Album album = getById(albumId);
        if (album == null || !Boolean.TRUE.equals(album.getIsPublic())) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册不存在或暂未公开");
        }
        return album;
    }

    private List<AlbumPhoto> getAlbumPhotos(Long albumId) {
        return albumPhotoMapper.selectList(new LambdaQueryWrapper<AlbumPhoto>()
                .eq(AlbumPhoto::getAlbumId, albumId)
                .orderByAsc(AlbumPhoto::getSortOrder)
                .orderByDesc(AlbumPhoto::getCreateTime)
                .orderByDesc(AlbumPhoto::getId));
    }

    private Map<Long, List<AlbumPhoto>> getPhotoMap(Set<Long> albumIds) {
        if (albumIds == null || albumIds.isEmpty()) {
            return Map.of();
        }
        return albumPhotoMapper.selectList(new LambdaQueryWrapper<AlbumPhoto>()
                        .in(AlbumPhoto::getAlbumId, albumIds)
                        .orderByAsc(AlbumPhoto::getSortOrder)
                        .orderByDesc(AlbumPhoto::getCreateTime)
                        .orderByDesc(AlbumPhoto::getId))
                .stream()
                .collect(Collectors.groupingBy(AlbumPhoto::getAlbumId));
    }

    private void applyAlbumFields(Album album, AdminAlbumSaveDTO dto, boolean creating) {
        String title = normalizeText(dto.getTitle());
        if (!StringUtils.hasText(title)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册标题不能为空");
        }
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        String subtitle = normalizeText(dto.getSubtitle());
        String description = normalizeText(dto.getDescription());
        if (autoReplaceSensitiveWords) {
            title = SensitiveWordUtil.replace(title, sensitiveWords, sensitiveWordsReplaceChar);
            subtitle = SensitiveWordUtil.replace(subtitle, sensitiveWords, sensitiveWordsReplaceChar);
            description = SensitiveWordUtil.replace(description, sensitiveWords, sensitiveWordsReplaceChar);
        } else if (SensitiveWordUtil.containsAny(sensitiveWords, title, subtitle, description)) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册内容包含违规词汇");
        }
        album.setTitle(title);
        album.setSubtitle(subtitle);
        album.setDescription(description);
        album.setCoverUrl(normalizeResourceUrl(dto.getCoverUrl(), "相册封面"));
        album.setHeroImageUrl(normalizeResourceUrl(dto.getHeroImageUrl(), "相册头图"));
        album.setHeroVideoUrl(normalizeResourceUrl(dto.getHeroVideoUrl(), "相册视频地址"));
        album.setIsPublic(!Boolean.FALSE.equals(dto.getIsPublic()));
        album.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());

        boolean passwordProtected = Boolean.TRUE.equals(dto.getPasswordProtected());
        album.setPasswordProtected(passwordProtected);
        if (!passwordProtected) {
            album.setPasswordHash(null);
            return;
        }

        String password = normalizeText(dto.getPassword());
        if (StringUtils.hasText(password)) {
            album.setPasswordHash(passwordEncoder.encode(password));
            return;
        }

        if (creating || !StringUtils.hasText(album.getPasswordHash())) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "启用访问密码后必须填写密码");
        }
    }

    private void replaceAlbumPhotos(Long albumId, List<AdminAlbumPhotoDTO> photoDTOs) {
        albumPhotoMapper.delete(new LambdaQueryWrapper<AlbumPhoto>().eq(AlbumPhoto::getAlbumId, albumId));

        List<AdminAlbumPhotoDTO> safePhotos = photoDTOs == null ? List.of() : photoDTOs;
        List<AlbumPhoto> photos = new ArrayList<>();
        String sensitiveWords = sysConfigService.getConfigValue("security", "sensitiveWords", "");
        boolean autoReplaceSensitiveWords = "true".equals(sysConfigService.getConfigValue("security", "sensitiveWordsAutoReplace", "false"));
        String sensitiveWordsReplaceChar = sysConfigService.getConfigValue("security", "sensitiveWordsReplaceChar", "*");
        for (int index = 0; index < safePhotos.size(); index++) {
            AdminAlbumPhotoDTO dto = safePhotos.get(index);
            String imageUrl = normalizeResourceUrl(dto.getImageUrl(), "相册图片地址");
            if (!StringUtils.hasText(imageUrl)) {
                continue;
            }
            String title = normalizeText(dto.getTitle());
            String category = normalizeText(dto.getCategory());
            String location = normalizeText(dto.getLocation());
            if (autoReplaceSensitiveWords) {
                title = SensitiveWordUtil.replace(title, sensitiveWords, sensitiveWordsReplaceChar);
                category = SensitiveWordUtil.replace(category, sensitiveWords, sensitiveWordsReplaceChar);
                location = SensitiveWordUtil.replace(location, sensitiveWords, sensitiveWordsReplaceChar);
            } else if (SensitiveWordUtil.containsAny(sensitiveWords, title, category, location)) {
                throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, "相册图片信息包含违规词汇");
            }
            photos.add(AlbumPhoto.builder()
                    .albumId(albumId)
                    .imageUrl(imageUrl)
                    .title(title)
                    .category(category)
                    .location(location)
                    .sortOrder(dto.getSortOrder() == null ? index : dto.getSortOrder())
                    .build());
        }

        photos.stream()
                .sorted(Comparator.comparing(AlbumPhoto::getSortOrder, Comparator.nullsLast(Integer::compareTo)))
                .forEach(albumPhotoMapper::insert);

        if (!StringUtils.hasText(getById(albumId).getCoverUrl()) && !photos.isEmpty()) {
            Album album = new Album();
            album.setId(albumId);
            album.setCoverUrl(photos.get(0).getImageUrl());
            updateById(album);
        }
    }

    private AlbumSummaryVO buildSummary(Album album, List<AlbumPhoto> photos) {
        AlbumSummaryVO vo = new AlbumSummaryVO();
        vo.setId(album.getId());
        vo.setTitle(album.getTitle());
        vo.setSubtitle(album.getSubtitle());
        vo.setDescription(album.getDescription());
        vo.setCoverUrl(resolveCoverUrl(album, photos));
        vo.setHeroImageUrl(resolveHeroImageUrl(album, photos));
        vo.setHeroVideoUrl(resolvePublicVideoUrl(album.getHeroVideoUrl()));
        vo.setPhotoCount(photos == null ? 0 : photos.size());
        vo.setPasswordProtected(hasPassword(album));
        vo.setCreateTime(album.getCreateTime());
        return vo;
    }

    private AlbumDetailVO buildDetail(Album album, List<AlbumPhoto> photos) {
        AlbumDetailVO vo = new AlbumDetailVO();
        vo.setId(album.getId());
        vo.setTitle(album.getTitle());
        vo.setSubtitle(album.getSubtitle());
        vo.setDescription(album.getDescription());
        vo.setCoverUrl(resolveCoverUrl(album, photos));
        vo.setHeroImageUrl(resolveHeroImageUrl(album, photos));
        vo.setHeroVideoUrl(resolvePublicVideoUrl(album.getHeroVideoUrl()));
        vo.setPhotoCount(photos == null ? 0 : photos.size());
        vo.setPasswordProtected(hasPassword(album));
        vo.setCreateTime(album.getCreateTime());
        vo.setPhotos(toPhotoVOList(photos));
        return vo;
    }

    private AdminAlbumVO buildAdminVO(Album album, List<AlbumPhoto> photos, boolean includePhotos) {
        AdminAlbumVO vo = new AdminAlbumVO();
        vo.setId(album.getId());
        vo.setTitle(album.getTitle());
        vo.setSubtitle(album.getSubtitle());
        vo.setDescription(album.getDescription());
        vo.setCoverUrl(resolveCoverUrl(album, photos));
        vo.setHeroImageUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(album.getHeroImageUrl()));
        vo.setHeroVideoUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(album.getHeroVideoUrl()));
        vo.setIsPublic(album.getIsPublic());
        vo.setPasswordProtected(Boolean.TRUE.equals(album.getPasswordProtected()));
        vo.setHasPassword(hasPassword(album));
        vo.setSortOrder(album.getSortOrder());
        vo.setPhotoCount(photos == null ? 0 : photos.size());
        vo.setCreateTime(album.getCreateTime());
        vo.setUpdateTime(album.getUpdateTime());
        if (includePhotos) {
            vo.setPhotos(toPhotoVOList(photos));
        }
        return vo;
    }

    private List<AlbumPhotoVO> toPhotoVOList(List<AlbumPhoto> photos) {
        if (photos == null || photos.isEmpty()) {
            return List.of();
        }
        return photos.stream().map(photo -> {
            AlbumPhotoVO vo = new AlbumPhotoVO();
            vo.setId(photo.getId());
            vo.setImageUrl(SafeUrlUtils.normalizeHttpOrRelativeUrl(photo.getImageUrl()));
            vo.setTitle(photo.getTitle());
            vo.setCategory(photo.getCategory());
            vo.setLocation(photo.getLocation());
            vo.setSortOrder(photo.getSortOrder());
            return vo;
        }).toList();
    }

    private String resolveCoverUrl(Album album, List<AlbumPhoto> photos) {
        String coverUrl = SafeUrlUtils.normalizeHttpOrRelativeUrl(album.getCoverUrl());
        if (StringUtils.hasText(coverUrl)) {
            return coverUrl;
        }
        if (photos == null || photos.isEmpty()) {
            return null;
        }
        return SafeUrlUtils.normalizeHttpOrRelativeUrl(photos.get(0).getImageUrl());
    }

    private String resolveHeroImageUrl(Album album, List<AlbumPhoto> photos) {
        String heroImageUrl = SafeUrlUtils.normalizeHttpOrRelativeUrl(album.getHeroImageUrl());
        if (StringUtils.hasText(heroImageUrl)) {
            return heroImageUrl;
        }
        return resolveCoverUrl(album, photos);
    }

    private String resolvePublicVideoUrl(String rawVideoUrl) {
        String normalized = SafeUrlUtils.normalizeHttpOrRelativeUrl(rawVideoUrl);
        if (!StringUtils.hasText(normalized)) {
            return null;
        }
        return publicMediaProxyService.buildSignedVideoUrl(normalized);
    }

    private boolean hasPassword(Album album) {
        return Boolean.TRUE.equals(album.getPasswordProtected()) && StringUtils.hasText(album.getPasswordHash());
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeResourceUrl(String value, String fieldName) {
        String normalized = normalizeText(value);
        if (normalized == null) {
            return null;
        }
        String safeUrl = SafeUrlUtils.normalizeHttpOrRelativeUrl(normalized);
        if (safeUrl == null) {
            throw new BusinessException(ErrorCode.SYS_PARAM_INVALID, fieldName + "不合法");
        }
        return safeUrl;
    }
}
