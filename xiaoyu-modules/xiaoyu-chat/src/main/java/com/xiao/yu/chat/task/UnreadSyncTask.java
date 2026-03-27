package com.xiao.yu.chat.task;

import com.xiao.yu.chat.service.UnreadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Unread message count synchronization task
 */
@Slf4j
@Component
public class UnreadSyncTask {

    @Autowired
    private UnreadService unreadService;

    @Scheduled(cron = "0 */5 * * * ?")
    public void syncUnreadToDatabase() {
        long startTime = System.currentTimeMillis();
        try {
            log.info("[UnreadSyncTask] Starting sync unread count to database...");
            int syncCount = unreadService.syncUnreadToDatabase(null);
            long duration = System.currentTimeMillis() - startTime;
            log.info("[UnreadSyncTask] Sync completed: syncCount={}, duration={}ms", 
                    syncCount, duration);
            if (syncCount > 1000) {
                log.warn("[UnreadSyncTask] Too many syncs: syncCount={}", syncCount);
            }
            if (duration > 30000) {
                log.warn("[UnreadSyncTask] Sync took too long: duration={}ms", duration);
            }
        } catch (Exception e) {
            log.error("[UnreadSyncTask] Sync failed", e);
        }
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupExpiredUnreadCache() {
        try {
            log.info("[UnreadSyncTask] Starting cleanup expired unread cache...");
            // TODO: Implement cleanup logic
            log.info("[UnreadSyncTask] Cleanup completed");
        } catch (Exception e) {
            log.error("[UnreadSyncTask] Cleanup failed", e);
        }
    }

    @Scheduled(cron = "0 0 * * * ?")
    public void checkDataConsistency() {
        try {
            log.debug("[UnreadSyncTask] Starting data consistency check...");
            // TODO: Implement consistency check logic
            log.debug("[UnreadSyncTask] Consistency check completed");
        } catch (Exception e) {
            log.error("[UnreadSyncTask] Consistency check failed", e);
        }
    }
}
