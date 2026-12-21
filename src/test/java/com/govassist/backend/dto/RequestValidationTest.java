package com.govassist.backend.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Bean Validation rules on the request DTOs (no Spring context needed). */
class RequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void createValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static <T> List<String> invalidProperties(T bean) {
        Set<ConstraintViolation<T>> violations = validator.validate(bean);
        return violations.stream().map(v -> v.getPropertyPath().toString()).sorted().toList();
    }

    // ---------------------------------------------------------------- chat

    @ParameterizedTest
    @ValueSource(strings = {"Madhya Pradesh", "Gujarat", "Maharashtra", "Uttar Pradesh", "Rajasthan", "Chhattisgarh", "Delhi", "Haryana", "Jharkhand", "Uttarakhand"})
    void chatAcceptsEverySupportedState(String state) {
        assertThat(invalidProperties(new RagChatRequest("valid question", null, null, state, null))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Punjab", "madhya pradesh", "GUJARAT", "All", "", " Gujarat", "Gujarat "})
    void chatRejectsAnythingElseAsState(String state) {
        assertThat(invalidProperties(new RagChatRequest("valid question", null, null, state, null)))
                .containsExactly("state");
    }

    @Test
    void chatAcceptsAnOmittedState() {
        assertThat(invalidProperties(new RagChatRequest("valid question", null, null, null, null))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"auto", "en", "hi", "mr", "gu"})
    void chatAcceptsEverySupportedLanguage(String language) {
        assertThat(invalidProperties(new RagChatRequest("valid question", null, null, null, language))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"HI", "En", "AUTO", "fr", "english", "", " hi", "hi "})
    void chatRejectsAnythingElseAsLanguage(String language) {
        assertThat(invalidProperties(new RagChatRequest("valid question", null, null, null, language)))
                .containsExactly("language");
    }

    @Test
    void chatValidatesQuestionAndHistoryElements() {
        assertThat(invalidProperties(new RagChatRequest("", null, null, null, null))).contains("question");
        assertThat(invalidProperties(new RagChatRequest("a", null, null, null, null))).containsExactly("question");
        assertThat(invalidProperties(new RagChatRequest("q".repeat(1001), null, null, null, null))).containsExactly("question");

        RagChatRequest badRole = new RagChatRequest(
                "valid question", List.of(new RagChatHistoryMessage("system", "hello")), null, null, null);
        assertThat(invalidProperties(badRole)).containsExactly("history[0].role");

        RagChatRequest goodHistory = new RagChatRequest(
                "valid question",
                List.of(new RagChatHistoryMessage("user", "hello"), new RagChatHistoryMessage("assistant", "hi")),
                null, null, null);
        assertThat(invalidProperties(goodHistory)).isEmpty();
    }

    // -------------------------------------------------------------- search

    @Test
    void searchValidatesAllFields() {
        assertThat(invalidProperties(new RagSearchRequest("farmer support", "Gujarat", null, 5))).isEmpty();
        assertThat(invalidProperties(new RagSearchRequest("farmer support", null, null, null))).isEmpty();

        assertThat(invalidProperties(new RagSearchRequest("farmer support", "Punjab", null, 5))).containsExactly("state");
        assertThat(invalidProperties(new RagSearchRequest("farmer support", null, null, 0))).containsExactly("topK");
        assertThat(invalidProperties(new RagSearchRequest("farmer support", null, null, 21))).containsExactly("topK");
        assertThat(invalidProperties(new RagSearchRequest("  ", null, null, 5))).contains("query");
        assertThat(invalidProperties(new RagSearchRequest("farmer support", null, "s".repeat(201), 5))).containsExactly("schemeName");
    }

    // ------------------------------------------------- saved scheme / profile

    @Test
    void saveSchemeRequestValidatesUrlStateAndName() {
        SaveSchemeRequest ok = new SaveSchemeRequest();
        ok.setSchemeName("Ladli Behna Yojana");
        ok.setState("Madhya Pradesh");
        ok.setUrl("https://example.gov.in/a.pdf");
        assertThat(invalidProperties(ok)).isEmpty();

        SaveSchemeRequest noName = new SaveSchemeRequest();
        assertThat(invalidProperties(noName)).containsExactly("schemeName");

        SaveSchemeRequest badUrl = new SaveSchemeRequest();
        badUrl.setSchemeName("X");
        badUrl.setUrl("javascript:alert(1)");
        assertThat(invalidProperties(badUrl)).containsExactly("url");

        SaveSchemeRequest badState = new SaveSchemeRequest();
        badState.setSchemeName("X");
        badState.setState("Punjab");
        assertThat(invalidProperties(badState)).containsExactly("state");
    }

    @Test
    void updateProfileRequestValidatesEmailAndNameLength() {
        assertThat(invalidProperties(new UpdateProfileRequest("Asha", "asha@example.com"))).isEmpty();
        assertThat(invalidProperties(new UpdateProfileRequest(null, null))).isEmpty();
        assertThat(invalidProperties(new UpdateProfileRequest(null, "not-an-email"))).containsExactly("email");
        assertThat(invalidProperties(new UpdateProfileRequest("n".repeat(101), null))).containsExactly("name");
    }
}
