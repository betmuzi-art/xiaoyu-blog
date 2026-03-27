package com.xiao.yu.system.vo.adminchat;

import lombok.Data;

@Data
public class AdminChatStatsVO {
    private Long groupCount;
    private Long messageCount;
    private Long friendPairCount;
    private Long pendingRequestCount;
    private Long sessionCount;
}
