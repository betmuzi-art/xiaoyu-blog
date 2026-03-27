/**
 * 动态图标系统
 * 基于 Element Plus Icons 的字符串映射系统
 * 支持后端动态配置图标
 */

import type { Component } from 'vue';
import {
  House,
  Monitor,
  Coffee,
  User,
  Star,
  ChatDotRound,
  Bell,
  Promotion,
  TrendCharts,
  Document,
  Folder,
  Files,
  Edit,
  Calendar,
  Clock,
  Location,
  Phone,
  Message,
  Setting,
  Tools,
  Trophy,
  Medal,
  Flag,
  Ticket,
  Present,
  ShoppingCart,
  Goods,
  Box,
  Collection,
  Grid,
  Menu,
  Operation,
  MoreFilled,
  CirclePlus,
  Delete,
  View,
  Hide,
  Search,
  Refresh,
  Download,
  Upload,
  Share,
  Link,
  Picture,
  VideoCamera,
  Headset,
  Microphone,
  Reading,
  Notebook,
  Postcard,
  Stamp,
  Paperclip,
  Briefcase,
  Suitcase,
  School,
  OfficeBuilding,
  HomeFilled,
  Shop,
  Service,
  FirstAidKit,
  MagicStick,
  Lightning,
  Sunny,
  Moon,
  Cloudy,
  PartlyCloudy,
  Drizzling,
  Pouring,
  HotWater,
  IceCream,
  IceTea,
  IceDrink,
  Lollipop,
  Dessert,
  Sugar,
  Watermelon,
  Orange,
  Pear,
  Apple,
  Cherry,
  Grape,
  Basketball,
  Football,
  Baseball,
  Soccer,
  Bicycle,
  Ship,
  Van,
  Odometer,
  Guide,
  Compass,
  Coordinate,
  Aim,
  Position,
  DataLine,
  DataBoard,
  PieChart,
  Histogram,
  TrendCharts as TrendChartsAlias,
  Management,
  Platform,
  Cpu,
  Printer,
  Mouse,
  Cellphone,
  Iphone,
  Wallet,
  CreditCard,
  Money,
  Coin,
  GoldMedal,
  ArrowDown,
  ArrowUp,
  ArrowLeft,
  ArrowRight,
  Plus,
  Minus,
  Close,
  Check,
  InfoFilled,
  WarningFilled,
  CircleCheckFilled,
  CircleCloseFilled,
  QuestionFilled,
  SuccessFilled,
  Camera,
  Film,
  Headset as HeadsetIcon,
  ChatLineRound,
  ChatSquare,
  Comment,
  Eleme,
  ElementPlus,
  Expand,
  Fold,
  FullScreen,
  ScaleToOriginal,
  ZoomIn,
  ZoomOut,
  Loading,
  More,
  Pointer,
  Select,
  Switch,
  SwitchButton,
  Timer,
  Unlock,
  Lock,
  Key,
  UserFilled,
  Avatar,
  Notification,
  ChatLineSquare,
  List,
  Tickets,
  DocumentCopy,
  DocumentAdd,
  DocumentDelete,
  DocumentRemove,
  FolderOpened,
  FolderAdd,
  FolderDelete,
  FolderRemove,
  FolderChecked,
} from '@element-plus/icons-vue';

/**
 * 图标映射表
 * key: 图标名称（字符串）
 * value: Vue 组件对象
 */
