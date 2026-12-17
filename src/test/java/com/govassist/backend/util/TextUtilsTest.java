package com.govassist.backend.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextUtilsTest {

    private static final String HINDI =
            "\u0932\u093E\u0921\u0932\u0940 \u092C\u0939\u0928\u093E \u092F\u094B\u091C\u0928\u093E"; // लाडली बहना योजना

    @Test
    void truncateLeavesShortTextAlone() {
        assertThat(TextUtils.truncate("abc", 5)).isEqualTo("abc");
        assertThat(TextUtils.truncate(null, 5)).isNull();
        assertThat(TextUtils.truncate(HINDI, 100)).isEqualTo(HINDI);
    }

    @Test
    void truncateCutsToTheLimit() {
        assertThat(TextUtils.truncate("abcdef", 2)).isEqualTo("ab");
        assertThat(TextUtils.truncate("abcdef", 0)).isEmpty();
    }

    @Test
    void truncateNeverSplitsASurrogatePair() {
        String text = "a\uD83D\uDE00b"; // a, grinning-face emoji (two UTF-16 chars), b
        assertThat(TextUtils.truncate(text, 2)).isEqualTo("a\uD83D\uDE00");
        assertThat(TextUtils.truncate(text, 1)).isEqualTo("a");
    }

    @Test
    void truncateRejectsNegativeLimit() {
        assertThatThrownBy(() -> TextUtils.truncate("abc", -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void previewCollapsesWhitespaceAndTrims() {
        assertThat(TextUtils.preview("  hello \n\n  world\t!  ", 100)).isEqualTo("hello world !");
    }

    @Test
    void previewEndsWithEllipsisAndRespectsTheLimit() {
        String preview = TextUtils.preview("x".repeat(300), 200);

        assertThat(preview.codePointCount(0, preview.length())).isEqualTo(200);
        assertThat(preview).endsWith("\u2026");
    }

    @Test
    void previewWorksForDevanagari() {
        String preview = TextUtils.preview(HINDI.repeat(30), 50);

        assertThat(preview.codePointCount(0, preview.length())).isEqualTo(50);
        assertThat(preview).endsWith("\u2026");
        assertThat(TextUtils.preview(HINDI, 50)).isEqualTo(HINDI);
    }

    @Test
    void previewHandlesNullAndRejectsZeroLimit() {
        assertThat(TextUtils.preview(null, 10)).isNull();
        assertThatThrownBy(() -> TextUtils.preview("abc", 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blankToNull() {
        assertThat(TextUtils.blankToNull(null)).isNull();
        assertThat(TextUtils.blankToNull("   ")).isNull();
        assertThat(TextUtils.blankToNull("")).isNull();
        assertThat(TextUtils.blankToNull("  x ")).isEqualTo("x");
    }
}
