package com.xiao.yu.common.utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

import java.util.Locale;
import java.util.Set;

/**
 * 文章富文本白名单清洗工具。
 *
 * 目标：
 * 1. 保留 Markdown 文章常见展示标签（标题、列表、图片、代码块、表格等）
 * 2. 去除脚本、事件处理器、危险协议等 XSS 载荷
 * 3. 允许保留站内相对链接和上传资源路径
 */
public final class ArticleHtmlSanitizer {

    private static final Set<String> SAFE_LINK_PROTOCOLS = Set.of("http", "https", "mailto");
    private static final Set<String> SAFE_IMAGE_PROTOCOLS = Set.of("http", "https");
    private static final Safelist ARTICLE_SAFE_LIST = buildSafelist();
    private static final Document.OutputSettings OUTPUT_SETTINGS = new Document.OutputSettings()
            .prettyPrint(false);

    private ArticleHtmlSanitizer() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    public static String sanitize(String html) {
        if (html == null) {
            return null;
        }
        if (html.isBlank()) {
            return "";
        }
        String cleanedHtml = Jsoup.clean(html, "", ARTICLE_SAFE_LIST, OUTPUT_SETTINGS);
        Document document = Jsoup.parseBodyFragment(cleanedHtml);
        document.outputSettings(OUTPUT_SETTINGS);

        sanitizeUrlAttributes(document);
        sanitizeInputElements(document);

        return document.body().html().trim();
    }

    private static Safelist buildSafelist() {
        Safelist safelist = Safelist.relaxed()
                .addTags("hr", "input")
                .addAttributes("code", "class")
                .addAttributes("pre", "class")
                .addAttributes("span", "class")
                .addAttributes("input", "type", "checked", "disabled")
                .addAttributes("a", "target", "rel")
                .addAttributes("img", "loading")
                .addEnforcedAttribute("a", "rel", "nofollow noopener noreferrer")
                .removeProtocols("a", "href", "ftp", "http", "https", "mailto")
                .removeProtocols("img", "src", "http", "https")
                .preserveRelativeLinks(true);
        return safelist;
    }

    private static void sanitizeUrlAttributes(Document document) {
        for (Element element : document.select("a[href]")) {
            sanitizeUrlAttribute(element, "href", SAFE_LINK_PROTOCOLS);
        }
        for (Element element : document.select("img[src]")) {
            sanitizeUrlAttribute(element, "src", SAFE_IMAGE_PROTOCOLS);
        }
    }

    private static void sanitizeInputElements(Document document) {
        for (Element element : document.select("input")) {
            String type = element.attr("type");
            if (!"checkbox".equalsIgnoreCase(type)) {
                element.remove();
                continue;
            }
            element.attr("type", "checkbox");
        }
    }

    private static void sanitizeUrlAttribute(Element element, String attributeName, Set<String> allowedProtocols) {
        String rawValue = element.attr(attributeName);
        if (!isSafeUrl(rawValue, allowedProtocols)) {
            element.removeAttr(attributeName);
        }
    }

    private static boolean isSafeUrl(String rawValue, Set<String> allowedProtocols) {
        if (rawValue == null) {
            return false;
        }
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) {
            return false;
        }

        String normalized = stripInvisibleCharacters(trimmed);
        if (normalized.isEmpty()) {
            return false;
        }
        if (isRelativeUrl(trimmed, normalized)) {
            return true;
        }

        String scheme = extractScheme(normalized);
        return scheme != null && allowedProtocols.contains(scheme.toLowerCase(Locale.ROOT));
    }

    private static boolean isRelativeUrl(String rawValue, String normalized) {
        if (rawValue.startsWith("//") || normalized.startsWith("//")) {
            return false;
        }
        if (rawValue.startsWith("/") || rawValue.startsWith("./") || rawValue.startsWith("../")
                || rawValue.startsWith("?") || rawValue.startsWith("#")) {
            return true;
        }
        return extractScheme(normalized) == null && !normalized.contains(":");
    }

    private static String extractScheme(String value) {
        int colonIndex = value.indexOf(':');
        if (colonIndex <= 0) {
            return null;
        }
        if (!Character.isLetter(value.charAt(0))) {
            return null;
        }
        for (int i = 1; i < colonIndex; i++) {
            char current = value.charAt(i);
            boolean valid = Character.isLetterOrDigit(current) || current == '+' || current == '-' || current == '.';
            if (!valid) {
                return null;
            }
        }
        return value.substring(0, colonIndex);
    }

    private static String stripInvisibleCharacters(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (Character.isWhitespace(current) || Character.isISOControl(current)) {
                continue;
            }
            builder.append(current);
        }
        return builder.toString();
    }
}
