package com.xiao.yu.chat.controller;

import com.xiao.yu.common.result.Result;
import com.xiao.yu.common.exception.ForbiddenException;
import com.xiao.yu.social.dto.CreateGroupDto;
import com.xiao.yu.social.dto.InviteGroupMemberDto;
import com.xiao.yu.chat.vo.ChatMessageVO;
import com.xiao.yu.framework.support.FeatureToggleService;
import com.xiao.yu.social.vo.GroupMemberVO;
import com.xiao.yu.social.vo.GroupVO;
import com.xiao.yu.chat.service.ChatService;
import com.xiao.yu.social.service.GroupService;
import com.xiao.yu.framework.web.BaseController;
import com.xiao.yu.user.service.PermissionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 群组管理 Controller
 */
@Slf4j
@RestController
@RequestMapping("/api/group")
@CrossOrigin
public class GroupController extends BaseController {
    
    @Autowired
    private GroupService groupService;
    
    @Autowired
    private ChatService chatService;

    @Autowired
    private PermissionService permissionService;

    @Autowired
    private FeatureToggleService featureToggleService;
    
    /**
     * 获取我加入的群组列表
     */
    @GetMapping("/list")
    public Result<List<GroupVO>> getGroupList() {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        List<GroupVO> groups = groupService.getUserGroups(userId);
        return Result.success(groups);
    }
    
    /**
     * 创建群组
     */
    @PostMapping
    public Result<Long> createGroup(@RequestBody CreateGroupDto dto) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        if (!permissionService.hasPermission(userId, "group:create")) {
            throw new ForbiddenException("当前角色无创建群组权限。");
        }
        
        // 参数验证
        if (dto.getName() == null || dto.getName().trim().isEmpty()) {
            return Result.fail("群组名称不能为空");
        }
        
        if (dto.getName().length() > 50) {
            return Result.fail("群组名称不能超过50个字符");
        }
        
        Long groupId = groupService.createGroup(userId, dto.getName(), dto.getDescription());
        if (groupId == null) {
            return Result.fail("创建群组失败");
        }
        return Result.success(groupId);
    }
    
    /**
     * 获取群组详情
     */
    @GetMapping("/{groupId}")
    public Result<GroupVO> getGroupDetail(@PathVariable Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        GroupVO group = groupService.getGroupDetail(groupId, userId);
        if (group == null) {
            return Result.fail("群组不存在或无权访问");
        }
        return Result.success(group);
    }
    
    /**
     * 获取群成员列表
     */
    @GetMapping("/{groupId}/members")
    public Result<List<GroupMemberVO>> getGroupMembers(@PathVariable Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        List<GroupMemberVO> members = groupService.getGroupMembers(groupId, userId);
        return Result.success(members);
    }
    
    /**
     * 获取群聊历史消息
     */
    @GetMapping("/{groupId}/messages")
    public Result<List<ChatMessageVO>> getGroupMessages(@PathVariable Long groupId,
                                                        @RequestParam(defaultValue = "1") Integer page,
                                                        @RequestParam(defaultValue = "50") Integer pageSize) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        // 验证用户是否为群成员
        GroupVO group = groupService.getGroupDetail(groupId, userId);
        if (group == null) {
            return Result.fail("无权访问该群组");
        }
        
        // 获取群聊历史消息
        List<ChatMessageVO> messages = chatService.getGroupChatHistory(userId, groupId, page, pageSize);
        
        return Result.success(messages);
    }
    
    /**
     * 邀请成员加入群组
     */
    @PostMapping("/{groupId}/members")
    public Result<String> inviteMembers(@PathVariable Long groupId,
                                       @RequestBody InviteGroupMemberDto dto) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        if (dto.getUserIds() == null || dto.getUserIds().isEmpty()) {
            return Result.fail("被邀请者ID不能为空");
        }
        
        int successCount = 0;
        for (Long inviteeId : dto.getUserIds()) {
            boolean success = groupService.inviteMember(groupId, userId, inviteeId);
            if (success) {
                successCount++;
            }
        }
        
        return Result.success("成功邀请 " + successCount + " 名成员");
    }
    
    /**
     * 移除群成员
     */
    @DeleteMapping("/{groupId}/members/{memberId}")
    public Result<String> removeMember(@PathVariable Long groupId,
                                      @PathVariable Long memberId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        boolean success = groupService.removeMember(groupId, userId, memberId);
        if (!success) {
            return Result.fail("移除成员失败");
        }
        return Result.success("移除成功");
    }
    
    /**
     * 退出群组
     */
    @PostMapping("/{groupId}/leave")
    public Result<String> leaveGroup(@PathVariable Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        boolean success = groupService.leaveGroup(groupId, userId);
        if (!success) {
            return Result.fail("退出群组失败");
        }
        return Result.success("已退出群组");
    }
    
    /**
     * 解散群组
     */
    @DeleteMapping("/{groupId}")
    public Result<String> dismissGroup(@PathVariable Long groupId) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        boolean success = groupService.dismissGroup(groupId, userId);
        if (!success) {
            return Result.fail("解散群组失败");
        }
        return Result.success("群组已解散");
    }
    
    /**
     * 更新群组信息
     */
    @PutMapping("/{groupId}")
    public Result<String> updateGroup(@PathVariable Long groupId,
                                     @RequestBody Map<String, String> params) {
        featureToggleService.assertChatEnabled();
        Long userId = getCurrentUserIdOrThrow();
        
        String name = params.get("name");
        String description = params.get("description");
        
        boolean success = groupService.updateGroup(groupId, userId, name, description);
        if (!success) {
            return Result.fail("更新群组信息失败");
        }
        return Result.success("更新成功");
    }
}
