package com.roundrobin.dto;

import java.util.List;
import java.util.UUID;

public record AnalyticsTimeseriesResponse(
        UUID boardId,
        String boardSlug,
        int days,
        List<AnalyticsTimeseriesPoint> points
) {
}
