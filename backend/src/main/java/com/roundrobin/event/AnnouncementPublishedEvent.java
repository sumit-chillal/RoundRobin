package com.roundrobin.event;

import java.util.UUID;

public record AnnouncementPublishedEvent(
        UUID boardId,
        String boardName,
        String boardSlug,
        UUID announcementId,
        String title,
        String content
) {
}
