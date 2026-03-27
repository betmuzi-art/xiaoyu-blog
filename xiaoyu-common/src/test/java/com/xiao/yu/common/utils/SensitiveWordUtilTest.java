package com.xiao.yu.common.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SensitiveWordUtilTest {

    @Test
    void shouldUseConfiguredReplacementCharacter() {
        String result = SensitiveWordUtil.replace("这里有赌博内容", "", "#");

        assertEquals("这里有##内容", result);
    }

    @Test
    void shouldFallbackToDefaultReplacementWhenConfigIsBlank() {
        String result = SensitiveWordUtil.replace("这里有赌博内容", "", " ");

        assertEquals("这里有**内容", result);
    }

    @Test
    void shouldUseFirstCharacterWhenMultipleCharactersAreConfigured() {
        String result = SensitiveWordUtil.replace("这里有赌博内容", "", "XYZ");

        assertEquals("这里有XX内容", result);
    }
}
