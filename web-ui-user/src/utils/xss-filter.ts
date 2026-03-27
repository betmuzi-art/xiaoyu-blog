/**
 * XSS 防护工具
 * 用于清理和转义用户输入，防止 XSS 攻击
 */

/**
 * HTML 转义映射
 */
const HTML_ESCAPE_MAP: Record<string, string> = {
  '&': '&amp;',
  '<': '&lt;',
  '>': '&gt;',
  '"': '&quot;',
  "'": '&#x27;',
  '/': '&#x2F;'
};

/**
 * HTML 反转义映射
 */
const HTML_UNESCAPE_MAP: Record<string, string> = {
  '&amp;': '&',
  '&lt;': '<',
  '&gt;': '>',
  '&quot;': '"',
  '&#x27;': "'",
  '&#x2F;': '/'
};

/**
 * 转义 HTML 特殊字符
 * @param text 原始文本
 * @returns 转义后的文本
 */
export function escapeHtml(text: string): string {
  if (!text) return '';
  
  return text.replace(/[&<>"'\/]/g, (char) => HTML_ESCAPE_MAP[char] || char);
}

/**
 * 反转义 HTML 特殊字符
 * @param text 转义后的文本
 * @returns 原始文本
 */
export function unescapeHtml(text: string): string {
  if (!text) return '';
  
  return text.replace(/&(amp|lt|gt|quot|#x27|#x2F);/g, (match) => HTML_UNESCAPE_MAP[match] || match);
}

/**
 * 移除 HTML 标签
 * @param html HTML 字符串
 * @returns 纯文本
 */
export function stripHtml(html: string): string {
  if (!html) return '';
  
  // 移除所有 HTML 标签
  return html.replace(/<[^>]*>/g, '');
}

/**
 * 清理消息内容（移除 HTML 标签并转义特殊字符）
 * @param content 消息内容
 * @returns 清理后的内容
 */
export function sanitizeMessage(content: string): string {
  if (!content) return '';
  
  // 1. 移除 HTML 标签
  let cleaned = stripHtml(content);
  
  // 2. 转义特殊字符
  cleaned = escapeHtml(cleaned);
  
  return cleaned;
}

/**
 * 清理 HTML（保留安全的标签）
 *
 * 安全加固：使用 DOMParser 替代 innerHTML，避免 XSS 风险
 *
 * @param html HTML 字符串
 * @param allowedTags 允许的标签列表
 * @returns 清理后的 HTML
 */
export function sanitizeHtml(html: string, allowedTags: string[] = ['b', 'i', 'em', 'strong', 'a']): string {
  if (!html) return '';

  // 使用 DOMParser 安全解析 HTML，避免 innerHTML 的 XSS 风险
  const parser = new DOMParser();
  const doc = parser.parseFromString(html, 'text/html');

  // 递归清理节点
  const cleanNode = (node: Node): Node | null => {
    if (node.nodeType === Node.TEXT_NODE) {
      return node.cloneNode(true);
    }

    if (node.nodeType === Node.ELEMENT_NODE) {
      const element = node as Element;
      const tagName = element.tagName.toLowerCase();

      // 检查标签是否允许
      if (!allowedTags.includes(tagName)) {
        // 不允许的标签，只保留文本内容
        const textNode = document.createTextNode(element.textContent || '');
        return textNode;
      }

      // 清理子节点
      const cleanedElement = document.createElement(tagName);
      Array.from(element.childNodes).forEach(child => {
        const cleanedChild = cleanNode(child);
        if (cleanedChild) {
          cleanedElement.appendChild(cleanedChild);
        }
      });

      // 只保留 href 属性（针对 a 标签）
      if (tagName === 'a' && element.hasAttribute('href')) {
        const href = element.getAttribute('href') || '';
        // 只允许 http/https 链接
        if (href.startsWith('http://') || href.startsWith('https://')) {
          cleanedElement.setAttribute('href', href);
          cleanedElement.setAttribute('target', '_blank');
          cleanedElement.setAttribute('rel', 'noopener noreferrer');
        }
      }

      return cleanedElement;
    }

    return null;
  };

  const cleanedDiv = document.createElement('div');
  Array.from(doc.body.childNodes).forEach(child => {
    const cleanedChild = cleanNode(child);
    if (cleanedChild) {
      cleanedDiv.appendChild(cleanedChild);
    }
  });

  return cleanedDiv.innerHTML;
}

/**
 * 验证 URL 是否安全
 * @param url URL 字符串
 * @returns true 如果 URL 安全
 */
export function isSafeUrl(url: string): boolean {
  if (!url) return false;
  
  // 只允许 http/https 协议
  const urlPattern = /^https?:\/\//i;
  
  // 禁止 javascript: 等危险协议
  const dangerousPattern = /^(javascript|data|vbscript):/i;
  
  return urlPattern.test(url) && !dangerousPattern.test(url);
}

/**
 * 清理 URL
 * @param url URL 字符串
 * @returns 清理后的 URL，如果不安全则返回 #
 */
export function sanitizeUrl(url: string): string {
  if (!url) return '#';
  
  return isSafeUrl(url) ? url : '#';
}

/**
 * 验证输入长度
 * @param input 输入内容
 * @param minLength 最小长度
 * @param maxLength 最大长度
 * @returns 验证结果
 */
export function validateLength(input: string, minLength: number, maxLength: number): {
  valid: boolean;
  message?: string;
} {
  if (!input) {
    return { valid: false, message: '内容不能为空' };
  }
  
  const length = input.length;
  
  if (length < minLength) {
    return { valid: false, message: `内容长度不能少于 ${minLength} 个字符` };
  }
  
  if (length > maxLength) {
    return { valid: false, message: `内容长度不能超过 ${maxLength} 个字符` };
  }
  
  return { valid: true };
}

/**
 * 检查是否包含危险字符
 * @param input 输入内容
 * @returns true 如果包含危险字符
 */
export function containsDangerousChars(input: string): boolean {
  if (!input) return false;
  
  // 检查是否包含 SQL 注入关键字
  const sqlPattern = /(\b(SELECT|INSERT|UPDATE|DELETE|DROP|CREATE|ALTER|EXEC|UNION|SCRIPT)\b)/i;
  
  // 检查是否包含 XSS 关键字
  const xssPattern = /(<script|<iframe|javascript:|onerror=|onload=)/i;
  
  return sqlPattern.test(input) || xssPattern.test(input);
}
