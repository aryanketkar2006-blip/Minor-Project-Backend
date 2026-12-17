package com.govassist.backend.controller;

import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileControllerTest extends AbstractApiTest {

    @Test
    void firstRequestCreatesProfileFromTokenClaims() throws Exception {
        UUID user = UUID.randomUUID();
        String email = "Asha." + user + "@Example.com";

        mvc.perform(get("/api/profile")
                        .with(jwt().jwt(token -> token
                                .subject(user.toString())
                                .claim("email", email)
                                .claim("user_metadata", Map.of("full_name", "Asha Verma")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.toString()))
                .andExpect(jsonPath("$.name").value("Asha Verma"))
                // e-mails are stored lower-case
                .andExpect(jsonPath("$.email").value(email.toLowerCase()));
    }

    @Test
    void tokenWithoutEmailGetsAPlaceholderEmail() throws Exception {
        UUID user = UUID.randomUUID();

        mvc.perform(get("/api/profile").with(asUser(user, null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.toString()))
                .andExpect(jsonPath("$.email").value(endsWith("@no-email.invalid")));
    }

    @Test
    void getProfileIsIdempotent() throws Exception {
        UUID user = UUID.randomUUID();

        getAs(user, "/api/profile").andExpect(status().isOk());
        getAs(user, "/api/profile").andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.toString()));
    }

    @Test
    void putUpdatesNameAndEmail_andLaterRequestsDoNotOverwriteIt() throws Exception {
        UUID user = UUID.randomUUID();
        String newEmail = "new-" + user + "@example.com";

        putAs(user, "/api/profile", """
                {"name": "  Ravi Kumar  ", "email": "%s"}
                """.formatted(newEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ravi Kumar"))
                .andExpect(jsonPath("$.email").value(newEmail));

        // The token still carries the original e-mail; the edited profile must win.
        getAs(user, "/api/profile")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ravi Kumar"))
                .andExpect(jsonPath("$.email").value(newEmail));
    }

    @Test
    void putWithOnlyNameKeepsEmail() throws Exception {
        UUID user = UUID.randomUUID();
        String email = "keep-" + user + "@example.com";

        mvc.perform(put("/api/profile")
                        .with(asUser(user, email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Only Name\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Only Name"))
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void putSupportsUnicodeNames() throws Exception {
        UUID user = UUID.randomUUID();
        String name = "\u0906\u0936\u093E \u0935\u0930\u094D\u092E\u093E"; // आशा वर्मा

        putAs(user, "/api/profile", "{\"name\": \"" + name + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name));

        getAs(user, "/api/profile")
                .andExpect(jsonPath("$.name").value(name));
    }

    @Test
    void putWithNeitherFieldIsRejected() throws Exception {
        putAs(UUID.randomUUID(), "/api/profile", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));
    }

    @Test
    void putRejectsInvalidEmailAndBlankName() throws Exception {
        UUID user = UUID.randomUUID();

        putAs(user, "/api/profile", "{\"email\": \"not-an-email\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));

        putAs(user, "/api/profile", "{\"name\": \"   \"}")
                .andExpect(status().isBadRequest());

        putAs(user, "/api/profile", "{\"name\": \"" + "x".repeat(101) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"));
    }

    @Test
    void putWithDuplicateEmailIsAConflict() throws Exception {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        String ownerEmail = "owner-" + owner + "@example.com";

        getAs(owner, "/api/profile").andExpect(status().isOk());
        putAs(owner, "/api/profile", "{\"email\": \"" + ownerEmail + "\"}")
                .andExpect(status().isOk());

        getAs(other, "/api/profile").andExpect(status().isOk());
        putAs(other, "/api/profile", "{\"email\": \"" + ownerEmail.toUpperCase() + "\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CONFLICT"));
    }

    @Test
    void profileIsAlwaysTheTokenOwners_bodyIdIsIgnored() throws Exception {
        UUID attacker = UUID.randomUUID();
        UUID victim = UUID.randomUUID();

        getAs(victim, "/api/profile").andExpect(status().isOk());

        putAs(attacker, "/api/profile", """
                {"id": "%s", "name": "Attacker Name"}
                """.formatted(victim))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(attacker.toString()))
                .andExpect(jsonPath("$.name").value("Attacker Name"));

        getAs(victim, "/api/profile")
                .andExpect(jsonPath("$.id").value(victim.toString()))
                .andExpect(jsonPath("$.name").doesNotExist());
    }

    @Test
    void firstLoginWithAnEmailAlreadyTakenStillWorks() throws Exception {
        UUID squatter = UUID.randomUUID();
        UUID realOwner = UUID.randomUUID();
        String contested = "contested-" + realOwner + "@example.com";

        // A user sets their profile e-mail to an address that belongs to somebody else...
        getAs(squatter, "/api/profile").andExpect(status().isOk());
        putAs(squatter, "/api/profile", "{\"email\": \"" + contested + "\"}")
                .andExpect(status().isOk());

        // ...which must not lock that person out when they log in for the first time.
        mvc.perform(get("/api/profile").with(asUser(realOwner, contested)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(realOwner.toString()))
                .andExpect(jsonPath("$.email").value(endsWith("@no-email.invalid")));
    }
}
