package com.roundrobin.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private final int feedbackLimitPerMinute;
    private final int voteLimitPerMinute;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitService(
            @Value("${app.rate-limit.feedback-per-minute:20}") int feedbackLimitPerMinute,
            @Value("${app.rate-limit.vote-per-minute:60}") int voteLimitPerMinute
    ) {
        this.feedbackLimitPerMinute = feedbackLimitPerMinute;
        this.voteLimitPerMinute = voteLimitPerMinute;
    }

    public boolean tryConsumeFeedback(String clientKey) {
        return resolveBucket("feedback:" + clientKey, feedbackLimitPerMinute).tryConsume(1);
    }

    public boolean tryConsumeVote(String clientKey) {
        return resolveBucket("vote:" + clientKey, voteLimitPerMinute).tryConsume(1);
    }

    public void reset() {
        buckets.clear();
    }

    private Bucket resolveBucket(String key, int capacityPerMinute) {
        return buckets.computeIfAbsent(key, k -> Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(capacityPerMinute)
                        .refillGreedy(capacityPerMinute, Duration.ofMinutes(1))
                        .build())
                .build());
    }
}
