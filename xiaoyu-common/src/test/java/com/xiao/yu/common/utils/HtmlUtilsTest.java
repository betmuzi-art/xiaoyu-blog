package com.xiao.yu.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HtmlUtilsTest {

    @Test
    void sanitizePlainTextRemovesScriptsAndTagsButKeepsText() {
        String raw = "<script>alert(1)</script><p>Hello <b>World</b></p>";

        String sanitized = HtmlUtils.sanitizePlainText(raw);

        assertEquals("Hello World", sanitized);
    }

    @Test
    void sanitizePlainTextPreservesVisibleEscapedTextAndLineBreaks() {
        String raw = "&lt;b&gt;bold&lt;/b&gt;<br>line2";

        String sanitized = HtmlUtils.sanitizePlainText(raw);

        assertEquals("<b>bold</b>\nline2", sanitized);
    }

    @Test
    void sanitizePlainTextKeepsOrdinaryAngleBrackets() {
        String raw = "1 < 2\n3 > 2";

        String sanitized = HtmlUtils.sanitizePlainText(raw);

        assertEquals("1 < 2\n3 > 2", sanitized);
    }
}
