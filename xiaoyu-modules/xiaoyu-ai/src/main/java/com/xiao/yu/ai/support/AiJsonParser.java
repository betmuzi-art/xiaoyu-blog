package com.xiao.yu.ai.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

/**
 * 模型输出的 JSON 容错解析。
 *
 * <p>大模型经常把 JSON 包在 ```json 代码围栏里，或在前后附带说明文字，
 * 直接反序列化会失败。这里做渐进式剥离，尽量拿到可用的 JSON 节点。
 */
@Slf4j
public final class AiJsonParser {

    private AiJsonParser() {
    }

    /**
     * 从模型输出中解析出 JSON 对象。
     *
     * @param raw          模型原始输出
     * @param objectMapper Jackson 实例
     * @return 解析成功返回节点，失败返回 null（由调用方走兜底逻辑）
     */
    public static JsonNode parseObject(String raw, ObjectMapper objectMapper) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = stripCodeFence(raw.trim());

        JsonNode direct = tryParse(text, objectMapper);
        if (direct != null && direct.isObject()) {
            return direct;
        }

        // 兜底：截取第一个 { 到最后一个 } 之间的内容
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            JsonNode sliced = tryParse(text.substring(start, end + 1), objectMapper);
            if (sliced != null && sliced.isObject()) {
                return sliced;
            }
        }

        log.warn("[AiJsonParser] 无法从模型输出中解析 JSON，原文前 200 字: {}",
                text.length() > 200 ? text.substring(0, 200) : text);
        return null;
    }

    /** 去掉 ```json ... ``` 围栏 */
    private static String stripCodeFence(String text) {
        String result = text;
        if (result.startsWith("```")) {
            int firstNewline = result.indexOf('\n');
            if (firstNewline > 0) {
                result = result.substring(firstNewline + 1);
            }
            int fenceEnd = result.lastIndexOf("```");
            if (fenceEnd >= 0) {
                result = result.substring(0, fenceEnd);
            }
        }
        return result.trim();
    }

    private static JsonNode tryParse(String text, ObjectMapper objectMapper) {
        try {
            return objectMapper.readTree(text);
        } catch (Exception e) {
            return null;
        }
    }
}
