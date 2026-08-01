package com.jobmatch.algorithm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Prefix Trie for autocomplete (skills, titles, keywords).
 *
 * Brute force: for each keystroke, scan all strings with startsWith → O(U * L)
 *   U = vocabulary size, L = average string length
 *
 * Trie: walk prefix path then DFS collect → O(P + R)
 *   P = prefix length, R = number of results returned
 *
 * Space: O(total characters across all inserted strings) with shared prefixes.
 *
 * Tradeoff: extra memory; must rebuild/update when catalog changes.
 */
public class SkillTrie {

    private static final class Node {
        private final Map<Character, Node> children = new HashMap<>();
        private boolean endOfWord;
        private String value; // full normalized term at terminal
    }

    private final Node root = new Node();

    public void clear() {
        root.children.clear();
    }

    public void insert(String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String word = raw.toLowerCase(Locale.ROOT).trim();
        Node node = root;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            node = node.children.computeIfAbsent(c, k -> new Node());
        }
        node.endOfWord = true;
        node.value = word;
    }

    public void insertAll(Iterable<String> words) {
        for (String word : words) {
            insert(word);
        }
    }

    /**
     * Returns up to {@code limit} suggestions that start with {@code prefix}.
     */
    public List<String> autocomplete(String prefix, int limit) {
        if (prefix == null) {
            return List.of();
        }
        String p = prefix.toLowerCase(Locale.ROOT).trim();
        if (p.isEmpty() || limit <= 0) {
            return List.of();
        }

        Node node = root;
        for (int i = 0; i < p.length(); i++) {
            node = node.children.get(p.charAt(i));
            if (node == null) {
                return List.of();
            }
        }

        List<String> results = new ArrayList<>();
        dfsCollect(node, results, limit);
        return Collections.unmodifiableList(results);
    }

    private void dfsCollect(Node node, List<String> results, int limit) {
        if (results.size() >= limit) {
            return;
        }
        if (node.endOfWord && node.value != null) {
            results.add(node.value);
        }
        // Stable-ish order by character for interview demos
        List<Character> keys = new ArrayList<>(node.children.keySet());
        Collections.sort(keys);
        for (Character key : keys) {
            if (results.size() >= limit) {
                return;
            }
            dfsCollect(node.children.get(key), results, limit);
        }
    }
}
