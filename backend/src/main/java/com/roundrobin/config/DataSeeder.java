package com.roundrobin.config;

import com.roundrobin.repository.BoardRepository;
import com.roundrobin.repository.UserRepository;
import com.roundrobin.service.BulkSeedService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final BoardRepository boardRepository;
    private final BulkSeedService bulkSeedService;

    @Override
    public void run(ApplicationArguments args) {
        if (boardRepository.count() > 0 || userRepository.count() > 0) {
            log.info("Database already contains seed data; skipping DataSeeder.");
            return;
        }
        bulkSeedService.seedRealisticData("demo-app");
    }
}
