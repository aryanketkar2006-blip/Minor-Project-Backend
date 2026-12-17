package com.govassist.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * A scheme bookmarked by a user.
 *
 * <p>Identity of a bookmark is (user, scheme name, state), normalised into
 * {@link #schemeKey}. The RAG citation {@code id} is deliberately <em>not</em>
 * used: it is just the "[1]" position inside one answer and changes per query.
 * A unique constraint on (user_id, scheme_key) stops duplicates even under
 * concurrent requests.
 */
@Entity
@Table(
        name = "saved_schemes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_saved_scheme_user_key",
                columnNames = {"user_id", "scheme_key"}
        ),
        indexes = @Index(name = "idx_saved_scheme_user", columnList = "user_id")
)
public class SavedScheme {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserProfile user;

    @Column(name = "scheme_name", nullable = false, length = 255)
    private String schemeName;

    @Column(length = 100)
    private String state;

    @Column(length = 500)
    private String title;

    @Column(length = 2048)
    private String url;

    @Column(columnDefinition = "TEXT")
    private String snippet;

    @Column(name = "scheme_key", nullable = false, length = 400)
    private String schemeKey;

    @Column(name = "saved_on", nullable = false)
    private Instant savedOn;

    public SavedScheme() {
    }

    @PrePersist
    protected void onCreate() {
        if (savedOn == null) {
            savedOn = Instant.now();
        }
    }

    /** Normalised identity of a scheme within one state: case- and whitespace-insensitive. */
    public static String keyFor(String schemeName, String state) {
        return normalise(schemeName) + "|" + normalise(state);
    }

    private static String normalise(String value) {
        if (value == null) {
            return "";
        }
        return value.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public UUID getId() {
        return id;
    }

    public UserProfile getUser() {
        return user;
    }

    public void setUser(UserProfile user) {
        this.user = user;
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

    public String getSchemeKey() {
        return schemeKey;
    }

    public void setSchemeKey(String schemeKey) {
        this.schemeKey = schemeKey;
    }

    public Instant getSavedOn() {
        return savedOn;
    }

    public void setSavedOn(Instant savedOn) {
        this.savedOn = savedOn;
    }
}
