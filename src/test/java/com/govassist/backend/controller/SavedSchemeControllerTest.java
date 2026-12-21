package com.govassist.backend.controller;

import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SavedSchemeControllerTest extends AbstractApiTest {

    private static final String LADLI = """
            {"schemeName": "Ladli Behna Yojana", "state": "Madhya Pradesh",
             "title": "Ladli Behna Yojana guidelines", "url": "https://example.gov.in/ladli.pdf",
             "snippet": "Monthly assistance for eligible women."}
            """;

    @Test
    void saveCreatesABookmark_andListReturnsIt() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/saved-schemes", LADLI)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.schemeName").value("Ladli Behna Yojana"))
                .andExpect(jsonPath("$.state").value("Madhya Pradesh"))
                .andExpect(jsonPath("$.title").value("Ladli Behna Yojana guidelines"))
                .andExpect(jsonPath("$.url").value("https://example.gov.in/ladli.pdf"))
                .andExpect(jsonPath("$.snippet").value("Monthly assistance for eligible women."))
                .andExpect(jsonPath("$.savedOn").exists());

        getAs(user, "/api/saved-schemes")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].schemeName").value("Ladli Behna Yojana"))
                .andExpect(jsonPath("$[0].state").value("Madhya Pradesh"));
    }

    @Test
    void onlySchemeNameIsRequired() throws Exception {
        postAs(UUID.randomUUID(), "/api/saved-schemes", "{\"schemeName\": \"PM Kisan\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.schemeName").value("PM Kisan"))
                .andExpect(jsonPath("$.state").value(nullValue()));
    }

    @Test
    void acceptsTheRagSourceSpellingSchemeName() throws Exception {
        postAs(UUID.randomUUID(), "/api/saved-schemes", """
                {"scheme_name": "Mukhyamantri Kanya Vivah Yojana", "state": "Madhya Pradesh"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.schemeName").value("Mukhyamantri Kanya Vivah Yojana"));
    }

    @Test
    void savingTheSameSchemeAgainIsIdempotent() throws Exception {
        UUID user = UUID.randomUUID();

        MvcResult first = postAs(user, "/api/saved-schemes", LADLI)
                .andExpect(status().isCreated())
                .andReturn();

        // same scheme, different case/spacing -> same bookmark, HTTP 200
        postAs(user, "/api/saved-schemes", """
                {"schemeName": "  ladli   BEHNA yojana ", "state": "Madhya Pradesh"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(readId(first, "$.id").toString()));

        getAs(user, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void sameSchemeNameInAnotherStateIsASeparateBookmark() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"Kanya Yojana\", \"state\": \"Gujarat\"}")
                .andExpect(status().isCreated());
        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"Kanya Yojana\", \"state\": \"Rajasthan\"}")
                .andExpect(status().isCreated());

        getAs(user, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void differentUsersMaySaveTheSameScheme() throws Exception {
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();

        postAs(alice, "/api/saved-schemes", LADLI).andExpect(status().isCreated());
        postAs(bob, "/api/saved-schemes", LADLI).andExpect(status().isCreated());
    }

    @Test
    void listIsNewestFirst() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"First saved\"}").andExpect(status().isCreated());
        Thread.sleep(5);
        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"Second saved\"}").andExpect(status().isCreated());

        getAs(user, "/api/saved-schemes")
                .andExpect(jsonPath("$[0].schemeName").value("Second saved"))
                .andExpect(jsonPath("$[1].schemeName").value("First saved"));
    }

    // -------------------------------------------------------------- validation

    @Test
    void schemeNameIsRequired() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/saved-schemes", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"   \"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidStateIsRejectedWithAClearMessage() throws Exception {
        postAs(UUID.randomUUID(), "/api/saved-schemes", "{\"schemeName\": \"X\", \"state\": \"Punjab\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("state must be exactly one of")));
    }

    @ParameterizedTest(name = "url \"{0}\" is rejected")
    @ValueSource(strings = {"javascript:alert(1)", "data:text/html;base64,PHNjcmlwdD4=", "ftp://example.com/x", "example.com/page", ""})
    void onlyHttpLinksAreAccepted(String url) throws Exception {
        postAs(UUID.randomUUID(), "/api/saved-schemes", """
                {"schemeName": "X", "url": "%s"}
                """.formatted(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("url must be an http")));
    }

    @Test
    void overlongFieldsAreRejected() throws Exception {
        UUID user = UUID.randomUUID();

        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"" + "n".repeat(256) + "\"}")
                .andExpect(status().isBadRequest());
        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"X\", \"title\": \"" + "t".repeat(501) + "\"}")
                .andExpect(status().isBadRequest());
        postAs(user, "/api/saved-schemes", "{\"schemeName\": \"X\", \"snippet\": \"" + "s".repeat(5001) + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void unicodeFieldsRoundTrip() throws Exception {
        UUID user = UUID.randomUUID();
        String name = "\u092E\u093E\u091D\u0940 \u0932\u093E\u0921\u0915\u0940 \u092C\u0939\u0940\u0923 \u092F\u094B\u091C\u0928\u093E"; // माझी लाडकी बहीण योजना
        String title = "\u0AAE\u0ABE\u0AA8\u0AB5 \u0A97\u0AB0\u0ABF\u0AAE\u0ABE \u0AAF\u0ACB\u0A9C\u0AA8\u0ABE"; // માનવ ગરિમા યોજના

        postAs(user, "/api/saved-schemes", """
                {"schemeName": "%s", "state": "Maharashtra", "title": "%s"}
                """.formatted(name, title))
                .andExpect(status().isCreated());

        getAs(user, "/api/saved-schemes")
                .andExpect(jsonPath("$[0].schemeName").value(name))
                .andExpect(jsonPath("$[0].title").value(title));
    }

    // ----------------------------------------------------------------- delete

    @Test
    void ownerCanDeleteABookmark() throws Exception {
        UUID user = UUID.randomUUID();

        MvcResult saved = postAs(user, "/api/saved-schemes", LADLI).andReturn();
        UUID id = readId(saved, "$.id");

        deleteAs(user, "/api/saved-schemes/" + id).andExpect(status().isNoContent());

        getAs(user, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(0)));
        deleteAs(user, "/api/saved-schemes/" + id).andExpect(status().isUnauthorized());

        // after deleting, the same scheme can be saved again
        postAs(user, "/api/saved-schemes", LADLI).andExpect(status().isCreated());
    }

    // -------------------------------------------------------------- ownership

    @Test
    void otherUsersCannotSeeOrDeleteMyBookmarks() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID intruder = UUID.randomUUID();

        UUID id = readId(postAs(owner, "/api/saved-schemes", LADLI).andReturn(), "$.id");

        getAs(intruder, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(0)));

        deleteAs(intruder, "/api/saved-schemes/" + id)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED_RESOURCE_ACCESS"));

        // still there for the owner
        getAs(owner, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void deletingAnUnknownIdIsRejectedLikeSomeoneElsesId() throws Exception {
        deleteAs(UUID.randomUUID(), "/api/saved-schemes/" + UUID.randomUUID())
                .andExpect(status().isUnauthorized());
        deleteAs(UUID.randomUUID(), "/api/saved-schemes/not-a-uuid")
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownerInBodyIsIgnored() throws Exception {
        UUID attacker = UUID.randomUUID();
        UUID victim = UUID.randomUUID();

        postAs(attacker, "/api/saved-schemes", """
                {"schemeName": "Planted", "userId": "%s", "user": {"id": "%s"}}
                """.formatted(victim, victim))
                .andExpect(status().isCreated());

        getAs(attacker, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(1)));
        getAs(victim, "/api/saved-schemes").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void savedSchemesNeverCallTheRagService() throws Exception {
        UUID user = UUID.randomUUID();
        postAs(user, "/api/saved-schemes", LADLI).andExpect(status().isCreated());
        getAs(user, "/api/saved-schemes").andExpect(status().isOk());

        verifyNoInteractions(ragClient);
    }
}
