package com.xiao.yu.ai.service;

import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.dto.AiAssistRequest;
import com.xiao.yu.ai.dto.AiAssistResponse;
import com.xiao.yu.common.enums.ErrorCode;
import com.xiao.yu.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI 写作助手：续写、润色、改标题、缩写、扩写、自定义。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAssistService {

    /** 送入模型的正文上限 */
    private static final int MAX_CONTENT_CHARS = 8000;

    private static final String BASE_RULE = """
            你是一名中文写作助手，服务对象是博客作者。
            硬性要求：
            1. 只返回处理后的正文内容，不要输出解释、前言、道歉或 Markdown 代码围栏包裹全文。
            2. 保持原文的技术准确性与事实，不得编造数据、链接或引用。
            3. 保持与原文一致的 Markdown 语法风格（标题层级、列表符号、代码块语言标记）。
            4. 使用中文书面语，语气自然，不使用夸张营销词汇。
            """;

    private final OpenAiCompatibleClient aiClient;
    private final AiConfig aiConfig;
    private final AiGuard aiGuard;

    /**
     * 执行写作辅助动作。
     */
    public AiAssistResponse assist(AiAssistRequest request) {
        aiGuard.assertFeature(aiConfig.isWritingAssistEnabled(), "写作助手");
        aiGuard.assertAvailable();

        String action = request.getAction() == null ? "" : request.getAction().trim().toLowerCase();
        String title = request.getTitle() == null ? "" : request.getTitle().trim();
        String content = request.getContent() == null ? "" : request.getContent();

        if (content.length() > MAX_CONTENT_CHARS) {
            content = content.substring(0, MAX_CONTENT_CHARS);
        }

        String instruction = buildInstruction(action, title, content, request.getInstruction());
        OpenAiCompatibleClient.ChatResult result = aiClient.chat(BASE_RULE, instruction);

        return AiAssistResponse.builder()
                .action(action)
                .result(stripWrapper(result.content()))
                .model(result.model())
                .elapsedMs(result.elapsedMs())
                .build();
    }

    /** 按动作组装面向模型的指令 */
    private String buildInstruction(String action, String title, String content, String extraInstruction) {
        return switch (action) {
            case "continue" -> {
                requireContent(content);
                yield "请接着下面这段文章的结尾继续写下去，续写 300 字左右，衔接自然，不要重复已有内容，不要另起标题。\n\n"
                        + "标题：" + blankToPlaceholder(title) + "\n\n已有正文：\n" + content;
            }
            case "polish" -> {
                requireContent(content);
                yield "请润色下面这段文章内容：修正语病与标点，让表达更通顺专业，不改变原意与结构，不要增减事实信息。\n\n"
                        + "标题：" + blankToPlaceholder(title) + "\n\n正文：\n" + content;
            }
            case "rewrite_title" -> {
                requireContent(title);
                yield "请为下面这篇文章重新起 5 个中文标题，每个一行，不要编号，不要解释。"
                        + "要求准确概括主题、避免标题党、长度 8-24 字。\n\n"
                        + "原标题：" + title + "\n\n正文摘要：\n" + headOf(content, 1500);
            }
            case "shorten" -> {
                requireContent(content);
                yield "请把下面这段内容压缩到原文的一半左右，保留关键信息与结论，不要丢失技术细节要点。\n\n"
                        + "标题：" + blankToPlaceholder(title) + "\n\n正文：\n" + content;
            }
            case "expand" -> {
                requireContent(content);
                yield "请把下面这段内容适当扩写，补充必要的背景、示例或解释，使其更完整易懂，篇幅约为原文的 1.5-2 倍，不要编造事实。\n\n"
                        + "标题：" + blankToPlaceholder(title) + "\n\n正文：\n" + content;
            }
            case "custom" -> {
                if (extraInstruction == null || extraInstruction.isBlank()) {
                    throw new BusinessException(ErrorCode.AI_INVALID_INPUT, "自定义指令不能为空");
                }
                yield "用户指令：" + extraInstruction.trim()
                        + "\n\n标题：" + blankToPlaceholder(title)
                        + "\n\n正文：\n" + (content.isBlank() ? "（无正文）" : content);
            }
            default -> throw new BusinessException(ErrorCode.AI_INVALID_INPUT,
                    "不支持的写作动作：" + action);
        };
    }

    private void requireContent(String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.AI_INVALID_INPUT, "正文内容不能为空");
        }
    }

    private String blankToPlaceholder(String text) {
        return text == null || text.isBlank() ? "（未提供）" : text;
    }

    private String headOf(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    /** 兜底剥掉模型偶尔加上的 ``` 包裹 */
    private String stripWrapper(String text) {
        if (text == null) {
            return "";
        }
        String result = text.trim();
        if (result.startsWith("```")) {
            int firstNewline = result.indexOf('\n');
            int fenceEnd = result.lastIndexOf("```");
            if (firstNewline > 0 && fenceEnd > firstNewline) {
                result = result.substring(firstNewline + 1, fenceEnd).trim();
            }
        }
        return result;
    }
}
