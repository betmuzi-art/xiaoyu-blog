package com.xiao.yu.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiao.yu.system.entity.SysDict;
import com.xiao.yu.system.mapper.SysDictMapper;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 系统字典服务
 */
@Service
public class SysDictService extends ServiceImpl<SysDictMapper, SysDict> {

    public List<SysDict> listTypes() {
        return list(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, 0L).eq(SysDict::getStatus, 1).orderByAsc(SysDict::getSortOrder));
    }

    public List<SysDict> listDataByTypeCode(String typeCode) {
        SysDict type = getOne(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, 0L).eq(SysDict::getDictCode, typeCode).eq(SysDict::getStatus, 1));
        if (type == null) return Collections.emptyList();
        return list(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, type.getId()).eq(SysDict::getStatus, 1).orderByAsc(SysDict::getSortOrder));
    }

    public Map<String, List<SysDict>> listDataByTypeCodes(List<String> typeCodes) {
        List<SysDict> types = list(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, 0L).in(SysDict::getDictCode, typeCodes).eq(SysDict::getStatus, 1));
        if (types.isEmpty()) return new HashMap<>();
        Map<Long, String> idToCode = new HashMap<>();
        List<Long> typeIds = new ArrayList<>();
        for (SysDict t : types) { idToCode.put(t.getId(), t.getDictCode()); typeIds.add(t.getId()); }
        List<SysDict> allData = list(new LambdaQueryWrapper<SysDict>().in(SysDict::getParentId, typeIds).eq(SysDict::getStatus, 1).orderByAsc(SysDict::getSortOrder));
        Map<String, List<SysDict>> result = new LinkedHashMap<>();
        for (SysDict d : allData) result.computeIfAbsent(idToCode.get(d.getParentId()), k -> new ArrayList<>()).add(d);
        return result;
    }

    public List<SysDict> listAllTypes() {
        return list(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, 0L).orderByAsc(SysDict::getSortOrder));
    }

    public List<SysDict> listAllDataByParentId(Long parentId) {
        return list(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, parentId).orderByAsc(SysDict::getSortOrder));
    }

    public SysDict addDict(SysDict dict) {
        if (dict.getSortOrder() == null) dict.setSortOrder(0);
        if (dict.getStatus() == null) dict.setStatus(1);
        if (dict.getParentId() == null) dict.setParentId(0L);
        save(dict);
        return dict;
    }

    public boolean updateDict(SysDict dict) { return updateById(dict); }

    public boolean deleteDict(Long id) {
        SysDict dict = getById(id);
        if (dict == null) return false;
        if (dict.getParentId() == 0L) remove(new LambdaQueryWrapper<SysDict>().eq(SysDict::getParentId, id));
        return removeById(id);
    }
}
