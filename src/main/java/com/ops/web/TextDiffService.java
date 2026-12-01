package com.ops.web;

import java.util.ArrayList;
import java.util.List;

public class TextDiffService {
    public List<DiffPart> diff(String oldText, String newText) {
        List<String> left = tokenize(oldText);
        List<String> right = tokenize(newText);
        if (left.size() > 800 || right.size() > 800) {
            return List.of(new DiffPart("delete", String.join("", left)), new DiffPart("insert", String.join("", right)));
        }
        int[][] lengths = new int[left.size() + 1][right.size() + 1];
        for (int i = left.size() - 1; i >= 0; i--) {
            for (int j = right.size() - 1; j >= 0; j--) {
                lengths[i][j] = left.get(i).equals(right.get(j))
                        ? lengths[i + 1][j + 1] + 1 : Math.max(lengths[i + 1][j], lengths[i][j + 1]);
            }
        }
        List<DiffPart> result = new ArrayList<>();
        int i = 0, j = 0;
        while (i < left.size() && j < right.size()) {
            if (left.get(i).equals(right.get(j))) {
                add(result, "same", left.get(i)); i++; j++;
            } else if (lengths[i + 1][j] >= lengths[i][j + 1]) {
                add(result, "delete", left.get(i++));
            } else {
                add(result, "insert", right.get(j++));
            }
        }
        while (i < left.size()) add(result, "delete", left.get(i++));
        while (j < right.size()) add(result, "insert", right.get(j++));
        return result;
    }

    private List<String> tokenize(String text) {
        return text == null || text.isBlank() ? List.of() : List.of(text.split("(?<=\\s)|(?=[<>/=])|(?<=[<>/=])"));
    }
    private void add(List<DiffPart> parts, String kind, String text) {
        if (!parts.isEmpty() && parts.get(parts.size() - 1).kind().equals(kind)) {
            DiffPart previous = parts.remove(parts.size() - 1);
            parts.add(new DiffPart(kind, previous.text() + text));
        } else parts.add(new DiffPart(kind, text));
    }
    public record DiffPart(String kind, String text) {}
}
