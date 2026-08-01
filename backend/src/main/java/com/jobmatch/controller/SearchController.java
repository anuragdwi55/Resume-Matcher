package com.jobmatch.controller;

import com.jobmatch.dto.response.AutocompleteResponse;
import com.jobmatch.dto.response.PageResponse;
import com.jobmatch.dto.response.SearchResponse;
import com.jobmatch.service.search.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping("/autocomplete")
    public ResponseEntity<AutocompleteResponse> autocomplete(
            @RequestParam String q,
            @RequestParam(defaultValue = "SKILL") String type,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(searchService.autocomplete(q, type, limit));
    }

    @GetMapping
    public ResponseEntity<SearchResponse> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "JOB") String target,
            @RequestParam(defaultValue = "OR") String mode,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer expMin,
            @RequestParam(required = false) Integer expMax,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ResponseEntity.ok(searchService.search(q, target, mode, location, expMin, expMax, limit));
    }

    @GetMapping("/history")
    public ResponseEntity<PageResponse<Map<String, Object>>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(searchService.history(page, size));
    }
}
