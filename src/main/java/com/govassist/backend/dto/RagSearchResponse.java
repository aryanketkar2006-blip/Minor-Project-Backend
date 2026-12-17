package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Response of the RAG service's {@code /v1/search}: matching source records only. */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RagSearchResponse {

    private List<RagSource> sources;

    public RagSearchResponse() {
    }

    public List<RagSource> getSources() {
        return sources;
    }

    public void setSources(List<RagSource> sources) {
        this.sources = sources;
    }
}
