package com.govassist.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * A citation stored with an assistant {@link ChatMessage}, so that reopening an
 * old conversation still shows the sources (including their state) that
 * supported the answer. Mirrors the RAG source record.
 *
 * <p>{@code sourceId} is the citation number used in the answer text ("[1]");
 * it is preserved exactly as RAG returned it.
 */
@Embeddable
public class ChatMessageSource {

    @Column(name = "source_id")
    private Integer sourceId;

    @Column(name = "scheme_name", length = 255)
    private String schemeName;

    @Column(length = 100)
    private String state;

    @Column(length = 500)
    private String title;

    @Column(length = 2048)
    private String url;

    @Column(name = "page_number")
    private Integer page;

    @Column(name = "verified_on", length = 50)
    private String verifiedOn;

    @Column(columnDefinition = "TEXT")
    private String snippet;

    public ChatMessageSource() {
    }

    public Integer getSourceId() {
        return sourceId;
    }

    public void setSourceId(Integer sourceId) {
        this.sourceId = sourceId;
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
