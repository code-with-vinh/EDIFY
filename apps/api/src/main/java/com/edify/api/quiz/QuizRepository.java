package com.edify.api.quiz;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.edify.api.common.PublishStatus;

public interface QuizRepository extends JpaRepository<Quiz, Long> {

    List<Quiz> findByPublishStatusOrderByIdAsc(PublishStatus publishStatus);

    long countByPublishStatus(PublishStatus publishStatus);
}
