package com.edify.api.grammar;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.common.PublishStatus;

public interface GrammarLessonRepository extends JpaRepository<GrammarLesson, Long> {

    List<GrammarLesson> findByPublishStatusOrderByIdAsc(PublishStatus publishStatus);

    long countByPublishStatus(PublishStatus publishStatus);
}