export const ICON_MAP: Record<string, Component> = {
  // 常用图标
  House,
  Monitor,
  Coffee,
  User,
  Star,
  ChatDotRound,
  Bell,
  Promotion,
  TrendCharts,
  Document,
  Folder,
  Files,
  Edit,
  Calendar,
  Clock,
  Location,
  Phone,
  Message,
  Setting,
  Tools,
  Trophy,
  Medal,
  Flag,
  Ticket,
  Present,
  ShoppingCart,
  Goods,
  Box,
  Collection,
  Grid,
  Menu,
  Operation,
  MoreFilled,
  CirclePlus,
  Delete,
  View,
  Hide,
  Search,
  Refresh,
  Download,
  Upload,
  Share,
  Link,
  Picture,
  VideoCamera,
  Headset,
  Microphone,
  Reading,
  Notebook,
  Postcard,
  Stamp,
  Paperclip,
  Briefcase,
  Suitcase,
  School,
  OfficeBuilding,
  HomeFilled,
  Shop,
  Service,
  FirstAidKit,
  MagicStick,
  Lightning,
  
  // 箭头图标
  ArrowDown,
  ArrowUp,
  ArrowLeft,
  ArrowRight,
  
  // 操作图标
  Plus,
  Minus,
  Close,
  Check,
  
  // 状态图标
  InfoFilled,
  WarningFilled,
  CircleCheckFilled,
  CircleCloseFilled,
  QuestionFilled,
  SuccessFilled,
  
  // 媒体图标
  Camera,
  Film,
  
  // 聊天图标
  ChatLineRound,
  ChatSquare,
  Comment,
  
  // 系统图标
  Expand,
  Fold,
  FullScreen,
  ScaleToOriginal,
  ZoomIn,
  ZoomOut,
  Loading,
  More,
  Pointer,
  Select,
  Switch,
  SwitchButton,
  Timer,
  Unlock,
  Lock,
  Key,
  
  // 用户图标
  UserFilled,
  Avatar,
  Notification,
  ChatLineSquare,
  List,
  Tickets,
  
  // 文档图标
  DocumentCopy,
  DocumentAdd,
  DocumentDelete,
  DocumentRemove,
  
  // 文件夹图标
  FolderOpened,
  FolderAdd,
  FolderDelete,
  FolderRemove,
  FolderChecked,
  
  // 天气图标
  Sunny,
  Moon,
  Cloudy,
  PartlyCloudy,
  Drizzling,
  Pouring,
  
  // 食物图标
  HotWater,
  IceCream,
  IceTea,
  IceDrink,
  Lollipop,
  Dessert,
  Sugar,
  Watermelon,
  Orange,
  Pear,
  Apple,
  Cherry,
  Grape,
  
  // 运动图标
  Basketball,
  Football,
  Baseball,
  Soccer,
  Bicycle,
  
  // 交通图标
  Ship,
  Van,
  Odometer,
  
  // 导航图标
  Guide,
  Compass,
  Coordinate,
  Aim,
  Position,
  
  // 数据图标
  DataLine,
  DataBoard,
  PieChart,
  Histogram,
  
  // 管理图标
  Management,
  Platform,
  Cpu,
  Printer,
  Mouse,
  Cellphone,
  Iphone,
  
  // 金融图标
  Wallet,
  CreditCard,
  Money,
  Coin,
  GoldMedal,
};

/**
 * 默认图标（当找不到指定图标时使用）
 */
export const DEFAULT_ICON = Collection;

/**
 * 获取图标组件
 * @param iconName 图标名称（字符串）
 * @returns Vue 组件对象
 * 
 * @example
 * ```vue
 * <component :is="getIconComponent('House')" />
 * <component :is="getIconComponent('Coffee')" />
 * <component :is="getIconComponent('Unknown')" /> <!-- 返回默认图标 -->
 * ```
 */
export function getIconComponent(iconName?: string): Component {
  if (!iconName) return DEFAULT_ICON;
  return ICON_MAP[iconName] || DEFAULT_ICON;
}

/**
 * 可用图标列表（供下拉选择器使用）
 */
export interface IconOption {
  label: string;
  value: string;
  component: Component;
  category?: string;
}

