package com.roundrobin.dto;

public record AnalyticsTimeseriesPoint(
        String date,
        long feedbackCount,
        long voteCount
) {
}
