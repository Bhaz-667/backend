// RateHealthView.java
package com.kalos.backend.dto.admin;

import java.time.Instant;

public record RateHealthView(RateFreshness freshness, Instant fetchedAt, Long ageDays, int maxAgeDays) {
}