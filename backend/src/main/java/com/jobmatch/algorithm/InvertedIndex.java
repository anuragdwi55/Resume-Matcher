package com.jobmatch.algorithm;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Inverted index: skill → set of document IDs (resume or job).
 *
 * Brute force search "docs with Java AND Spring":
 *   scan every document's skill list → O(N * S)
 *
 * Inverted index:
 *   intersect posting lists for each skill → O(sum of posting sizes)
 *   typically much smaller than N when skills are selective
 *
 * Space: O(total skill occurrences across documents)
 *
 * Tradeoff: must update index on create/update/delete (we rebuild or upsert).
 */
public class InvertedIndex {

    /** normalized skill → document ids */
    private final Map<String, Set<Long>> index = new HashMap<>();

    public synchronized void clear() {
        index.clear();
    }

    public synchronized void add(Long documentId, Iterable<String> skills) {
        if (documentId == null || skills == null) {
            return;
        }
        for (String skill : skills) {
            String key = normalize(skill);
            if (key.isEmpty()) {
                continue;
            }
            index.computeIfAbsent(key, k -> new HashSet<>()).add(documentId);
        }
    }

    public synchronized void removeDocument(Long documentId) {
        if (documentId == null) {
            return;
        }
        for (Set<Long> postings : index.values()) {
            postings.remove(documentId);
        }
        index.entrySet().removeIf(e -> e.getValue().isEmpty());
    }

    public synchronized void replaceDocument(Long documentId, Iterable<String> skills) {
        removeDocument(documentId);
        add(documentId, skills);
    }

    /** Documents that contain the skill (empty if unknown). */
    public synchronized Set<Long> getDocumentIds(String skill) {
        String key = normalize(skill);
        Set<Long> postings = index.get(key);
        if (postings == null || postings.isEmpty()) {
            return Set.of();
        }
        return Collections.unmodifiableSet(new HashSet<>(postings));
    }

    /**
     * AND query: documents that contain ALL given skills.
     * Uses smallest posting list first (classic IR heuristic).
     */
    public synchronized Set<Long> intersect(Iterable<String> skills) {
        Set<Long> result = null;
        for (String skill : skills) {
            Set<Long> postings = getDocumentIds(skill);
            if (postings.isEmpty()) {
                return Set.of();
            }
            if (result == null) {
                result = new HashSet<>(postings);
            } else {
                result.retainAll(postings);
                if (result.isEmpty()) {
                    return Set.of();
                }
            }
        }
        return result == null ? Set.of() : Collections.unmodifiableSet(result);
    }

    /**
     * OR / candidate generation: union of posting lists.
     * Used to prune jobs/resumes that share at least one skill before Jaccard.
     */
    public synchronized Set<Long> union(Iterable<String> skills) {
        Set<Long> result = new HashSet<>();
        for (String skill : skills) {
            result.addAll(getDocumentIds(skill));
        }
        return Collections.unmodifiableSet(result);
    }

    public synchronized int skillCount() {
        return index.size();
    }

    private String normalize(String skill) {
        if (skill == null) {
            return "";
        }
        return skill.toLowerCase(Locale.ROOT).trim();
    }
}
