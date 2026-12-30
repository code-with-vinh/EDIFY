package com.edify.api.vocabulary;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.edify.api.common.PublishStatus;
import com.edify.api.common.AccessLabel;

public interface VocabularyItemRepository extends JpaRepository<VocabularyItem, Long> {

    List<VocabularyItem> findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus publishStatus);

    List<VocabularyItem> findByPublishStatusAndAccessLabelOrderBySortOrderAscIdAsc(PublishStatus publishStatus, AccessLabel accessLabel);

    long countByPublishStatus(PublishStatus publishStatus);

    long countByPublishStatusAndAccessLabel(PublishStatus publishStatus, AccessLabel accessLabel);

    @Query("""
            select v
            from VocabularyItem v
            where v.publishStatus = :publishStatus
              and (:accessType is null or v.accessLabel = :accessType)
              and (:level is null or lower(v.level) = :level)
              and (:topic is null or lower(v.topic) = :topic)
              and (
                    :learned is null
                    or (:learned = true and exists (
                        select p.id from VocabularyProgress p
                        where p.user.id = :userId and p.vocabularyItem = v
                    ))
                    or (:learned = false and not exists (
                        select p.id from VocabularyProgress p
                        where p.user.id = :userId and p.vocabularyItem = v
                    ))
                  )
            order by v.sortOrder asc, v.id asc
            """)
    Page<VocabularyItem> searchPublished(
            UUID userId,
            PublishStatus publishStatus,
            String level,
            String topic,
            Boolean learned,
            AccessLabel accessType,
            Pageable pageable);

    @Query("""
            select distinct v.level
            from VocabularyItem v
            where v.publishStatus = :publishStatus
              and v.accessLabel in :accessLabels
              and v.level is not null
            order by v.level
            """)
    List<String> findDistinctLevels(PublishStatus publishStatus, Set<AccessLabel> accessLabels);

    @Query("""
            select distinct v.topic
            from VocabularyItem v
            where v.publishStatus = :publishStatus
              and v.accessLabel in :accessLabels
              and v.topic is not null
            order by v.topic
            """)
    List<String> findDistinctTopics(PublishStatus publishStatus, Set<AccessLabel> accessLabels);
}
