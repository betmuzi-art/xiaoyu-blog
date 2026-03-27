package com.xiao.yu.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SafeUrlUtilsTest {

    @Test
    void keepsRelativeAndHttpsUrls() {
        assertEquals("/uploads/demo.png", SafeUrlUtils.normalizeHttpOrRelativeUrl("/uploads/demo.png"));
        assertEquals("images/demo.png", SafeUrlUtils.normalizeHttpOrRelativeUrl("images/demo.png"));
        assertEquals("https://cdn.example.com/a.png", SafeUrlUtils.normalizeHttpOrRelativeUrl("https://cdn.example.com/a.png"));
    }

    @Test
    void blocksDangerousAndProtocolRelativeUrls() {
        assertEquals(null, SafeUrlUtils.normalizeHttpOrRelativeUrl("javascript:alert(1)"));
        assertEquals(null, SafeUrlUtils.normalizeHttpOrRelativeUrl("data:image/svg+xml;base64,PHN2Zw=="));
        assertEquals(null, SafeUrlUtils.normalizeHttpOrRelativeUrl("//evil.example.com/a.png"));
    }

    @Test
    void blankOrSafeCheckDistinguishesUnsafeInput() {
        assertTrue(SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl(null));
        assertTrue(SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl("  "));
        assertTrue(SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl("/uploads/avatar.png"));
        assertFalse(SafeUrlUtils.isBlankOrSafeHttpOrRelativeUrl("javascript:alert(1)"));
    }
}
