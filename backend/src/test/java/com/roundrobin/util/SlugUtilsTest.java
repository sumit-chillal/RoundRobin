package com.roundrobin.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlugUtilsTest {

    @Test
    void toSlugNormalizesTextAndPunctuation() {
        assertThat(SlugUtils.toSlug("Dark Mode Support!")).isEqualTo("dark-mode-support");
        assertThat(SlugUtils.toSlug("  Single Sign-On (SAML / OIDC)  ")).isEqualTo("single-sign-on-saml-oidc");
        assertThat(SlugUtils.toSlug("Café & Résumé")).isEqualTo("cafe-resume");
    }

    @Test
    void toSlugHandlesBlankAndSymbolsOnly() {
        assertThat(SlugUtils.toSlug("   ")).isEqualTo("item");
        assertThat(SlugUtils.toSlug("!!!")).isEqualTo("item");
    }
}
