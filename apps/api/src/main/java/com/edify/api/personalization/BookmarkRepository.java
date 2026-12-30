package com.edify.api.personalization;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    List<Bookmark> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Bookmark> findByUserIdAndContentTypeAndContentIdIn(
            UUID userId,
            PersonalizationContentType contentType,
            Collection<Long> contentIds);

    boolean existsByUserIdAndContentTypeAndContentId(UUID userId, PersonalizationContentType contentType, Long contentId);

    Optional<Bookmark> findByUserIdAndContentTypeAndContentId(UUID userId, PersonalizationContentType contentType, Long contentId);

    Optional<Bookmark> findByIdAndUserId(Long id, UUID userId);
}
