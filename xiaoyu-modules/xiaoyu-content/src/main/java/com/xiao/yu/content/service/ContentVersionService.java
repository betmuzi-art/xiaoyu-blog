package com.xiao.yu.content.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xiao.yu.content.enums.VersionContentType;
import com.xiao.yu.content.vo.ContentVersionVO;
import com.xiao.yu.content.vo.VersionDiffVO;

public interface ContentVersionService {

    void saveVersion(VersionContentType contentType, Long contentId, Long editorId, String editReason);
    void createInitialVersion(VersionContentType contentType, Long contentId, Long editorId);
    Page<ContentVersionVO> getVersionList(VersionContentType contentType, Long contentId,
                                          Integer page, Integer size);
    ContentVersionVO getVersion(VersionContentType contentType, Long contentId, Integer versionNumber);
    VersionDiffVO diffVersions(VersionContentType contentType, Long contentId,
                               Integer fromVersion, Integer toVersion);
    void rollbackToVersion(VersionContentType contentType, Long contentId,
                           Integer targetVersion, Long operatorId, String editReason);
}
