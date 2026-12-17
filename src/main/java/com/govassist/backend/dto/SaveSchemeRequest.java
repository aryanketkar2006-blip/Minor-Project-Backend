package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/saved-schemes}.
 *
 * <p>Accepts {@code schemeName} and, for convenience, the RAG source spelling
 * {@code scheme_name}, so the frontend can post a source card's fields directly.
 * Nothing about the owner is accepted from the body.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SaveSchemeRequest {

    @JsonAlias("scheme_name")
    @NotBlank(message = "schemeName cannot be empty.")
    @Size(max = 255, message = "schemeName cannot exceed 255 characters.")
    private String schemeName;

    @Pattern(regexp = SupportedStates.REGEX, message = SupportedStates.MESSAGE)
    private String state;

    @Size(max = 500, message = "title cannot exceed 500 characters.")
    private String title;

    /** Only http(s) links are stored, so a saved URL can never be a javascript: link. */
    @Size(max = 2048, message = "url cannot exceed 2048 characters.")
    @Pattern(regexp = "^https?://\\S+$", message = "url must be an http:// or https:// link.")
    private String url;

    @Size(max = 5000, message = "snippet cannot exceed 5000 characters.")
    private String snippet;

    public SaveSchemeRequest() {
    }

    public String getSchemeName() {
        return schemeName;
    }

    public void setSchemeName(String schemeName) {
        this.schemeName = schemeName;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }
}
