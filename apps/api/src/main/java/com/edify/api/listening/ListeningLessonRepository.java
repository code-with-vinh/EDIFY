package com.edify.api.listening;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.common.PublishStatus;

public interface ListeningLessonRepository extends JpaRepository<ListeningLesson, Long> {

    List<ListeningLesson> findByPublishStatusOrderByIdAsc(PublishStatus publishStatus);

    long countByPublishStatus(PublishStatus publishStatus);
}
