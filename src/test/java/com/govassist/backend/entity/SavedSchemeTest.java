package com.govassist.backend.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** The bookmark identity rule: same scheme + same state, ignoring case and spacing. */
class SavedSchemeTest {

    @Test
    void keyIgnoresCaseAndWhitespace() {
        assertThat(SavedScheme.keyFor("  ladli   BEHNA yojana ", "Madhya Pradesh"))
                .isEqualTo(SavedScheme.keyFor("Ladli Behna Yojana", "Madhya Pradesh"));
    }

    @Test
    void sameSchemeInDifferentStatesHasDifferentKeys() {
        assertThat(SavedScheme.keyFor("Kanya Yojana", "Gujarat"))
                .isNotEqualTo(SavedScheme.keyFor("Kanya Yojana", "Rajasthan"));
    }

    @Test
    void missingStateIsNotTheSameAsAState() {
        assertThat(SavedScheme.keyFor("Kanya Yojana", null))
                .isNotEqualTo(SavedScheme.keyFor("Kanya Yojana", "Gujarat"));
        assertThat(SavedScheme.keyFor("Kanya Yojana", null))
                .isEqualTo(SavedScheme.keyFor("Kanya Yojana", "   "));
    }
}
