package com.kalos.backend.security;

import com.kalos.backend.config.RateLimitProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** En mémoire, par instance. En multi-instance, remplacer par une implémentation Redis (même port RateLimiterService). */
@Service
@RequiredArgsConstructor
@Slf4j
public class InMemoryRateLimiterService implements RateLimiterService {

    private final RateLimitProperties rateLimitProperties;

    private final Map<RateLimitPolicyType, Map<String, TokenBucket>> buckets = new ConcurrentHashMap<>();

    @Override
    public boolean tryConsume(RateLimitPolicyType policyType, String key) {
        return buckets
                .computeIfAbsent(policyType, p -> new ConcurrentHashMap<>())
                .computeIfAbsent(key, k -> createBucket(policyType))
                .tryConsume();
    }

    private TokenBucket createBucket(RateLimitPolicyType policyType) {
        RateLimitProperties.Policy policy = switch (policyType) {
            case MOBILE_PUBLIC -> rateLimitProperties.getMobile();
            case WEBHOOK -> rateLimitProperties.getWebhook();
            case ADMIN_AUTH -> rateLimitProperties.getAdminAuth();
            case ADMIN -> rateLimitProperties.getAdmin();
        };
        return new TokenBucket(policy.getCapacity(), policy.getRefillTokens(),
                Duration.ofSeconds(policy.getRefillPeriodSeconds()));
    }

    @Scheduled(fixedDelay = 5, timeUnit = java.util.concurrent.TimeUnit.MINUTES)
    public void evictStaleBuckets() {
        Instant threshold = Instant.now().minus(Duration.ofMinutes(10));
        int removed = 0;
        for (Map<String, TokenBucket> map : buckets.values()) {
            int before = map.size();
            map.entrySet().removeIf(e -> e.getValue().isIdleSince(threshold));
            removed += before - map.size();
        }
        if (removed > 0) {
            log.debug("Rate limiter : {} bucket(s) purgés (inactivité)", removed);
        }
    }
}