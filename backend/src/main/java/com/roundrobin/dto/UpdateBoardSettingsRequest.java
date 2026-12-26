package com.roundrobin.dto;

import jakarta.validation.constraints.Size;

public record UpdateBoardSettingsRequest(
        Boolean allowAnonymous,

        Boolean whiteLabelEnabled,

        Boolean requireApproval,

        @Size(max = 500, message = "Logo URL must be at most 500 characters")
        String logoUrl,

        @Size(max = 32, message = "Brand color must be at most 32 characters")
        String brandColor,

        @Size(max = 255, message = "Custom domain must be at most 255 characters")
        String customDomain,

        @Size(max = 16, message = "Default language must be at most 16 characters")
        String defaultLanguage
) {
    public UpdateBoardSettingsRequest(
            Boolean allowAnonymous,
            Boolean whiteLabelEnabled,
            String logoUrl,
            String brandColor,
            String customDomain,
            String defaultLanguage
    ) {
        this(allowAnonymous, whiteLabelEnabled, null, logoUrl, brandColor, customDomain, defaultLanguage);
    }
}
