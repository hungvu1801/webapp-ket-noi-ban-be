package com.hutech.matching.config;

import com.hutech.matching.repository.MatchingRepository;
import com.hutech.matching.repository.UserRepository;
import com.hutech.matching.service.MatchingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Điền bảng matching lần đầu, sau khi seeder đã tạo người dùng. */
@Component
@Profile("!test")
@Order(100)
public class MatchingStartup implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MatchingStartup.class);

    private final MatchingRepository matchingRepository;
    private final UserRepository userRepository;
    private final MatchingService matchingService;

    public MatchingStartup(MatchingRepository matchingRepository, UserRepository userRepository,
                           MatchingService matchingService) {
        this.matchingRepository = matchingRepository;
        this.userRepository = userRepository;
        this.matchingService = matchingService;
    }

    @Override
    public void run(String... args) {
        if (matchingRepository.count() > 0 || userRepository.count() < 2) {
            return;
        }
        int pairs = matchingService.recalculateAll();
        log.info("Calculated {} matching pairs", pairs);
    }
}
