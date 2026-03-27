package com.xiao.yu.content.vo;

import lombok.Data;
import java.util.List;

/**
 * 版本差异对比 VO
 */
@Data
public class VersionDiffVO {
    private Integer fromVersion;
    private Integer toVersion;
    private List<DiffLine> diffLines;
}
