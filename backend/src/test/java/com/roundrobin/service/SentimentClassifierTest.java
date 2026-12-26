package com.roundrobin.service;

import com.roundrobin.domain.SentimentTag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SentimentClassifierTest {

    private final SentimentClassifier classifier = new SentimentClassifier();

    @Test
    void classifiesBugFeatureNegativePositiveAndNeutral() {
        assertThat(classifier.classify("App crashes on login", "Throws a 500 error", "Bug"))
                .isEqualTo(SentimentTag.BUG);
        assertThat(classifier.classify("Very slow checkout", "This is frustrating and awful", "UX"))
                .isEqualTo(SentimentTag.NEGATIVE);
        assertThat(classifier.classify("Dark mode support", "Please add a dark theme option", "Feature"))
                .isEqualTo(SentimentTag.FEATURE_REQUEST);
        assertThat(classifier.classify("Great onboarding", "Love how smooth and clean it feels!", "General"))
                .isEqualTo(SentimentTag.POSITIVE);
        assertThat(classifier.classify("Office hours", "Tuesday afternoon Q&A session", "General"))
                .isEqualTo(SentimentTag.NEUTRAL);
    }
}
