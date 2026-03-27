package com.xiao.yu.content.util;

import com.github.difflib.DiffUtils;
import com.github.difflib.patch.AbstractDelta;
import com.github.difflib.patch.Patch;
import com.xiao.yu.content.vo.DiffLine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 文本差异对比工具类，基于 java-diff-utils 实现行级 Myers diff。
 */
public class DiffUtil {

    private DiffUtil() {}

    public static List<DiffLine> computeDiff(String original, String revised) {
        String safeOriginal = original == null ? "" : original;
        String safeRevised = revised == null ? "" : revised;
        List<String> originalLines = splitLines(safeOriginal);
        List<String> revisedLines = splitLines(safeRevised);
        Patch<String> patch = DiffUtils.diff(originalLines, revisedLines);

        if (patch.getDeltas().isEmpty()) {
            List<DiffLine> result = new ArrayList<>();
            for (int i = 0; i < originalLines.size(); i++)
                result.add(new DiffLine("EQUAL", i + 1, i + 1, originalLines.get(i)));
            return result;
        }

        List<DiffLine> result = new ArrayList<>();
        int oldIdx = 0, newIdx = 0;
        for (AbstractDelta<String> delta : patch.getDeltas()) {
            int deltaOldStart = delta.getSource().getPosition();
            int deltaNewStart = delta.getTarget().getPosition();
            while (oldIdx < deltaOldStart && newIdx < deltaNewStart) {
                result.add(new DiffLine("EQUAL", oldIdx + 1, newIdx + 1, originalLines.get(oldIdx)));
                oldIdx++; newIdx++;
            }
            for (String line : delta.getSource().getLines()) { result.add(new DiffLine("DELETE", oldIdx + 1, null, line)); oldIdx++; }
            for (String line : delta.getTarget().getLines()) { result.add(new DiffLine("INSERT", null, newIdx + 1, line)); newIdx++; }
        }
        while (oldIdx < originalLines.size() && newIdx < revisedLines.size()) {
            result.add(new DiffLine("EQUAL", oldIdx + 1, newIdx + 1, originalLines.get(oldIdx)));
            oldIdx++; newIdx++;
        }
        return result;
    }

    private static List<String> splitLines(String text) {
        if (text.isEmpty()) return Collections.singletonList("");
        return Arrays.asList(text.split("\n", -1));
    }
}