export const availableIcons: IconOption[] = [
  // 常用分类
  { label: '首页', value: 'House', component: House, category: '常用' },
  { label: '首页（填充）', value: 'HomeFilled', component: HomeFilled, category: '常用' },
  { label: '工作', value: 'Briefcase', component: Briefcase, category: '常用' },
  { label: '公告', value: 'Bell', component: Bell, category: '常用' },
  { label: '灵感', value: 'MagicStick', component: MagicStick, category: '常用' },
  { label: '闲聊', value: 'ChatDotRound', component: ChatDotRound, category: '常用' },
  { label: '咖啡', value: 'Coffee', component: Coffee, category: '常用' },
  { label: '星标', value: 'Star', component: Star, category: '常用' },
  { label: '用户', value: 'User', component: User, category: '常用' },
  { label: '消息', value: 'Message', component: Message, category: '常用' },
  { label: '文档', value: 'Document', component: Document, category: '常用' },
  { label: '文件夹', value: 'Folder', component: Folder, category: '常用' },
  { label: '编辑', value: 'Edit', component: Edit, category: '常用' },
  { label: '日历', value: 'Calendar', component: Calendar, category: '常用' },
  { label: '时钟', value: 'Clock', component: Clock, category: '常用' },
  { label: '设置', value: 'Setting', component: Setting, category: '常用' },
  { label: '工具', value: 'Tools', component: Tools, category: '常用' },
  { label: '奖杯', value: 'Trophy', component: Trophy, category: '常用' },
  { label: '勋章', value: 'Medal', component: Medal, category: '常用' },
  { label: '旗帜', value: 'Flag', component: Flag, category: '常用' },
  
  // 办公
  { label: '电脑', value: 'Monitor', component: Monitor, category: '办公' },
  { label: '公文包', value: 'Suitcase', component: Suitcase, category: '办公' },
  { label: '学校', value: 'School', component: School, category: '办公' },
  { label: '办公楼', value: 'OfficeBuilding', component: OfficeBuilding, category: '办公' },
  { label: '笔记本', value: 'Notebook', component: Notebook, category: '办公' },
  { label: '阅读', value: 'Reading', component: Reading, category: '办公' },
  { label: '邮票', value: 'Stamp', component: Stamp, category: '办公' },
  { label: '回形针', value: 'Paperclip', component: Paperclip, category: '办公' },
  
  // 数据
  { label: '趋势图', value: 'TrendCharts', component: TrendCharts, category: '数据' },
  { label: '数据线', value: 'DataLine', component: DataLine, category: '数据' },
  { label: '数据面板', value: 'DataBoard', component: DataBoard, category: '数据' },
  { label: '饼图', value: 'PieChart', component: PieChart, category: '数据' },
  { label: '柱状图', value: 'Histogram', component: Histogram, category: '数据' },
  
  // 操作
  { label: '搜索', value: 'Search', component: Search, category: '操作' },
  { label: '刷新', value: 'Refresh', component: Refresh, category: '操作' },
  { label: '下载', value: 'Download', component: Download, category: '操作' },
  { label: '上传', value: 'Upload', component: Upload, category: '操作' },
  { label: '分享', value: 'Share', component: Share, category: '操作' },
  { label: '链接', value: 'Link', component: Link, category: '操作' },
  { label: '删除', value: 'Delete', component: Delete, category: '操作' },
  { label: '查看', value: 'View', component: View, category: '操作' },
  { label: '隐藏', value: 'Hide', component: Hide, category: '操作' },
  { label: '添加', value: 'CirclePlus', component: CirclePlus, category: '操作' },
  
  // 媒体
  { label: '图片', value: 'Picture', component: Picture, category: '媒体' },
  { label: '视频', value: 'VideoCamera', component: VideoCamera, category: '媒体' },
  { label: '耳机', value: 'Headset', component: Headset, category: '媒体' },
  { label: '麦克风', value: 'Microphone', component: Microphone, category: '媒体' },
  
  // 商业
  { label: '购物车', value: 'ShoppingCart', component: ShoppingCart, category: '商业' },
  { label: '商品', value: 'Goods', component: Goods, category: '商业' },
  { label: '商店', value: 'Shop', component: Shop, category: '商业' },
  { label: '礼物', value: 'Present', component: Present, category: '商业' },
  { label: '票据', value: 'Ticket', component: Ticket, category: '商业' },
  { label: '钱包', value: 'Wallet', component: Wallet, category: '商业' },
  { label: '信用卡', value: 'CreditCard', component: CreditCard, category: '商业' },
  { label: '金钱', value: 'Money', component: Money, category: '商业' },
  { label: '硬币', value: 'Coin', component: Coin, category: '商业' },
  
  // 天气
  { label: '晴天', value: 'Sunny', component: Sunny, category: '天气' },
  { label: '月亮', value: 'Moon', component: Moon, category: '天气' },
  { label: '多云', value: 'Cloudy', component: Cloudy, category: '天气' },
  { label: '局部多云', value: 'PartlyCloudy', component: PartlyCloudy, category: '天气' },
  { label: '小雨', value: 'Drizzling', component: Drizzling, category: '天气' },
  { label: '大雨', value: 'Pouring', component: Pouring, category: '天气' },
  
  // 食物
  { label: '冰淇淋', value: 'IceCream', component: IceCream, category: '食物' },
  { label: '冰茶', value: 'IceTea', component: IceTea, category: '食物' },
  { label: '西瓜', value: 'Watermelon', component: Watermelon, category: '食物' },
  { label: '橙子', value: 'Orange', component: Orange, category: '食物' },
  { label: '苹果', value: 'Apple', component: Apple, category: '食物' },
  { label: '樱桃', value: 'Cherry', component: Cherry, category: '食物' },
  
  // 运动
  { label: '篮球', value: 'Basketball', component: Basketball, category: '运动' },
  { label: '足球', value: 'Football', component: Football, category: '运动' },
  { label: '棒球', value: 'Baseball', component: Baseball, category: '运动' },
  { label: '自行车', value: 'Bicycle', component: Bicycle, category: '运动' },
  
  // 其他
  { label: '闪电', value: 'Lightning', component: Lightning, category: '其他' },
  { label: '位置', value: 'Location', component: Location, category: '其他' },
  { label: '电话', value: 'Phone', component: Phone, category: '其他' },
  { label: '服务', value: 'Service', component: Service, category: '其他' },
  { label: '急救箱', value: 'FirstAidKit', component: FirstAidKit, category: '其他' },
  { label: '集合', value: 'Collection', component: Collection, category: '其他' },
  { label: '网格', value: 'Grid', component: Grid, category: '其他' },
  { label: '菜单', value: 'Menu', component: Menu, category: '其他' },
];

