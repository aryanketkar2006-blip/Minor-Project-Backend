package com.govassist.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One cited source record returned by the RAG service ({@code /v1/chat} and
 * {@code /v1/search}) and passed through to the frontend unchanged.
 *
 * <p>{@link #id} is the citation number used in the answer text (e.g. "[1]");
 * it is only meaningful within a single response and must be preserved as-is.
 * Unknown properties are ignored so additive RAG changes cannot break us.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RagSource {

    private Integer id;

    @JsonProperty("scheme_name")
    private String schemeName;

    /** State this source belongs to (as returned by RAG); may be null. */
    private String state;

    private String title;

    private String url;

    private Integer page;

    @JsonProperty("verified_on")
    private String verifiedOn;

    private String snippet;

    public RagSource() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public String getVerifiedOn() {
        return verifiedOn;
    }

    public void setVerifiedOn(String verifiedOn) {
        this.verifiedOn = verifiedOn;
    }

    public String getSnippet() {
        return snippet;
    }

    public void setSnippet(String snippet) {
        this.snippet = snippet;
    }
}
