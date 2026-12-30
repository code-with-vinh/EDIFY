package com.edify.api.practice;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/practice")
public class PracticeController {

    private final PracticeQuestionRepository repository;

    public PracticeController(PracticeQuestionRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{skill}")
    public List<PracticeQuestionResponse> listQuestions(@PathVariable String skill) {
        PracticeSkill practiceSkill = PracticeSkill.valueOf(skill.toUpperCase());
        return repository.findBySkillOrderByIdAsc(practiceSkill).stream()
                .map(PracticeQuestionResponse::from)
                .toList();
    }
}