/**
 * 按分类分组的图标
 */
export const iconsByCategory = availableIcons.reduce((acc, icon) => {
  const category = icon.category || '其他';
  if (!acc[category]) {
    acc[category] = [];
  }
  acc[category].push(icon);
  return acc;
}, {} as Record<string, IconOption[]>);

/**
 * 分类图标映射（兼容旧版本）
 * 用于根据分类名称快速获取推荐图标
 */
export const CATEGORY_ICON_MAP: Record<string, string> = {
  '工作': 'Briefcase',
  '公告': 'Bell',
  '灵感': 'MagicStick',
  '闲聊': 'ChatDotRound',
  '全部': 'Collection',
  '未分类': 'Document',
  '首页': 'House',
  '办公': 'Monitor',
  '学习': 'Reading',
  '生活': 'Coffee',
  '娱乐': 'Trophy',
  '运动': 'Basketball',
  '美食': 'IceCream',
  '旅行': 'Guide',
  '购物': 'ShoppingCart',
  '健康': 'FirstAidKit',
  '技术': 'Cpu',
  '设计': 'Edit',
  '音乐': 'Headset',
  '视频': 'VideoCamera',
  '阅读': 'Reading',
  '写作': 'Edit',
  '代码': 'Monitor',
  '会议': 'OfficeBuilding',
  '项目': 'Folder',
  '任务': 'Document',
  '笔记': 'Notebook',
  '日程': 'Calendar',
  '提醒': 'Bell',
  '重要': 'Flag',
  '紧急': 'Lightning',
  '完成': 'Trophy',
  '进行中': 'TrendCharts',
};

/**
 * 根据分类名称获取推荐图标
 * @param categoryName 分类名称
 * @returns 图标名称
 */
export function getRecommendedIcon(categoryName: string): string {
  return CATEGORY_ICON_MAP[categoryName] || 'Collection';
}

/**
 * 获取分类图标（兼容旧版本 emoji 方式）
 * @deprecated 请使用 getIconComponent 配合 <component :is="..." />
 */
export function getCategoryIcon(categoryName: string): string {
  // 为了向后兼容，返回 emoji
  const emojiMap: Record<string, string> = {
    '工作': '💼',
    '公告': '📢',
    '灵感': '💡',
    '闲聊': '💬',
    '全部': '📋',
    '未分类': '📝'
  };
  return emojiMap[categoryName] || '📝';
}
