package com.edify.api.personalization;

import java.time.Instant;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bookmarks")
public class Bookmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 30)
    private PersonalizationContentType contentType;

    @Column(name = "content_id", nullable = false)
    private Long contentId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Bookmark() {
    }

    public Bookmark(User user, PersonalizationContentType contentType, Long contentId) {
        this.user = user;
        this.contentType = contentType;
        this.contentId = contentId;
    }

    public Long getId() { return id; }
    public PersonalizationContentType getContentType() { return contentType; }
    public Long getContentId() { return contentId; }
    public Instant getCreatedAt() { return createdAt; }
}
