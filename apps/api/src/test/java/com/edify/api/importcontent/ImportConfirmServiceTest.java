package com.edify.api.importcontent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.AccessLabel;
import com.edify.api.common.RoleCode;
import com.edify.api.exception.ImportConflictException;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.importcontent.dto.ImportConfirmRequest;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ImportConfirmServiceTest {

    @Autowired private ImportPreviewService previewService;
    @Autowired private ImportConfirmService confirmService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private GrammarLessonRepository grammarLessonRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void partialCreatesOnlyValidDraftsAndStrictBlocksInvalidRows() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "confirm-" + System.nanoTime());
        var preview = previewService.preview(
                ImportContentType.VOCABULARY,
                new MockMultipartFile("file", "vocab.txt", "text/plain", """
                        word=Allocate;meaning=phan bo;pronunciation=/a/;example=Allocate time;exampleMeaning=Phan bo thoi gian;level=A2
                        word=Broken
                        """.getBytes()),
                staff.getId());

        assertThatThrownBy(() -> confirmService.confirm(new ImportConfirmRequest(preview.job().id(), ImportMode.STRICT, AccessLabel.FREE, null)))
                .isInstanceOf(ImportConflictException.class);

        var result = confirmService.confirm(new ImportConfirmRequest(preview.job().id(), ImportMode.PARTIAL, AccessLabel.FREE, null));
        assertThat(result.createdDrafts()).hasSize(1);
        assertThat(result.createdDrafts().getFirst().accessLabel()).isEqualTo(AccessLabel.FREE);
        assertThat(result.failedRows()).hasSize(1);
        assertThat(vocabularyRepository.findAll()).anyMatch(item -> item.getWord().equals("Allocate"));
    }

    @Test
    void partialImportUsesSelectedPremiumAccessForCreatedVocabularyDrafts() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "premium-confirm-" + System.nanoTime());
        var preview = previewService.preview(
                ImportContentType.VOCABULARY,
                new MockMultipartFile("file", "premium-vocab.txt", "text/plain", """
                        word=PremiumTerm;meaning=chi tiet premium;pronunciation=/p/;example=Premium example;exampleMeaning=Vi du premium;level=B1
                        """.getBytes()),
                staff.getId());

        var result = confirmService.confirm(new ImportConfirmRequest(preview.job().id(), ImportMode.PARTIAL, AccessLabel.PREMIUM, null));
        Long contentId = result.createdDrafts().getFirst().contentId();

        assertThat(result.createdDrafts().getFirst().accessLabel()).isEqualTo(AccessLabel.PREMIUM);
        assertThat(vocabularyRepository.findById(contentId))
                .get()
                .extracting(item -> item.getAccessLabel())
                .isEqualTo(AccessLabel.PREMIUM);
    }

    @Test
    void groupedGrammarRowsCreateOneLessonWithMultipleQuestions() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "grammar-group-" + System.nanoTime());
        var preview = previewService.preview(
                ImportContentType.GRAMMAR,
                new MockMultipartFile("file", "grammar.txt", "text/plain", """
                        title=Present simple;level=A2;topic=Grammar;explanation=Use present simple for routines.;questionText=Which sentence is correct?;optionA=She go to school.;optionB=She goes to school.;correctAnswer=B
                        title=Present simple;level=A2;topic=Grammar;explanation=Use present simple for routines.;questionText=Choose the routine.;optionA=I play tennis every Sunday.;optionB=I played tennis yesterday.;correctAnswer=A
                        """.getBytes()),
                staff.getId());

        var result = confirmService.confirm(new ImportConfirmRequest(preview.job().id(), ImportMode.PARTIAL, AccessLabel.FREE, null));
        Long lessonId = result.createdDrafts().getFirst().contentId();

        assertThat(result.createdDrafts()).hasSize(1);
        assertThat(grammarLessonRepository.findById(lessonId)).isPresent();
        assertThat(questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.GRAMMAR_LESSON,
                lessonId)).hasSize(2);
    }
}
