// API 统一导出文件 - 模块化架构

// Auth 模块
export * from './auth/auth'

// Content 模块
export * from './content/article'
export * from './content/article-category'
export * from './content/article-comment'
export * from './content/category'
export * from './content/column'
// tag 模块的 TagVO 与 article 模块冲突，显式重导出
export { getAllTags, getHotTags, createTag, getOrCreateTags } from './content/tag'
export { type TagVO as ContentTagVO } from './content/tag'

// User 模块
export * from './user/user'
export * from './user/user-level'
export * from './user/check-in'
export * from './user/wallet'

// Chat 模块
export * from './chat/chat'
export * from './chat/group'

// Social 模块 — 显式导出避免与 chat 模块冲突
export { sendFriendRequest, getReceivedRequests, getSentRequests, acceptFriendRequest, rejectFriendRequest, deleteFriend, checkIsFriend, getPendingRequestCount } from './social/friend'
export { getFriendList as getSocialFriendList } from './social/friend'
export { getComments, createComment } from './social/comment'
export { deleteComment as deleteSocialComment } from './social/comment'
export * from './social/barrage'
export * from './social/message'

// System 模块 — 显式导出避免与 user/chat 模块冲突
export { uploadArticleImage, uploadFile, validateImageFile } from './system/file'
export { uploadAvatar as uploadFileAvatar, deleteAvatar as deleteFileAvatar } from './system/file'
export { getNotifications, markAsRead, markAllAsRead } from './system/notification'
export { getUnreadCount as getNotificationUnreadCount } from './system/notification'
