package com.roundrobin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChangelogScheduler {

    private final ChangelogService changelogService;

    @Scheduled(fixedDelay = 60000L, initialDelay = 60000L)
    public void publishScheduled() {
        int published = changelogService.publishDueScheduledChangelogs();
        if (published > 0) {
            log.info("Published {} scheduled changelog announcement(s).", published);
        }
    }
}
