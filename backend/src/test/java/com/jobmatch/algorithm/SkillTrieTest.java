package com.jobmatch.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkillTrieTest {

    private SkillTrie trie;

    @BeforeEach
    void setUp() {
        trie = new SkillTrie();
        trie.insertAll(List.of("java", "javascript", "spring boot", "spring security", "sql"));
    }

    @Test
    void autocompleteReturnsPrefixMatches() {
        List<String> results = trie.autocomplete("spr", 10);
        assertTrue(results.contains("spring boot"));
        assertTrue(results.contains("spring security"));
        assertEquals(2, results.size());
    }

    @Test
    void autocompleteRespectsLimit() {
        List<String> results = trie.autocomplete("s", 1);
        assertEquals(1, results.size());
    }

    @Test
    void unknownPrefixReturnsEmpty() {
        assertTrue(trie.autocomplete("zzz", 5).isEmpty());
    }
}
