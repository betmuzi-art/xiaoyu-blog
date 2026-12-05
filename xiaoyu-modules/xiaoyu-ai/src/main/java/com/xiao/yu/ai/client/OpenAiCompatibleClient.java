package com.xiao.yu.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI 兼容协议客户端。
 *
 * <p>对接 /chat/completions 与 /embeddings 两个端点，默认指向 DeepSeek。
 * 更换供应商只需改 sys_config 中的 baseUrl 与 model，无需改动代码。
 *
 * <p>使用 JDK 自带的 java.net.http.HttpClient，避免引入额外依赖。
 */
@Slf4j
@Component
public class OpenAiCompatibleClient {

    private static final String CHAT_PATH = "/chat/completions";
    private static final String EMBEDDING_PATH = "/embeddings";

    /** 单轮对话角色常量 */
    public enum Role {
        SYSTEM("system"),
        USER("user"),
        ASSISTANT("assistant");

        private final String value;

        Role(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }
    }

    /** 一条对话消息 */
    public record Message(Role role, String content) {
        public static Message system(String content) {
            return new Message(Role.SYSTEM, content);
        }

        public static Message user(String content) {
            return new Message(Role.USER, content);
        }

        public static Message assistant(String content) {
            return new Message(Role.ASSISTANT, content);
        }
    }

    /** 对话补全结果 */
    public record ChatResult(String content, String model, long elapsedMs, int promptTokens, int completionTokens) {
    }

    /** 向量化结果 */
    public record EmbeddingResult(List<float[]> vectors, String model, long elapsedMs) {
    }

    private final AiConfig aiConfig;
    private final ObjectMapper objectMapper;

    public OpenAiCompatibleClient(AiConfig aiConfig, ObjectMapper objectMapper) {
        this.aiConfig = aiConfig;
        this.objectMapper = objectMapper;
    }

    /**
     * 发起一次对话补全。
     *
     * @param messages    完整消息列表（含 system）
     * @param temperature 采样温度，null 时取配置值
     * @param maxTokens   输出上限，null 时取配置值
     * @return 补全结果
     */
    public ChatResult chat(List<Message> messages, Double temperature, Integer maxTokens) {
        assertAvailable();
        if (messages == null || messages.isEmpty()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT);
        }

        long start = System.currentTimeMillis();
        int timeout = aiConfig.getTimeoutSeconds();

        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", aiConfig.getModel());
        body.put("temperature", temperature != null ? temperature : aiConfig.getTemperature());
        body.put("max_tokens", maxTokens != null ? maxTokens : aiConfig.getMaxTokens());
        body.put("stream", false);

        ArrayNode messageArray = body.putArray("messages");
        for (Message message : messages) {
            ObjectNode item = messageArray.addObject();
            item.put("role", message.role().getValue());
            item.put("content", message.content() == null ? "" : message.content());
        }

        JsonNode response = post(CHAT_PATH, body, timeout);

