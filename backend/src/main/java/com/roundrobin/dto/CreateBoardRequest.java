package com.roundrobin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBoardRequest(
        @NotBlank(message = "Board name is required")
        @Size(max = 120, message = "Board name must be at most 120 characters")
        String name,

        @Size(max = 120, message = "Slug must be at most 120 characters")
        String slug,

        @Size(max = 255, message = "Custom domain must be at most 255 characters")
        String customDomain,

        Boolean allowAnonymous,

        Boolean whiteLabelEnabled,

        Boolean requireApproval,

        @Size(max = 500, message = "Logo URL must be at most 500 characters")
        String logoUrl,

        @Size(max = 32, message = "Brand color must be at most 32 characters")
        String brandColor,

        @Size(max = 16, message = "Default language must be at most 16 characters")
        String defaultLanguage
) {
    public CreateBoardRequest(
            String name,
            String slug,
            String customDomain,
            Boolean allowAnonymous,
            Boolean whiteLabelEnabled,
            String logoUrl,
            String brandColor,
            String defaultLanguage
    ) {
        this(name, slug, customDomain, allowAnonymous, whiteLabelEnabled, false, logoUrl, brandColor, defaultLanguage);
    }
}
