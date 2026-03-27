package com.xiao.yu.common.utils;

import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 敏感词过滤工具类 (DFA算法)
 */
@Slf4j
public class SensitiveWordUtil {

    private static final String CONFIG_SPLIT_REGEX = "[\\r\\n,，;；]+";
    private static final char DEFAULT_REPLACEMENT = '*';

    // 默认敏感词库
    private static final Set<String> DEFAULT_SENSITIVE_WORDS = new LinkedHashSet<>(Arrays.asList(
            "暴力", "血腥", "色情", "赌博", "炸药", "枪支"));

    private static volatile String cachedConfigSignature = "__default__";

    private static volatile Map<Object, Object> sensitiveWordMap = buildSensitiveWordMap(DEFAULT_SENSITIVE_WORDS);

    // 静态初始化块
    static {
        log.info("敏感词库初始化完成, 共 {} 个词条", DEFAULT_SENSITIVE_WORDS.size());
    }

    /**
     * 初始化DFA敏感词库
     */
    @SuppressWarnings("unchecked")
    private static Map<Object, Object> buildSensitiveWordMap(Set<String> keyWordSet) {
        Map<Object, Object> wordMap = new HashMap<>(keyWordSet.size());
        Map<Object, Object> nowMap;
        for (String key : keyWordSet) {
            nowMap = wordMap;
            for (int i = 0; i < key.length(); i++) {
                char keyChar = key.charAt(i);
                Object nextNode = nowMap.get(keyChar);
                if (nextNode != null) {
                    nowMap = (Map<Object, Object>) nextNode;
                } else {
                    Map<Object, Object> newWorMap = new HashMap<>();
                    newWorMap.put("isEnd", "0");
                    nowMap.put(keyChar, newWorMap);
                    nowMap = newWorMap;
                }
                if (i == key.length() - 1) {
                    nowMap.put("isEnd", "1");
                }
            }
        }
        return wordMap;
    }

    /**
     * 检查是否有敏感词
     */
    public static boolean contains(String text) {
        return contains(text, null);
    }

    /**
     * 使用默认敏感词 + 自定义敏感词检查文本
     */
    public static boolean contains(String text, String customWords) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }

        Map<Object, Object> wordMap = resolveSensitiveWordMap(customWords);
        for (int i = 0; i < text.length(); i++) {
            int length = checkSensitiveWord(text, i, wordMap);
            if (length > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 批量检查多个文本字段是否包含敏感词
     */
    public static boolean containsAny(String customWords, String... texts) {
        if (texts == null || texts.length == 0) {
            return false;
        }
        for (String text : texts) {
            if (contains(text, customWords)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 使用 * 替换文本中的敏感词
     */
    public static String replace(String text, String customWords) {
        return replace(text, customWords, DEFAULT_REPLACEMENT);
    }

    /**
     * 使用配置字符串中的首个字符替换文本中的敏感词，空值时默认使用 *
     */
    public static String replace(String text, String customWords, String replacement) {
        return replace(text, customWords, parseReplacementChar(replacement));
    }

    /**
     * 使用指定字符替换文本中的敏感词
     */
    public static String replace(String text, String customWords, char replacement) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        Map<Object, Object> wordMap = resolveSensitiveWordMap(customWords);
        StringBuilder sanitized = new StringBuilder(text);
        int index = 0;
        while (index < text.length()) {
            int length = checkSensitiveWord(text, index, wordMap);
            if (length > 0) {
                for (int i = 0; i < length; i++) {
                    sanitized.setCharAt(index + i, replacement);
                }
                index += length;
                continue;
            }
            index++;
        }
        return sanitized.toString();
    }

    /**
     * 从配置字符串中解析替换字符，未配置时默认返回 *
     */
    public static char parseReplacementChar(String replacement) {
        if (replacement == null || replacement.isBlank()) {
            return DEFAULT_REPLACEMENT;
        }
        return replacement.charAt(0);
    }

    private static Map<Object, Object> resolveSensitiveWordMap(String customWords) {
        String signature = buildConfigSignature(customWords);
        if (Objects.equals(cachedConfigSignature, signature) && sensitiveWordMap != null) {
            return sensitiveWordMap;
        }

        synchronized (SensitiveWordUtil.class) {
            if (!Objects.equals(cachedConfigSignature, signature) || sensitiveWordMap == null) {
                Set<String> wordSet = buildWordSet(customWords);
                sensitiveWordMap = buildSensitiveWordMap(wordSet);
                cachedConfigSignature = signature;
                log.info("敏感词库已刷新, 共 {} 个词条", wordSet.size());
            }
            return sensitiveWordMap;
        }
    }

    private static Set<String> buildWordSet(String customWords) {
        LinkedHashSet<String> wordSet = new LinkedHashSet<>(DEFAULT_SENSITIVE_WORDS);
        if (customWords == null || customWords.isBlank()) {
            return wordSet;
        }

        Arrays.stream(customWords.split(CONFIG_SPLIT_REGEX))
                .map(String::trim)
                .filter(word -> !word.isEmpty())
                .forEach(wordSet::add);
        return wordSet;
    }

    private static String buildConfigSignature(String customWords) {
        if (customWords == null || customWords.isBlank()) {
            return "__default__";
        }

        return Arrays.stream(customWords.split(CONFIG_SPLIT_REGEX))
                .map(String::trim)
                .filter(word -> !word.isEmpty())
                .distinct()
                .sorted()
                .collect(Collectors.joining("|"));
    }

    /**
     * 检查敏感词长度
     */
    @SuppressWarnings("unchecked")
    private static int checkSensitiveWord(String txt, int beginIndex, Map<Object, Object> wordMap) {
        boolean flag = false;
        int matchFlag = 0;
        Map<Object, Object> nowMap = wordMap;
        for (int i = beginIndex; i < txt.length(); i++) {
            char word = txt.charAt(i);
            nowMap = (Map<Object, Object>) nowMap.get(word);
            if (nowMap != null) {
                matchFlag++;
                if ("1".equals(nowMap.get("isEnd"))) {
                    flag = true;
                }
            } else {
                break;
            }
        }
        if (!flag) {
            matchFlag = 0;
        }
        return matchFlag;
    }
}
