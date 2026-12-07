// VolumeSeriesResponse.java
package com.kalos.backend.dto.admin;

import java.time.LocalDate;
import java.util.List;

public record VolumeSeriesResponse(LocalDate from, LocalDate to, String groupBy, List<DailyPointResponse> points) {
}