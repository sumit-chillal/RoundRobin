package com.roundrobin.dto;

public record ImageUploadResponse(
        String fileName,
        String contentType,
        long size,
        String url
) {
}
