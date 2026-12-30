package com.edify.api.progress;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.AccessLabel;
import com.edify.api.common.ModuleType;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.grammar.GrammarLesson;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.personalization.Bookmark;
import com.edify.api.personalization.BookmarkRepository;
import com.edify.api.personalization.LearningActivityType;
import com.edify.api.personalization.LearningModule;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.FlashcardResponse;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;
import com.edify.api.vocabulary.VocabularyReviewStateService;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProgressSummaryServiceTest {

    @Autowired private ProgressSummaryService progressSummaryService;
    @Autowired private VocabularyReviewStateService reviewStateService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private BookmarkRepository bookmarkRepository;
    @Autowired private GrammarLessonRepository grammarRepository;
    @Autowired private LessonCompletionRepository lessonCompletionRepository;
    @Autowired private StudyActivityService activityService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void vocabularySummaryAggregatesMasteryHardAndBookmarkCounts() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "progress-vocab-" + System.nanoTime());
        var mastered = vocabularyRepository.save(vocabulary("mastered"));
        var hard = vocabularyRepository.save(vocabulary("hard"));
        for (int index = 0; index < 6; index += 1) {
            reviewStateService.record(user.getId(), mastered, FlashcardResponse.ALREADY_KNOWN);
        }
        reviewStateService.record(user.getId(), hard, FlashcardResponse.HARD);
        bookmarkRepository.save(new Bookmark(user, PersonalizationContentType.VOCABULARY, hard.getId()));

        var progress = progressSummaryService.getProgress(user.getId());

        assertThat(progress.vocabulary().studiedWords()).isEqualTo(2);
        assertThat(progress.vocabulary().masteredWords()).isEqualTo(1);
        assertThat(progress.vocabulary().hardWords()).isEqualTo(1);
        assertThat(progress.vocabulary().bookmarkedWords()).isEqualTo(1);
        assertThat(progress.vocabulary().masteryPercentage()).isPositive();
    }

    @Test
    void vocabularySummaryMapsLegacyEasyAndHardIntoKnownUnknownCounts() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "progress-legacy-" + System.nanoTime());
        var easy = vocabularyRepository.save(vocabulary("legacy-easy"));
        var hard = vocabularyRepository.save(vocabulary("legacy-hard"));

        reviewStateService.record(user.getId(), easy, FlashcardResponse.EASY);
        reviewStateService.record(user.getId(), hard, FlashcardResponse.HARD);

        var progress = progressSummaryService.getProgress(user.getId());

        assertThat(progress.vocabulary().knownWords()).isEqualTo(1);
        assertThat(progress.vocabulary().unknownWords()).isEqualTo(1);
        assertThat(progress.vocabulary().easyWords()).isEqualTo(1);
        assertThat(progress.vocabulary().hardWords()).isEqualTo(1);
    }

    @Test
    void moduleProgressUsesOnlyAccessiblePublishedDenominatorsForFreeLearners() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "progress-denominator-" + System.nanoTime());
        var free = grammarRepository.save(grammar("Free lesson", AccessLabel.FREE));
        grammarRepository.save(grammar("Premium lesson", AccessLabel.PREMIUM));
        lessonCompletionRepository.save(new LessonCompletion(user, ModuleType.GRAMMAR, free.getId()));

        var progress = progressSummaryService.getProgress(user.getId());
        var grammar = progress.modules().stream()
                .filter(module -> module.module() == ModuleType.GRAMMAR)
                .findFirst()
                .orElseThrow();

        assertThat(grammar.accessiblePublishedCount()).isEqualTo(1);
        assertThat(grammar.completedCount()).isEqualTo(1);
        assertThat(grammar.completionPercentage()).isEqualByComparingTo("100.00");
    }

    @Test
    void progressIncludesLastActivityByModuleForCurrentUserOnly() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "progress-activity-" + System.nanoTime());
        var other = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "progress-activity-other-" + System.nanoTime());
        activityService.record(user.getId(), LearningActivityType.PROGRESS_VIEWED, LearningModule.PROGRESS, null, null, "Progress", "Viewed progress", null, null);
        activityService.record(other.getId(), LearningActivityType.QUIZ_SUBMITTED, LearningModule.QUIZ, PersonalizationContentType.QUIZ, 99L, "Other quiz", "Other activity", null, null);

        var progress = progressSummaryService.getProgress(user.getId());

        assertThat(progress.lastActivityByModule()).containsKey(LearningModule.PROGRESS);
        assertThat(progress.lastActivities()).extracting("summary").contains("Viewed progress");
        assertThat(progress.lastActivities()).extracting("summary").doesNotContain("Other activity");
    }

    private VocabularyItem vocabulary(String word) {
        return new VocabularyItem("Lesson", word, "meaning", "/w/", "example", "vi", "A2", "Business", PublishStatus.PUBLISHED);
    }

    private GrammarLesson grammar(String title, AccessLabel accessLabel) {
        GrammarLesson lesson = new GrammarLesson(title, "A2", "Grammar", List.of("Explain"), List.of("Example"), PublishStatus.PUBLISHED);
        lesson.updateAccessLabel(accessLabel);
        return lesson;
    }
}
