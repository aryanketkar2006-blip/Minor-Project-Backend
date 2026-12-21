package com.govassist.backend.dto;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

/** Guards the single source of truth for the allowed states and languages. */
class SupportedValuesTest {

    @Test
    void stateRegexAndListAgree() {
        assertThat(new HashSet<>(Arrays.asList(SupportedStates.REGEX.substring(2, SupportedStates.REGEX.length() - 2).split("\\|"))))
                .isEqualTo(new HashSet<>(SupportedStates.NAMES));
        assertThat(SupportedStates.NAMES).hasSize(10); assertThat(SupportedStates.REGEX).startsWith("^(").endsWith(")$");
        SupportedStates.NAMES.forEach(name -> assertThat(name).matches(SupportedStates.REGEX));
    }

    @Test
    void statesAreCaseSensitiveAndExact() {
        assertThat(SupportedStates.isSupported("Madhya Pradesh")).isTrue();
        assertThat(SupportedStates.isSupported("madhya pradesh")).isFalse();
        assertThat(SupportedStates.isSupported("Madhya Pradesh ")).isFalse();
        assertThat(SupportedStates.isSupported("All")).isFalse();
        assertThat(SupportedStates.isSupported(null)).isFalse();
    }

    @Test
    void languageRegexAndListAgree() {
        assertThat(new HashSet<>(Arrays.asList(SupportedLanguages.REGEX.split("\\|"))))
                .isEqualTo(new HashSet<>(SupportedLanguages.CODES));
        assertThat(SupportedLanguages.CODES).containsExactly("auto", "en", "hi", "mr", "gu");
    }

    @Test
    void languagesAreLowercaseOnly() {
        assertThat(SupportedLanguages.isSupported("hi")).isTrue();
        assertThat(SupportedLanguages.isSupported("HI")).isFalse();
        assertThat(SupportedLanguages.isSupported("")).isFalse();
        assertThat(SupportedLanguages.isSupported(null)).isFalse();
    }

    @Test
    void validationMessagesNameEveryAllowedValue() {
        SupportedStates.NAMES.forEach(name -> assertThat(SupportedStates.MESSAGE).contains(name));
        SupportedLanguages.CODES.forEach(code -> assertThat(SupportedLanguages.MESSAGE).contains(code));
    }
}
