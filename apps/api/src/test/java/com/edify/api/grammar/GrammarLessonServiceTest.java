package com.edify.api.grammar;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ModuleType;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.progress.LessonCompletionRepository;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GrammarLessonServiceTest {

    @Autowired
    private GrammarLessonService grammarLessonService;

    @Autowired
    private GrammarLessonRepository grammarLessonRepository;

    @Autowired
    private LessonCompletionRepository completionRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void listOnlyPublishedLessonsAndReflectsCompletion() {
        User user = createStudent("grammar-service@example.com", "grammarservice");
        GrammarLesson published = grammarLessonRepository.save(lesson("Present simple", PublishStatus.PUBLISHED));
        grammarLessonRepository.save(lesson("Draft lesson", PublishStatus.DRAFT));

        var beforeCompletion = grammarLessonService.list(user.getId(), "a2", "daily");
        grammarLessonService.complete(user.getId(), published.getId());
        grammarLessonService.complete(user.getId(), published.getId());
        var afterCompletion = grammarLessonService.list(user.getId(), null, null);

        assertThat(beforeCompletion).hasSize(1);
        assertThat(beforeCompletion.getFirst().completed()).isFalse();
        assertThat(afterCompletion).hasSize(1);
        assertThat(afterCompletion.getFirst().completed()).isTrue();
        assertThat(completionRepository.countByUserIdAndModuleType(user.getId(), ModuleType.GRAMMAR)).isEqualTo(1);
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }

    private GrammarLesson lesson(String title, PublishStatus status) {
        return new GrammarLesson(
                title,
                "A2",
                "Daily",
                List.of("Use present simple for routines."),
                List.of("I work every day."),
                status);
    }
}
