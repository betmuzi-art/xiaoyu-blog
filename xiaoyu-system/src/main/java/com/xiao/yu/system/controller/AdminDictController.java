package com.xiao.yu.system.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.user.entity.Role;
import com.xiao.yu.system.entity.SysDict;
import com.xiao.yu.user.mapper.RoleMapper;
import com.xiao.yu.system.service.SysConfigService;
import com.xiao.yu.system.service.SysDictService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 管理端字典数据接口
 */
@RestController
@RequestMapping("/api/admin/dict")
public class AdminDictController {

    @Autowired
    private SysDictService sysDictService;

    @Autowired
    private SysConfigService sysConfigService;

    @Autowired
    private RoleMapper roleMapper;

    /**
     * 聚合接口：一次性获取前端所需的所有字典 + 角色 + 应用配置
     */
    @GetMapping("/all")
    public Result<Map<String, Object>> getAllDict() {
        Map<String, Object> result = new LinkedHashMap<>();

        // 1. 批量查字典
        Map<String, List<SysDict>> dictMap = sysDictService.listDataByTypeCodes(
            Arrays.asList("error_code", "tx_type", "tx_source",
                          "storage_type", "role_display")
        );

        result.put("errorCodes",     toCodeLabelMap(dictMap.get("error_code")));
        result.put("txTypeLabels",   toCodeLabelMap(dictMap.get("tx_type")));
        result.put("txSourceLabels", toCodeLabelMap(dictMap.get("tx_source")));
        result.put("storageTypes",   toOptionList(dictMap.get("storage_type")));
        result.put("roleDisplay",    toFullList(dictMap.get("role_display")));

        // 2. 角色列表（来自 tb_role）
        List<Role> roles = roleMapper.selectList(null);
        List<Map<String, Object>> roleList = new ArrayList<>();
        for (Role r : roles) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("code", r.getCode());
            item.put("name", r.getName());
            item.put("status", r.getStatus());
            roleList.add(item);
        }
        result.put("roles", roleList);

        // 3. 应用配置（来自 sys_config）
        Map<String, String> appConfig = sysConfigService.getGroupConfig("admin-app");
        result.put("appConfig", appConfig != null ? appConfig : new HashMap<>());

        return Result.success(result);
    }

    /**
     * 按字典类型编码查询字典数据（单个类型，按需加载用）
     */
    @GetMapping("/data/{typeCode}")
    public Result<List<SysDict>> getDictData(@PathVariable String typeCode) {
        return Result.success(sysDictService.listDataByTypeCode(typeCode));
    }

    /**
     * 查询所有字典类型（一级列表，字典管理页面用，含停用的）
     */
    @GetMapping("/types")
    public Result<List<SysDict>> getDictTypes() {
        return Result.success(sysDictService.listAllTypes());
    }

    /**
     * 根据父级ID查询字典数据（管理页面用，含停用的）
     */
    @GetMapping("/items/{parentId}")
    public Result<List<SysDict>> getDictItems(@PathVariable Long parentId) {
        return Result.success(sysDictService.listAllDataByParentId(parentId));
    }

    /**
     * 新增字典（类型或数据）
     */
    @PostMapping
    public Result<SysDict> addDict(@RequestBody SysDict dict) {
        return Result.success(sysDictService.addDict(dict));
    }

    /**
     * 更新字典
     */
    @PutMapping("/{id}")
    public Result<Void> updateDict(@PathVariable Long id, @RequestBody SysDict dict) {
        dict.setId(id);
        sysDictService.updateDict(dict);
        return Result.success();
    }

    /**
     * 删除字典（一级类型会级联删除其下所有二级数据）
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteDict(@PathVariable Long id) {
        sysDictService.deleteDict(id);
        return Result.success();
    }

    // ===== 辅助转换方法 =====

    private Map<String, String> toCodeLabelMap(List<SysDict> list) {
        Map<String, String> map = new LinkedHashMap<>();
        if (list != null) {
            for (SysDict d : list) map.put(d.getDictCode(), d.getDictLabel());
        }
        return map;
    }

    private List<Map<String, String>> toOptionList(List<SysDict> list) {
        List<Map<String, String>> result = new ArrayList<>();
        if (list != null) {
            for (SysDict d : list) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("value", d.getDictCode());
                item.put("label", d.getDictLabel());
                result.add(item);
            }
        }
        return result;
    }

    private List<Map<String, String>> toFullList(List<SysDict> list) {
        List<Map<String, String>> result = new ArrayList<>();
        if (list != null) {
            for (SysDict d : list) {
                Map<String, String> item = new LinkedHashMap<>();
                item.put("code", d.getDictCode());
                item.put("label", d.getDictLabel());
                item.put("value", d.getDictValue());
                item.put("cssClass", d.getCssClass());
                result.add(item);
            }
        }
        return result;
    }
}
