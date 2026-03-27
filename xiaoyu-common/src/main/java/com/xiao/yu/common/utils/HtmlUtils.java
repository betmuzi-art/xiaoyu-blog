package com.xiao.yu.common.utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;

/**
 * HTML 转义工具类
 * 用于防止 XSS 攻击
 */
public class HtmlUtils {

    private static final Document.OutputSettings PLAIN_TEXT_OUTPUT_SETTINGS =
            new Document.OutputSettings().prettyPrint(false);

    private HtmlUtils() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    /**
     * 转义 HTML 特殊字符
     *
     * @param input 原始字符串
     * @return 转义后的字符串
     */
    public static String escapeHtml(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        StringBuilder escaped = new StringBuilder(input.length() + 20);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '<':
                    escaped.append("&lt;");
                    break;
                case '>':
                    escaped.append("&gt;");
                    break;
                case '&':
                    escaped.append("&amp;");
                    break;
                case '"':
                    escaped.append("&quot;");
                    break;
                case '\'':
                    escaped.append("&#x27;");
                    break;
                case '/':
                    escaped.append("&#x2F;");
                    break;
                default:
                    escaped.append(c);
            }
        }
        return escaped.toString();
    }

    /**
     * 反转义 HTML 特殊字符
     *
     * @param input 转义后的字符串
     * @return 原始字符串
     */
    public static String unescapeHtml(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        return input
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#x27;", "'")
            .replace("&#x2F;", "/");
    }

    /**
     * 将富文本/HTML 输入清洗为安全纯文本。
     *
     * 适用于评论、聊天、留言等纯文本场景：
     * 1. 移除脚本和 HTML 标签
     * 2. 保留普通文本内容
     * 3. 尽量保留换行，避免把用户输入全部挤成一行
     *
     * @param input 原始输入
     * @return 安全纯文本
     */
    public static String sanitizePlainText(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        Document document = Jsoup.parseBodyFragment(input);
        document.outputSettings(PLAIN_TEXT_OUTPUT_SETTINGS);
        document.select("script, style, noscript, iframe, object, embed").remove();

        for (Element lineBreak : document.select("br")) {
            lineBreak.replaceWith(new TextNode("\n"));
        }

        String text = document.body().wholeText();
        return normalizeLineBreaks(text);
    }

    private static String normalizeLineBreaks(String input) {
        return input.replace("\r\n", "\n").replace('\r', '\n');
    }
}
