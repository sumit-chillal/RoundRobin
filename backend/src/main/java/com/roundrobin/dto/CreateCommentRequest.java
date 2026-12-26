package com.roundrobin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @Size(max = 120, message = "Author name must be at most 120 characters")
        String authorName,

        @NotBlank(message = "Comment body is required")
        @Size(max = 3000, message = "Comment body must be at most 3000 characters")
        String body
) {
}
