package com.govassist.backend.service;

import com.govassist.backend.client.RagClient;
import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSearchResponse;
import com.govassist.backend.dto.RagSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RagServiceTest {

    private RagClient ragClient;
    private RagService service;

    @BeforeEach
    void setUp() {
        ragClient = mock(RagClient.class);
        service = new RagService(ragClient);
    }

    private static RagSource source(int id, String state) {
        RagSource source = new RagSource();
        source.setId(id);
        source.setSchemeName("Scheme " + id);
        source.setState(state);
        return source;
    }

    private RagSearchRequest sentSearch() {
        ArgumentCaptor<RagSearchRequest> captor = ArgumentCaptor.forClass(RagSearchRequest.class);
        verify(ragClient).search(captor.capture());
        return captor.getValue();
    }

    private RagChatRequest sentChat() {
        ArgumentCaptor<RagChatRequest> captor = ArgumentCaptor.forClass(RagChatRequest.class);
        verify(ragClient).chat(captor.capture());
        return captor.getValue();
    }

    // ---------------------------------------------------------------- search

    @Test
    void searchUsesDefaultTopKAndDropsBlankSchemeName() {
        when(ragClient.search(any())).thenReturn(new RagSearchResponse());

        service.search("farmer support", "Gujarat", "   ");

        RagSearchRequest sent = sentSearch();
        assertThat(sent.getTopK()).isEqualTo(5);
        assertThat(sent.getState()).isEqualTo("Gujarat");
        assertThat(sent.getSchemeName()).isNull();
        assertThat(sent.getQuery()).isEqualTo("farmer support");
    }

    @Test
    void searchStripsTheQuery() {
        when(ragClient.search(any())).thenReturn(new RagSearchResponse());

        service.search("  farmer support  ", null, null, 4);

        assertThat(sentSearch().getQuery()).isEqualTo("farmer support");
    }

    @Test
    void searchNeverReturnsNull() {
        when(ragClient.search(any())).thenReturn(new RagSearchResponse());

        assertThat(service.search("farmer support", null, null, 5)).isEmpty();
    }

    @Test
    void searchFiltersOutOtherStates_keepsStatelessSources_dropsNulls() {
        RagSearchResponse response = new RagSearchResponse();
        response.setSources(Arrays.asList(source(1, "Gujarat"), source(2, "Maharashtra"), source(3, null), null));
        when(ragClient.search(any())).thenReturn(response);

        List<RagSource> result = service.search("farmer support", "Gujarat", null, 5);

        assertThat(result).extracting(RagSource::getId).containsExactly(1, 3);
    }

    @Test
    void searchWithoutStateReturnsEverything() {
        RagSearchResponse response = new RagSearchResponse();
        response.setSources(Arrays.asList(source(1, "Gujarat"), source(2, "Maharashtra")));
        when(ragClient.search(any())).thenReturn(response);

        assertThat(service.search("farmer support", null, null, 5)).hasSize(2);
    }

    @Test
    void searchRejectsInvalidInputBeforeCallingRag() {
        assertThatThrownBy(() -> service.search("farmer", "Punjab", null, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("state must be exactly one of");
        assertThatThrownBy(() -> service.search("farmer", "gujarat", null, 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search("farmer", null, null, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("top_k");
        assertThatThrownBy(() -> service.search("farmer", null, null, 21))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search("   ", null, null, 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search(null, null, null, 5))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(ragClient);
    }

    // ------------------------------------------------------------------ chat

    @Test
    void chatBuildsAFreshOutboundRequest() {
        when(ragClient.chat(any())).thenReturn(new RagChatResponse());
        RagChatRequest inbound = new RagChatRequest("What is Ladli Behna?", null, "  ", "Madhya Pradesh", "en");

        service.chat(inbound);

        RagChatRequest sent = sentChat();
        assertThat(sent).isNotSameAs(inbound);
        assertThat(sent.getHistory()).isEmpty();               // null history -> []
        assertThat(sent.getSchemeName()).isNull();             // blank -> dropped
        assertThat(sent.getState()).isEqualTo("Madhya Pradesh");
        assertThat(sent.getLanguage()).isEqualTo("en");
        assertThat(inbound.getHistory()).isNull();             // caller's object untouched
    }

    @Test
    void chatLeavesAnOmittedLanguageOmitted() {
        when(ragClient.chat(any())).thenReturn(new RagChatResponse());

        service.chat(new RagChatRequest("What is Ladli Behna?", null, null, null, null));

        assertThat(sentChat().getLanguage()).isNull();
    }

    @Test
    void chatRejectsInvalidInputBeforeCallingRag() {
        assertThatThrownBy(() -> service.chat(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.chat(new RagChatRequest("x", null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.chat(new RagChatRequest("   ", null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.chat(new RagChatRequest("valid question", null, null, "Punjab", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("state must be exactly one of");
        assertThatThrownBy(() -> service.chat(new RagChatRequest("valid question", null, null, null, "HI")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("language must be exactly one of");

        verifyNoInteractions(ragClient);
    }
}
