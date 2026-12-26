package com.roundrobin.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlugUtils {

    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]+");
    private static final Pattern EDGE_DASHES = Pattern.compile("^-+|-+$");

    private SlugUtils() {
    }

    public static String toSlug(String input) {
        if (input == null || input.isBlank()) {
            return "item";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        String collapsed = NON_ALPHANUMERIC.matcher(normalized).replaceAll("-");
        String trimmed = EDGE_DASHES.matcher(collapsed).replaceAll("");
        if (trimmed.isEmpty()) {
            return "item";
        }
        return trimmed.length() > 100 ? trimmed.substring(0, 100).replaceAll("-+$", "") : trimmed;
    }
}