        JsonNode choices = response.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            log.error("[AiClient] 响应缺少 choices: {}", abbreviate(response.toString(), 500));
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "AI 返回内容为空");
        }
        String content = choices.get(0).path("message").path("content").asText("");
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "AI 返回内容为空");
        }

        JsonNode usage = response.path("usage");
        String model = response.path("model").asText(aiConfig.getModel());
        long elapsed = System.currentTimeMillis() - start;
        log.info("[AiClient] 对话完成: model={}, 耗时={}ms, tokens=入{}/出{}",
                model, elapsed, usage.path("prompt_tokens").asInt(0), usage.path("completion_tokens").asInt(0));

        return new ChatResult(content.trim(), model, elapsed,
                usage.path("prompt_tokens").asInt(0), usage.path("completion_tokens").asInt(0));
    }

    /** 便捷方法：单条 system + 单条 user 的对话（使用配置默认参数） */
    public ChatResult chat(String systemPrompt, String userPrompt) {
        return chat(systemPrompt, userPrompt, null, null);
    }

    /** 便捷方法：单条 system + 单条 user 的对话，可覆盖采样参数 */
    public ChatResult chat(String systemPrompt, String userPrompt, Double temperature, Integer maxTokens) {
        List<Message> messages = new ArrayList<>(2);
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Message.system(systemPrompt));
        }
        messages.add(Message.user(userPrompt));
        return chat(messages, temperature, maxTokens);
    }

    /**
     * 批量向量化。
     *
     * <p>调用方需保证已配置 embeddingModel；未配置时抛出明确的业务异常，
     * 由上层决定降级策略。
     */
    public EmbeddingResult embed(List<String> inputs) {
        assertAvailable();
        String embeddingModel = aiConfig.getEmbeddingModel();
        if (embeddingModel == null || embeddingModel.isBlank()) {
            throw new BusinessException(ErrorCode.AI_NOT_CONFIGURED, "未配置向量模型");
        }
        if (inputs == null || inputs.isEmpty()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT);
        }

        long start = System.currentTimeMillis();
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", embeddingModel);
        ArrayNode inputArray = body.putArray("input");
        inputs.forEach(inputArray::add);

        JsonNode response = post(EMBEDDING_PATH, body, aiConfig.getTimeoutSeconds());

        JsonNode data = response.path("data");
        if (!data.isArray() || data.isEmpty()) {
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "向量化返回结果为空");
        }

        List<float[]> vectors = new ArrayList<>(data.size());
        for (JsonNode item : data) {
            JsonNode embedding = item.path("embedding");
            if (!embedding.isArray()) {
                throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "向量化返回格式不合法");
            }
            float[] vector = new float[embedding.size()];
            for (int i = 0; i < embedding.size(); i++) {
                vector[i] = (float) embedding.get(i).asDouble();
            }
            vectors.add(vector);
        }

        long elapsed = System.currentTimeMillis() - start;
        log.info("[AiClient] 向量化完成: model={}, 条数={}, 维度={}, 耗时={}ms",
                embeddingModel, vectors.size(), vectors.isEmpty() ? 0 : vectors.get(0).length, elapsed);
        return new EmbeddingResult(vectors, embeddingModel, elapsed);
    }

    /** 校验可用性：总开关 + 密钥，给出可操作的错误提示 */
    private void assertAvailable() {
        if (!aiConfig.isEnabled()) {
            throw new BusinessException(ErrorCode.AI_DISABLED);
        }
        if (!aiConfig.isConfigured()) {
            throw new BusinessException(ErrorCode.AI_NOT_CONFIGURED);
        }
    }

    /** 统一的 HTTP 提交与错误翻译 */
    private JsonNode post(String path, ObjectNode body, int timeoutSeconds) {
        String url = aiConfig.getBaseUrl() + path;
        String requestJson;
        try {
            requestJson = objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "构造 AI 请求失败", e);
        }

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(10, timeoutSeconds)))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + aiConfig.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(requestJson, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.net.http.HttpTimeoutException e) {
            log.warn("[AiClient] 请求超时: url={}, timeout={}s", url, timeoutSeconds);
            throw new BusinessException(ErrorCode.AI_TIMEOUT, "AI 服务响应超时，请稍后重试", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "AI 请求被中断", e);
        } catch (Exception e) {
            log.error("[AiClient] 请求异常: url={}", url, e);
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "无法连接 AI 服务，请检查网络与接口地址", e);
        }

        int status = response.statusCode();
        String responseBody = response.body();
        if (status < 200 || status >= 300) {
            // 密钥错误单独提示，便于后台排障
            String hint = status == 401 || status == 403
                    ? "API Key 无效或无权限"
                    : "AI 服务返回错误(HTTP " + status + ")";
            log.error("[AiClient] 接口返回异常: status={}, body={}", status, abbreviate(responseBody, 500));
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, hint);
        }

        try {
            return objectMapper.readTree(responseBody);
        } catch (Exception e) {
            log.error("[AiClient] 响应解析失败: body={}", abbreviate(responseBody, 500), e);
            throw new BusinessException(ErrorCode.AI_REQUEST_FAILED, "AI 响应解析失败", e);
        }
    }

    /** 日志截断，避免超长响应刷屏 */
    private String abbreviate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "...";
    }
}
