/**
 * 日期工具类
 * 提供统一的日期格式化方法
 */
export class DateHelper {
  /**
   * 格式化相对时间（刚刚、5分钟前等）
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 相对时间字符串
   * 
   * @example
   * DateHelper.formatRelativeTime('2024-01-01 12:00:00') // '5分钟前'
   */
  static formatRelativeTime(dateStr: string | Date): string {
    const date = typeof dateStr === 'string' ? new Date(dateStr) : dateStr;
    const now = new Date();
    const diff = now.getTime() - date.getTime();

    const seconds = Math.floor(diff / 1000);
    const minutes = Math.floor(diff / 60000);
    const hours = Math.floor(diff / 3600000);
    const days = Math.floor(diff / 86400000);
    const months = Math.floor(days / 30);
    const years = Math.floor(days / 365);

    if (seconds < 60) return '刚刚';
    if (minutes < 60) return `${minutes}分钟前`;
    if (hours < 24) return `${hours}小时前`;
    if (days < 30) return `${days}天前`;
    if (months < 12) return `${months}个月前`;
    return `${years}年前`;
  }

  /**
   * 格式化为标准日期时间
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @param format 格式字符串（默认 'YYYY-MM-DD HH:mm:ss'）
   * @returns 格式化后的日期字符串
   * 
   * @example
   * DateHelper.formatDateTime('2024-01-01 12:00:00') // '2024-01-01 12:00:00'
   * DateHelper.formatDateTime('2024-01-01', 'YYYY年MM月DD日') // '2024年01月01日'
   */
  static formatDateTime(dateStr: string | Date, format = 'YYYY-MM-DD HH:mm:ss'): string {
    const date = typeof dateStr === 'string' ? new Date(dateStr) : dateStr;

    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');
    const seconds = String(date.getSeconds()).padStart(2, '0');

    return format
      .replace('YYYY', String(year))
      .replace('MM', month)
      .replace('DD', day)
      .replace('HH', hours)
      .replace('mm', minutes)
      .replace('ss', seconds);
  }

  /**
   * 格式化为日期
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 格式化后的日期字符串（YYYY-MM-DD）
   * 
   * @example
   * DateHelper.formatDate('2024-01-01 12:00:00') // '2024-01-01'
   */
  static formatDate(dateStr: string | Date): string {
    return this.formatDateTime(dateStr, 'YYYY-MM-DD');
  }

  /**
   * 格式化为时间
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 格式化后的时间字符串（HH:mm:ss）
   * 
   * @example
   * DateHelper.formatTime('2024-01-01 12:30:45') // '12:30:45'
   */
  static formatTime(dateStr: string | Date): string {
    return this.formatDateTime(dateStr, 'HH:mm:ss');
  }

  /**
   * 格式化为中文日期时间
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 格式化后的中文日期时间字符串
   * 
   * @example
   * DateHelper.formatChineseDateTime('2024-01-01 12:00:00') // '2024年01月01日 12:00'
   */
  static formatChineseDateTime(dateStr: string | Date): string {
    return this.formatDateTime(dateStr, 'YYYY年MM月DD日 HH:mm');
  }

  /**
   * 判断是否为今天
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 是否为今天
   */
  static isToday(dateStr: string | Date): boolean {
    const date = typeof dateStr === 'string' ? new Date(dateStr) : dateStr;
    const today = new Date();
    return (
      date.getFullYear() === today.getFullYear() &&
      date.getMonth() === today.getMonth() &&
      date.getDate() === today.getDate()
    );
  }

  /**
   * 判断是否为昨天
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 是否为昨天
   */
  static isYesterday(dateStr: string | Date): boolean {
    const date = typeof dateStr === 'string' ? new Date(dateStr) : dateStr;
    const yesterday = new Date();
    yesterday.setDate(yesterday.getDate() - 1);
    return (
      date.getFullYear() === yesterday.getFullYear() &&
      date.getMonth() === yesterday.getMonth() &&
      date.getDate() === yesterday.getDate()
    );
  }

  /**
   * 智能格式化日期时间
   * 今天显示时间，昨天显示"昨天"，更早显示日期
   * 
   * @param dateStr 日期字符串或 Date 对象
   * @returns 格式化后的字符串
   * 
   * @example
   * DateHelper.formatSmart('2024-01-01 12:00:00') // 今天: '12:00', 昨天: '昨天 12:00', 更早: '01-01'
   */
  static formatSmart(dateStr: string | Date): string {
    if (this.isToday(dateStr)) {
      return this.formatTime(dateStr).substring(0, 5); // HH:mm
    }
    if (this.isYesterday(dateStr)) {
      return '昨天 ' + this.formatTime(dateStr).substring(0, 5);
    }
    return this.formatDate(dateStr).substring(5); // MM-DD
  }
}
