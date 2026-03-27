// ==================== 分类配置 ====================
// 从后端动态获取，这里保留作为默认值
export const CATEGORIES = ["全部", "工作", "公告", "灵感", "闲聊"] as const;

// ==================== 颜色配置 ====================
export const COLOR_OPTIONS = [
  { name: "柠檬黄", value: "bg-yellow-100", dot: "bg-yellow-400", border: "border-yellow-400" },
  { name: "天空蓝", value: "bg-blue-100", dot: "bg-blue-400", border: "border-blue-400" },
  { name: "薄荷绿", value: "bg-green-100", dot: "bg-green-400", border: "border-green-400" },
  { name: "薰衣紫", value: "bg-purple-100", dot: "bg-purple-400", border: "border-purple-400" },
  { name: "珊瑚红", value: "bg-red-100", dot: "bg-red-400", border: "border-red-400" },
] as const;

// ==================== 视图类型 ====================
export type ViewType = 'home' | 'myPosts' | 'myLikes';

// ==================== 分页配置 ====================
export const DEFAULT_PAGE_SIZE = 12;
export const DEFAULT_CURRENT_PAGE = 1;

// ==================== 提示消息 ====================
export const MESSAGES = {
  // 认证相关
  AUTH_REQUIRED: '请先登录',
  AUTH_REQUIRED_FOR_DETAIL: '请先登录后查看详情',
  WELCOME_BACK: (nickname: string) => `欢迎回来，${nickname}！`,
  
  // 操作成功
  OPERATION_SUCCESS: '操作成功',
  DELETE_SUCCESS: '删除成功',
  POST_SUCCESS: '发布成功！',
  
  // 操作失败
  OPERATION_FAILED: '操作失败，请重试',
  DELETE_FAILED: '删除失败，请重试',
  POST_FAILED: '发布失败，请重试',
  LOAD_FAILED: '加载失败，请重试',
  LOAD_CATEGORY_FAILED: '加载分类失败',
  REFRESH_MESSAGE_FAILED: '刷新留言失败',
  UPDATE_COMMENT_COUNT_FAILED: '更新留言评论数量失败',
  
  // 确认对话框
  DELETE_CONFIRM_TITLE: '提示',
  DELETE_CONFIRM_MESSAGE: '确定删除这条留言吗？',
  DELETE_CONFIRM_BUTTON: '确定',
  DELETE_CANCEL_BUTTON: '取消',
} as const;

// ==================== 动画延迟 ====================
export const ANIMATION_DELAYS = {
  DELETE_OVERLAY: 300, // 删除动画延迟（毫秒）
  LIST_ITEM_STAGGER: 30, // 列表项交错动画延迟（毫秒）
} as const;

// ==================== UI 配置 ====================
export const UI_CONFIG = {
  SEARCH_INPUT_WIDTH: '300px',
  SEARCH_PLACEHOLDER: '搜索灵感...',
  EMPTY_MESSAGE: '还没有相关留言',
  POST_BUTTON_TEXT: '发布',
  EXPLORE_TITLE: '探索留言',
  EXPLORE_SUBTITLE: '今天也是充满灵感的一天 ✨',
} as const;
