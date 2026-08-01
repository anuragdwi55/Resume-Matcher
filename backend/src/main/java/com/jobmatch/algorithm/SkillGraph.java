package com.jobmatch.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Undirected skill graph + BFS for related-skill / learning-path suggestions.
 *
 * Brute force: precompute all-pairs relatedness → O(V^2) time/space
 * Optimized: BFS from a skill (or set) to depth d → O(V_d + E_d)
 *
 * Tradeoff: quality depends on curated edges (seed data), not ML embeddings.
 */
public class SkillGraph {

    private final Map<String, Set<String>> adjacency = new HashMap<>();

    public synchronized void clear() {
        adjacency.clear();
    }

    public synchronized void addEdge(String skillA, String skillB) {
        String a = normalize(skillA);
        String b = normalize(skillB);
        if (a.isEmpty() || b.isEmpty() || a.equals(b)) {
            return;
        }
        adjacency.computeIfAbsent(a, k -> new HashSet<>()).add(b);
        adjacency.computeIfAbsent(b, k -> new HashSet<>()).add(a);
    }

    public synchronized void addNode(String skill) {
        String s = normalize(skill);
        if (!s.isEmpty()) {
            adjacency.computeIfAbsent(s, k -> new HashSet<>());
        }
    }

    /**
     * BFS from {@code start}, excluding the start node itself.
     * Returns skills in discovery order up to {@code maxDepth}.
     */
    public synchronized List<String> related(String start, int maxDepth) {
        String source = normalize(start);
        if (source.isEmpty() || maxDepth < 1 || !adjacency.containsKey(source)) {
            return List.of();
        }

        Set<String> visited = new HashSet<>();
        Queue<String> queue = new ArrayDeque<>();
        Map<String, Integer> depth = new HashMap<>();

        visited.add(source);
        queue.offer(source);
        depth.put(source, 0);

        LinkedHashSet<String> related = new LinkedHashSet<>();

        while (!queue.isEmpty()) {
            String current = queue.poll();
            int currentDepth = depth.get(current);
            if (currentDepth >= maxDepth) {
                continue;
            }
            for (String neighbor : adjacency.getOrDefault(current, Set.of())) {
                if (visited.add(neighbor)) {
                    depth.put(neighbor, currentDepth + 1);
                    related.add(neighbor);
                    queue.offer(neighbor);
                }
            }
        }

        return List.copyOf(related);
    }

    /**
     * For missing skills, suggest related skills the candidate might already know
     * or should learn next (neighbors of missing skills, excluding already-known).
     */
    public synchronized List<String> suggestForMissing(Set<String> missing, Set<String> alreadyHave, int maxDepth, int limit) {
        LinkedHashSet<String> suggestions = new LinkedHashSet<>();
        Set<String> known = normalizeSet(alreadyHave);

        for (String miss : normalizeSet(missing)) {
            for (String rel : related(miss, maxDepth)) {
                if (!known.contains(rel) && !normalizeSet(missing).contains(rel)) {
                    suggestions.add(rel);
                    if (suggestions.size() >= limit) {
                        return List.copyOf(suggestions);
                    }
                }
            }
        }
        return List.copyOf(suggestions);
    }

    /**
     * Shortest learning path between two skills (unweighted BFS parent pointers).
     * Empty if disconnected.
     */
    public synchronized List<String> shortestPath(String from, String to) {
        String source = normalize(from);
        String target = normalize(to);
        if (source.isEmpty() || target.isEmpty()) {
            return List.of();
        }
        if (source.equals(target)) {
            return List.of(source);
        }
        if (!adjacency.containsKey(source) || !adjacency.containsKey(target)) {
            return List.of();
        }

        Map<String, String> parent = new HashMap<>();
        Queue<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        visited.add(source);
        queue.offer(source);

        boolean found = false;
        while (!queue.isEmpty()) {
            String current = queue.poll();
            for (String neighbor : adjacency.getOrDefault(current, Set.of())) {
                if (visited.add(neighbor)) {
                    parent.put(neighbor, current);
                    if (neighbor.equals(target)) {
                        found = true;
                        queue.clear();
                        break;
                    }
                    queue.offer(neighbor);
                }
            }
        }

        if (!found) {
            return List.of();
        }

        List<String> path = new ArrayList<>();
        String cur = target;
        while (cur != null) {
            path.add(cur);
            cur = parent.get(cur);
        }
        Collections.reverse(path);
        return List.copyOf(path);
    }

    public synchronized int nodeCount() {
        return adjacency.size();
    }

    private Set<String> normalizeSet(Set<String> input) {
        if (input == null || input.isEmpty()) {
            return Set.of();
        }
        Set<String> out = new HashSet<>();
        for (String s : input) {
            String n = normalize(s);
            if (!n.isEmpty()) {
                out.add(n);
            }
        }
        return out;
    }

    private String normalize(String skill) {
        if (skill == null) {
            return "";
        }
        return skill.toLowerCase(Locale.ROOT).trim();
    }
}
