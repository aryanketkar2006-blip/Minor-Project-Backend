package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/search}; forwarded to the RAG service's
 * {@code /v1/search} in the same shape (null fields are omitted).
 *
 * <pre>{"query": "...", "state": "Gujarat", "scheme_name": null, "top_k": 5}</pre>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class RagSearchRequest {

    /** Used when the caller omits {@code top_k}. */
    public static final int DEFAULT_TOP_K = 5;

    /**
     * Upper bound enforced by this backend. The RAG team has not published a
     * limit for {@code top_k}; confirm with them before raising this.
     */
    public static final int MAX_TOP_K = 20;

    @NotBlank(message = "query cannot be empty.")
    @Size(min = 2, max = 1000, message = "query must contain between 2 and 1000 characters.")
    private String query;

    @Pattern(regexp = SupportedStates.REGEX, message = SupportedStates.MESSAGE)
    private String state;

    @JsonProperty("scheme_name")
    @Size(max = 200, message = "scheme_name cannot exceed 200 characters.")
    private String schemeName;

    @JsonProperty("top_k")
    @Min(value = 1, message = "top_k must be between 1 and 20.")
    @Max(value = MAX_TOP_K, message = "top_k must be between 1 and 20.")
    private Integer topK;

    public RagSearchRequest() {
    }

    public RagSearchRequest(String query, String state, String schemeName, Integer topK) {
        this.query = query;
        this.state = state;
        this.schemeName = schemeName;
        this.topK = topK;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getSchemeName() {
        return schemeName;
    }

    public void setSchemeName(String schemeName) {
        this.schemeName = schemeName;
    }

    public Integer getTopK() {
        return topK;
    }

    public void setTopK(Integer topK) {
        this.topK = topK;
    }
}
