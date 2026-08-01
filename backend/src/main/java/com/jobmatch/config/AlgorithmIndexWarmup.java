package com.jobmatch.config;

import com.jobmatch.algorithm.AlgorithmIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Rebuilds Trie / inverted indexes / skill graph after skill seeding completes.
 */
@Component
@Order(10)
@RequiredArgsConstructor
@Slf4j
public class AlgorithmIndexWarmup implements ApplicationRunner {

    private final AlgorithmIndexService algorithmIndexService;

    @Override
    public void run(ApplicationArguments args) {
        algorithmIndexService.rebuildAll();
        log.info("Algorithm indexes warmed up");
    }
}
