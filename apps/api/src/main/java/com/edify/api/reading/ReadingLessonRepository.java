package com.edify.api.reading;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.common.PublishStatus;

public interface ReadingLessonRepository extends JpaRepository<ReadingLesson, Long> {

    List<ReadingLesson> findByPublishStatusOrderByIdAsc(PublishStatus publishStatus);

    long countByPublishStatus(PublishStatus publishStatus);
}
