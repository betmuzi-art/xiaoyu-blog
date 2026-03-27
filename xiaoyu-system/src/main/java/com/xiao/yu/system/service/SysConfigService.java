package com.xiao.yu.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.system.entity.SysConfig;
import com.xiao.yu.system.mapper.SysConfigMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统配置服务
 */
@Service
public class SysConfigService extends ServiceImpl<SysConfigMapper, SysConfig>
        implements com.xiao.yu.common.service.SysConfigService {

    public Map<String, String> getGroupConfig(String group) {
        List<SysConfig> list = list(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigGroup, group));
        Map<String, String> map = new HashMap<>();
        for (SysConfig c : list) map.put(c.getConfigKey(), c.getConfigValue());
        return map;
    }

    public void saveGroupConfig(String group, Map<String, String> configs) {
        for (Map.Entry<String, String> entry : configs.entrySet()) {
            SysConfig existing = getOne(new LambdaQueryWrapper<SysConfig>()
                    .eq(SysConfig::getConfigGroup, group).eq(SysConfig::getConfigKey, entry.getKey()));
            if (existing != null) { existing.setConfigValue(entry.getValue()); updateById(existing); }
            else { save(SysConfig.builder().configGroup(group).configKey(entry.getKey()).configValue(entry.getValue()).build()); }
        }
    }

    public String getConfigValue(String group, String key, String defaultValue) {
        SysConfig config = getOne(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getConfigGroup, group).eq(SysConfig::getConfigKey, key));
        return config != null && config.getConfigValue() != null ? config.getConfigValue() : defaultValue;
    }
}
