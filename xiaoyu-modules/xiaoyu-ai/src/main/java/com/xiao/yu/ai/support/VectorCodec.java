package com.xiao.yu.ai.support;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Base64;

/**
 * 向量与 base64 字符串互转。
 *
 * <p>RedisTemplate 使用了带类型信息的 Jackson 序列化器，直接存 float[] 会在反序列化时
 * 因类型白名单限制失败。这里统一转成 base64 字符串，读写稳定且体积可控
 * （1536 维 float32 约 10KB 文本）。
 */
public final class VectorCodec {

    private VectorCodec() {
    }

    /** float 数组编码为 base64 */
    public static String encode(float[] vector) {
        if (vector == null || vector.length == 0) {
            return "";
        }
        ByteBuffer buffer = ByteBuffer.allocate(vector.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float value : vector) {
            buffer.putFloat(value);
        }
        return Base64.getEncoder().encodeToString(buffer.array());
    }

    /** base64 解码为 float 数组，失败返回 null */
    public static float[] decode(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return null;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            if (bytes.length % 4 != 0) {
                return null;
            }
            ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            float[] vector = new float[bytes.length / 4];
            for (int i = 0; i < vector.length; i++) {
                vector[i] = buffer.getFloat();
            }
            return vector;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 余弦相似度。
     * 两向量维度不一致或为空时返回 0，调用方据此过滤无效结果。
     */
    public static double cosine(float[] a, float[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) {
            return 0d;
        }
        double dot = 0d;
        double normA = 0d;
        double normB = 0d;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA == 0d || normB == 0d) {
            return 0d;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
