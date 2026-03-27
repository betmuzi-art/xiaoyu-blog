package com.xiao.yu.chat.websocket.handler;

import com.fasterxml.jackson.databind.JsonNode;
import com.xiao.yu.social.mapper.GroupMemberMapper;
import com.xiao.yu.chat.service.ChatService;
import com.xiao.yu.chat.websocket.MessageHandler;
import com.xiao.yu.chat.websocket.WebSocketMessageSender;
import com.xiao.yu.social.vo.GroupMessageReadVO;
import com.xiao.yu.framework.support.FeatureToggleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 已读回执消息处理器
 * 处理消息已读状态的实时推送
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReadReceiptMessageHandler implements MessageHandler {
    
    private final ChatService chatService;
    private final WebSocketMessageSender messageSender;
    private final GroupMemberMapper groupMemberMapper;
    private final FeatureToggleService featureToggleService;
    
    @Override
    public String getType() {
        return "READ_RECEIPT";
    }
    
    @Override
    public void handle(Long userId, JsonNode payload) {
        try {
            if (!featureToggleService.isChatEnabled()) {
                log.warn("即时通讯功能已关闭，忽略已读回执: userId={}", userId);
                return;
            }

            // 解析 payload
            Long targetId = payload.get("targetId").asLong();
            String sessionType = payload.get("sessionType").asText();
            
            log.info("处理已读回执: userId={}, targetId={}, sessionType={}", userId, targetId, sessionType);
            
            if ("PRIVATE".equals(sessionType)) {
                // 私聊：标记消息为已读
                boolean success = chatService.markMessagesAsRead(userId, targetId, sessionType);
                
                if (success) {
                    // 发送已读回执给对方
                    Map<String, Object> receiptPayload = new HashMap<>();
                    receiptPayload.put("fromUserId", userId);
                    receiptPayload.put("sessionType", sessionType);
                    
                    messageSender.sendToUser(targetId, "READ_RECEIPT", receiptPayload);
                    log.info("已发送已读回执给用户: targetId={}", targetId);
                }
            } else if ("GROUP".equals(sessionType)) {
                // 群聊：标记单条消息为已读
                JsonNode messageIdNode = payload.get("messageId");
                if (messageIdNode != null) {
                    Long messageId = messageIdNode.asLong();
                    
                    log.info("标记群聊消息已读: messageId={}, groupId={}, userId={}", messageId, targetId, userId);
                    
                    boolean success = chatService.markGroupMessageAsRead(messageId, targetId, userId);
                    
                    if (success) {
                        // 获取更新后的已读状态
                        GroupMessageReadVO readStatus =
                            chatService.getGroupMessageReadStatus(messageId, false);
                        
                        if (readStatus != null) {
                            log.info("获取已读状态成功: messageId={}, readCount={}, totalCount={}", 
                                    messageId, readStatus.getReadCount(), readStatus.getTotalCount());
                            
                            // 构建已读回执消息
                            Map<String, Object> receiptPayload = new HashMap<>();
                            receiptPayload.put("messageId", messageId);
                            receiptPayload.put("groupId", targetId);
                            receiptPayload.put("userId", userId);
                            receiptPayload.put("readCount", readStatus.getReadCount());
                            receiptPayload.put("totalCount", readStatus.getTotalCount());
                            
                            log.info("准备广播已读回执: {}", receiptPayload);
                            
                            // 获取群成员列表并广播
                            List<Long> memberIds = groupMemberMapper.selectGroupMemberIds(targetId);
                            int successCount = 0;
                            for (Long memberId : memberIds) {
                                boolean sent = messageSender.sendToUser(memberId, "GROUP_READ_RECEIPT", receiptPayload);
                                if (sent) {
                                    successCount++;
                                    log.debug("已发送已读回执给用户: {}", memberId);
                                }
                            }
                            
                            log.info("已广播群聊已读回执: groupId={}, messageId={}, totalMembers={}, onlineMembers={}", 
                                    targetId, messageId, memberIds.size(), successCount);
                        } else {
                            log.error("获取已读状态失败: messageId={}", messageId);
                        }
                    } else {
                        log.warn("标记群聊消息已读失败: messageId={}, groupId={}, userId={}", messageId, targetId, userId);
                    }
                }
            }
            
        } catch (Exception e) {
            log.error("处理已读回执失败", e);
        }
    }
}
