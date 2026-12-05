package com.xiao.yu.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiao.yu.ai.client.OpenAiCompatibleClient;
import com.xiao.yu.ai.config.AiConfig;
import com.xiao.yu.ai.support.VectorCodec;
import com.xiao.yu.content.entity.Article;
import com.xiao.yu.content.mapper.ArticleMapper;
import com.xiao.yu.framework.utils.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * RAG 检索服务。
 *
 * <p>检索分两阶段：
 * <ol>
 *   <li>候选筛选：用关键词把文章范围收敛到少量候选，避免全库向量化。</li>
 *   <li>精排：配置了向量模型时按余弦相似度重排；否则用词频打分。</li>
 * </ol>
 *
 * <p>切片向量写入 Redis 缓存，key 由文章 ID + 切片序号 + 内容哈希组成，
 * 文章内容变化会自然失效，无需手动清理。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiRetrievalService {

    /** 单个切片的最大字符数，兼顾上下文完整性与 token 成本 */
    private static final int CHUNK_SIZE = 600;

    /** 切片之间的重叠字符数，避免语义被硬切断 */
    private static final int CHUNK_OVERLAP = 80;

    /** 候选文章上限 */
    private static final int MAX_CANDIDATES = 20;

    /** 单次请求最多向量化的切片数，控制延迟与费用 */
    private static final int MAX_EMBED_CHUNKS = 30;

    /** 引用片段长度 */
    private static final int SNIPPET_LENGTH = 180;

    /** 相似度阈值，低于该值视为不相关 */
    private static final double MIN_VECTOR_SCORE = 0.15;

    /** 切片向量缓存 TTL：1 天 */
    private static final long VECTOR_CACHE_TTL = 24 * 60 * 60L;

    private static final String VECTOR_KEY_PREFIX = "ai:embed:chunk:";

    private final ArticleMapper articleMapper;
    private final AiConfig aiConfig;
    private final OpenAiCompatibleClient aiClient;
    private final RedisUtil redisUtil;

    /**
     * 检索与问题相关的文章片段。
     *
     * @param question 用户问题
     * @param topK     期望返回片段数
     * @return 命中结果，附带实际使用的检索模式
     */
    public RetrievalResult retrieve(String question, int topK) {
        List<Article> candidates = loadCandidateArticles(question);
        if (candidates.isEmpty()) {
            return new RetrievalResult(List.of(), "keyword");
        }

        if (aiConfig.isEmbeddingEnabled()) {
            try {
                List<Hit> vectorHits = retrieveByVector(question, candidates, topK);
                if (!vectorHits.isEmpty()) {
                    return new RetrievalResult(vectorHits, "vector");
                }
                log.info("[AiRetrieval] 向量检索无有效命中，降级为关键词检索");
            } catch (Exception e) {
                log.warn("[AiRetrieval] 向量检索失败，降级为关键词检索: {}", e.getMessage());
            }
        }

        return new RetrievalResult(retrieveByKeyword(candidates, question, topK), "keyword");
    }

    /**
     * 加载候选文章。
     *
     * <p>优先按关键词缩小范围；无命中时取最近发布的一批文章兜底。
     */
    private List<Article> loadCandidateArticles(String question) {
        List<Article> byKeyword = queryByKeyword(question, MAX_CANDIDATES);
        if (!byKeyword.isEmpty()) {
            return byKeyword;
        }
        return articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, 1)
                .orderByDesc(Article::getCreateTime)
                .last("LIMIT " + MAX_CANDIDATES));
    }

    /** 按标题/摘要/正文做粗筛 */
    private List<Article> queryByKeyword(String question, int limit) {
        List<String> terms = extractTerms(question);
        if (terms.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>().eq(Article::getStatus, 1);
        wrapper.and(w -> {
            for (String term : terms) {
                w.or(inner -> inner.like(Article::getTitle, term)
                        .or().like(Article::getSummary, term)
                        .or().like(Article::getContentMd, term));
            }
        });
        wrapper.orderByDesc(Article::getCreateTime).last("LIMIT " + limit);
        return articleMapper.selectList(wrapper);
    }

    /** 向量检索：对候选切片做余弦相似度排序 */
    private List<Hit> retrieveByVector(String question, List<Article> candidates, int topK) {
        List<float[]> queryVectors = aiClient.embed(List.of(question)).vectors();
        if (queryVectors.isEmpty()) {
            return List.of();
        }
        float[] queryVector = queryVectors.get(0);

        // 先收集切片，总量受 MAX_EMBED_CHUNKS 限制
        List<Chunk> chunks = new ArrayList<>();
        for (Article article : candidates) {
            List<String> pieces = splitChunks(article.getContentMd());
            for (int i = 0; i < pieces.size() && chunks.size() < MAX_EMBED_CHUNKS; i++) {
                chunks.add(new Chunk(article.getId(), article.getTitle(), i, pieces.get(i)));
            }
        }
        if (chunks.isEmpty()) {
            return List.of();
        }

        List<Hit> hits = new ArrayList<>();
        for (Chunk chunk : chunks) {
            float[] vector = embeddingOf(chunk);
            if (vector == null) {
                continue;
            }
            double score = VectorCodec.cosine(queryVector, vector);
            if (score >= MIN_VECTOR_SCORE) {
                hits.add(new Hit(chunk.articleId(), chunk.title(), snippet(chunk.text()), score));
            }
        }
        return topHits(hits, topK);
    }

    /** 取切片向量，优先命中 Redis 缓存 */
    private float[] embeddingOf(Chunk chunk) {
        String cacheKey = VECTOR_KEY_PREFIX + chunk.articleId() + ":" + chunk.index()
                + ":" + Integer.toHexString(chunk.text().hashCode());

        try {
            float[] cached = VectorCodec.decode(redisUtil.getString(cacheKey));
            if (cached != null) {
                return cached;
            }
        } catch (Exception e) {
            log.debug("[AiRetrieval] 读取向量缓存失败: {}", e.getMessage());
        }

        try {
            List<float[]> vectors = aiClient.embed(List.of(chunk.text())).vectors();
            if (vectors.isEmpty()) {
                return null;
            }
            float[] vector = vectors.get(0);
            try {
                redisUtil.setString(cacheKey, VectorCodec.encode(vector), VECTOR_CACHE_TTL);
            } catch (Exception e) {
                log.debug("[AiRetrieval] 写入向量缓存失败: {}", e.getMessage());
            }
            return vector;
        } catch (Exception e) {
            log.warn("[AiRetrieval] 切片向量化失败: articleId={}, {}", chunk.articleId(), e.getMessage());
            return null;
        }
    }

    /** 关键词检索：标题命中加权，正文命中按词频累加 */
    private List<Hit> retrieveByKeyword(List<Article> candidates, String question, int topK) {
        List<String> terms = extractTerms(question);
        List<Hit> hits = new ArrayList<>();
        for (Article article : candidates) {
            String title = safe(article.getTitle());
            String haystack = (title + "\n" + safe(article.getSummary()) + "\n" + safe(article.getContentMd()))
                    .toLowerCase();
            double score = 0d;
            for (String term : terms) {
                String needle = term.toLowerCase();
                if (title.toLowerCase().contains(needle)) {
                    score += 2.0d;
                }
                score += Math.min(countOccurrences(haystack, needle), 5) * 0.2d;
            }
            if (score > 0) {
                String matched = bestMatchingChunk(article.getContentMd(), terms);
                hits.add(new Hit(article.getId(), title, snippet(matched), normalizeScore(score)));
            }
        }
        return topHits(hits, topK);
    }

    /** 取相似度最高的若干条，同文章只保留最高分片段 */
    private List<Hit> topHits(List<Hit> hits, int topK) {
        Set<Long> seen = new HashSet<>();
        Predicate<Hit> firstPerArticle = hit -> seen.add(hit.articleId());
        return hits.stream()
                .sorted(Comparator.comparingDouble(Hit::score).reversed())
                .filter(firstPerArticle)
                .limit(Math.max(1, topK))
                .collect(Collectors.toList());
    }

    /** 把分数压缩到 0~1，便于前端展示 */
    private double normalizeScore(double raw) {
        return Math.min(1.0d, raw / 6.0d);
    }

    /** 正文切片 */
    List<String> splitChunks(String content) {
        List<String> chunks = new ArrayList<>();
        if (content == null || content.isBlank()) {
            return chunks;
        }
        int length = content.length();
        if (length <= CHUNK_SIZE) {
            chunks.add(content);
            return chunks;
        }
        int start = 0;
        while (start < length) {
            int end = Math.min(start + CHUNK_SIZE, length);
            chunks.add(content.substring(start, end));
            if (end >= length) {
                break;
            }
            start = end - CHUNK_OVERLAP;
        }
        return chunks;
    }

    /**
     * 提取检索词。
     *
     * <p>中文无空格分隔，这里先按标点与空格切分，再对较长中文串做 2 字滑窗补充召回。
     */
    List<String> extractTerms(String question) {
        if (question == null || question.isBlank()) {
            return List.of();
        }
        String cleaned = question
                .replaceAll("[\\p{Punct}，。！？、；：“”‘’（）《》【】…—～]", " ")
                .trim();
        String[] rawParts = cleaned.split("\\s+");
        List<String> terms = new ArrayList<>();
        for (String part : rawParts) {
            String value = part.trim();
            if (value.length() >= 2) {
                terms.add(value);
            }
            boolean allHan = !value.isEmpty() && value.chars()
                    .allMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN);
            if (allHan && value.length() > 4) {
                for (int i = 0; i + 2 <= value.length(); i += 2) {
                    String bigram = value.substring(i, i + 2);
                    if (!terms.contains(bigram)) {
                        terms.add(bigram);
                    }
                }
            }
        }
        return terms.stream().distinct().limit(8).collect(Collectors.toList());
    }

    /** 找出命中词最多的切片，作为引用片段 */
    private String bestMatchingChunk(String content, List<String> terms) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String best = "";
        int bestCount = 0;
        for (String chunk : splitChunks(content)) {
            int count = 0;
            String lower = chunk.toLowerCase();
            for (String term : terms) {
                count += countOccurrences(lower, term.toLowerCase());
            }
            if (count > bestCount) {
                bestCount = count;
                best = chunk;
            }
        }
        return best.isEmpty() ? content : best;
    }

    /** 截取片段 */
    private String snippet(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text.replaceAll("\\s+", " ").trim();
        return cleaned.length() <= SNIPPET_LENGTH ? cleaned : cleaned.substring(0, SNIPPET_LENGTH) + "...";
    }

    private int countOccurrences(String haystack, String needle) {
        if (haystack == null || needle == null || needle.isEmpty()) {
            return 0;
        }
        int count = 0;
        int index = 0;
        while ((index = haystack.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
            if (count > 20) {
                break;
            }
        }
        return count;
    }

    private String safe(String text) {
        return Objects.toString(text, "");
    }

    /** 待向量化的切片 */
    private record Chunk(Long articleId, String title, int index, String text) {
    }

    /** 命中的文章片段 */
    public record Hit(Long articleId, String title, String snippet, double score) {
    }

    /** 检索结果 + 实际检索模式 */
    public record RetrievalResult(List<Hit> hits, String mode) {
    }
}
