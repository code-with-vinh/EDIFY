package com.edify.api.question;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @EntityGraph(attributePaths = "options")
    List<Question> findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
            QuestionOwnerType ownerType,
            Long ownerId);

    void deleteByOwnerTypeAndOwnerId(QuestionOwnerType ownerType, Long ownerId);
}
