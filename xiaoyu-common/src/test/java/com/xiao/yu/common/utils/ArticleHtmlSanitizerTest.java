package com.xiao.yu.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArticleHtmlSanitizerTest {

    @Test
    void removesScriptsAndInlineEventHandlers() {
        String raw = "<p onclick=\"alert(1)\">hello</p><script>alert(1)</script>"
                + "<img src=\"/uploads/demo.png\" onerror=\"alert(1)\">";

        String sanitized = ArticleHtmlSanitizer.sanitize(raw);

        assertTrue(sanitized.contains("<p>hello</p>"));
        assertTrue(sanitized.contains("src=\"/uploads/demo.png\""));
        assertFalse(sanitized.contains("onclick"));
        assertFalse(sanitized.contains("onerror"));
        assertFalse(sanitized.contains("<script"));
    }

    @Test
    void blocksDangerousProtocolsButKeepsRelativeLinks() {
        String raw = "<p><a href=\"javascript:alert(1)\">bad</a>"
                + "<a href=\"/blog/article/1\">good</a></p>";

        String sanitized = ArticleHtmlSanitizer.sanitize(raw);

        assertTrue(sanitized.contains(">bad</a>") || sanitized.contains(">bad</p>") || sanitized.contains(">bad<"));
        assertTrue(sanitized.contains("href=\"/blog/article/1\""));
        assertFalse(sanitized.contains("javascript:"));
    }

    @Test
    void keepsRelativeImagesButBlocksProtocolRelativeAndDataUris() {
        String raw = "<p><img src=\"images/demo.png\">"
                + "<img src=\"//cdn.evil.test/poc.png\">"
                + "<img src=\"data:image/svg+xml;base64,PHN2Zz48L3N2Zz4=\">"
                + "<a href=\"../article/2\">next</a></p>";

        String sanitized = ArticleHtmlSanitizer.sanitize(raw);

        assertTrue(sanitized.contains("src=\"images/demo.png\""));
        assertTrue(sanitized.contains("href=\"../article/2\""));
        assertFalse(sanitized.contains("//cdn.evil.test"));
        assertFalse(sanitized.contains("data:image"));
    }

    @Test
    void onlyAllowsCheckboxInputs() {
        String raw = "<ul><li><input type=\"checkbox\" checked disabled>done</li>"
                + "<li><input type=\"text\" value=\"steal\"></li></ul>";

        String sanitized = ArticleHtmlSanitizer.sanitize(raw);

        assertTrue(sanitized.contains("<input type=\"checkbox\" checked disabled>"));
        assertFalse(sanitized.contains("type=\"text\""));
        assertFalse(sanitized.contains("value=\"steal\""));
    }

    @Test
    void keepsCommonMarkdownRichTextStructure() {
        String raw = "<pre><code class=\"language-java\">System.out.println(1);</code></pre>"
                + "<table><thead><tr><th>A</th></tr></thead><tbody><tr><td>B</td></tr></tbody></table>"
                + "<ul><li><input type=\"checkbox\" checked disabled>done</li></ul>";

        String sanitized = ArticleHtmlSanitizer.sanitize(raw);

        assertTrue(sanitized.contains("<code class=\"language-java\">"));
        assertTrue(sanitized.contains("<table>"));
        assertTrue(sanitized.contains("type=\"checkbox\""));
        assertTrue(sanitized.contains("checked"));
        assertTrue(sanitized.contains("disabled"));
    }
}
