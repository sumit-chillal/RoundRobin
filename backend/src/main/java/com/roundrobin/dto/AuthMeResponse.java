package com.roundrobin.dto;

import java.util.List;

public record AuthMeResponse(
        UserSummaryResponse user,
        List<BoardAccessResponse> boards
) {
}
