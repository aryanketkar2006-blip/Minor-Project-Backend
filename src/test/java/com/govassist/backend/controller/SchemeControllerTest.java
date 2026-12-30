package com.govassist.backend.controller;

import com.govassist.backend.support.AbstractApiTest;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Routing and pass-through for /api/schemes and /api/recommend. */
class SchemeControllerTest extends AbstractApiTest {

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final UUID user = UUID.randomUUID();

    @Test
    void listPassesQueryParametersAndReturnsTheRagJson() throws Exception {
        when(ragClient.getSchemes(Map.of("category", "Women & Child")))
                .thenReturn(mapper.readTree("{\"total\": 1, \"schemes\": [{\"id\": 7}]}"));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/schemes")
                        .param("category", "Women & Child")
                        .with(asUser(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.schemes[0].id").value(7));
    }

    @Test
    void detailUsesTheIdFromThePath() throws Exception {
        when(ragClient.getScheme("100"))
                .thenReturn(mapper.readTree("{\"id\": 100, \"a_new_field\": \"kept\"}"));

        getAs(user, "/api/schemes/100")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.a_new_field").value("kept"));
    }

    @Test
    void recommendPassesTheBodyThrough() throws Exception {
        Map<String, Object> profile = Map.of("age", 28, "widow", false);

        when(ragClient.recommend(profile))
                .thenReturn(mapper.readTree("{\"matches\": []}"));

        postAs(user, "/api/recommend", "{\"age\": 28, \"widow\": false}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches").isArray());

        verify(ragClient).recommend(profile);
    }

    @Test
    void recommendRejectsABodyThatIsNotAnObject() throws Exception {
        postAs(user, "/api/recommend", "[1]")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"));

        verifyNoInteractions(ragClient);
    }
}
