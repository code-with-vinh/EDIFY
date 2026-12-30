package com.edify.api.importcontent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.common.Skill;
import com.edify.api.question.Question;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.reading.ReadingLesson;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ImportValidationServiceTest {

    @Autowired private ImportValidationService validationService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ReadingLessonRepository readingLessonRepository;
    @Autowired private QuestionRepository questionRepository;

    @Test
    void validatesRequiredFieldsAndDetectsUploadAndExistingDuplicates() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "validation-" + System.nanoTime());
        var job = new ImportJob(ImportContentType.VOCABULARY, "vocab.txt", ".txt", "text/plain", 100, staff);
        var keys = new HashSet<String>();

        var invalid = validationService.validate(job, 1, ImportContentType.VOCABULARY, Map.of("word", "OnlyWord"), keys);
        assertThat(invalid.status()).isEqualTo(ImportRowStatus.INVALID);
        assertThat(invalid.errors()).extracting(ImportRowError::getFieldName).contains("meaning", "level");

        var validPayload = Map.of(
                "word", "Allocate",
                "meaning", "phan bo",
                "pronunciation", "/a/",
                "example", "Allocate time",
                "exampleMeaning", "Phan bo thoi gian",
                "level", "A2");
        var valid = validationService.validate(job, 2, ImportContentType.VOCABULARY, validPayload, keys);
        assertThat(valid.status()).isEqualTo(ImportRowStatus.VALID);

        var duplicateInFile = validationService.validate(job, 3, ImportContentType.VOCABULARY, validPayload, keys);
        assertThat(duplicateInFile.duplicateStatus()).isEqualTo(DuplicateStatus.DUPLICATE_IN_FILE);

        vocabularyRepository.save(new VocabularyItem("Lesson", "Invoice", "hoa don", "/i/", "Send invoice", "Gui hoa don", "A2", "Work", PublishStatus.PUBLISHED));
        var existing = validationService.validate(job, 4, ImportContentType.VOCABULARY, Map.of(
                "word", "Invoice",
                "meaning", "hoa don",
                "pronunciation", "/i/",
                "example", "Send invoice",
                "exampleMeaning", "Gui hoa don",
                "level", "A2"), keys);
        assertThat(existing.duplicateStatus()).isEqualTo(DuplicateStatus.DUPLICATE_EXISTING_CONTENT);
    }

    @Test
    void allowsReadingRowsWithSameTitleWhenQuestionsDiffer() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "reading-validation-" + System.nanoTime());
        var job = new ImportJob(ImportContentType.READING, "reading.txt", ".txt", "text/plain", 100, staff);
        var keys = new HashSet<String>();

        var first = validationService.validate(job, 1, ImportContentType.READING, readingPayload("What did Linh plant?"), keys);
        var second = validationService.validate(job, 2, ImportContentType.READING, readingPayload("Who came to help?"), keys);
        var repeatedQuestion = validationService.validate(job, 3, ImportContentType.READING, readingPayload("What did Linh plant?"), keys);

        assertThat(first.status()).isEqualTo(ImportRowStatus.VALID);
        assertThat(first.duplicateStatus()).isEqualTo(DuplicateStatus.NONE);
        assertThat(second.status()).isEqualTo(ImportRowStatus.VALID);
        assertThat(second.duplicateStatus()).isEqualTo(DuplicateStatus.NONE);
        assertThat(repeatedQuestion.duplicateStatus()).isEqualTo(DuplicateStatus.DUPLICATE_IN_FILE);
    }

    @Test
    void detectsExistingReadingDuplicateByTitleAndQuestionText() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "reading-existing-" + System.nanoTime());
        var job = new ImportJob(ImportContentType.READING, "reading.txt", ".txt", "text/plain", 100, staff);
        var lesson = readingLessonRepository.save(new ReadingLesson(
                "A Weekend at the Community Garden",
                "A2",
                "Community",
                "Linh helped in a garden.",
                PublishStatus.PUBLISHED));
        questionRepository.save(new Question(
                QuestionOwnerType.READING_LESSON,
                lesson.getId(),
                "What did Linh plant?",
                Skill.READING,
                "Community",
                1,
                "The text mentions the garden work."));

        var keys = new HashSet<String>();
        var newQuestion = validationService.validate(job, 1, ImportContentType.READING, readingPayload("Who came to help?"), keys);
        var existingQuestion = validationService.validate(job, 2, ImportContentType.READING, readingPayload("What did Linh plant?"), keys);

        assertThat(newQuestion.duplicateStatus()).isEqualTo(DuplicateStatus.NONE);
        assertThat(existingQuestion.duplicateStatus()).isEqualTo(DuplicateStatus.DUPLICATE_EXISTING_CONTENT);
    }

    @Test
    void rejectsQuestionRowsWhenCorrectAnswerDoesNotMatchOptions() {
        var staff = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "question-format-" + System.nanoTime());
        var job = new ImportJob(ImportContentType.GRAMMAR, "grammar.txt", ".txt", "text/plain", 100, staff);
        var keys = new HashSet<String>();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("title", "Present simple");
        payload.put("level", "A2");
        payload.put("explanation", "Use present simple for routines.");
        payload.put("questionText", "Which sentence is correct?");
        payload.put("optionA", "She go to school.");
        payload.put("optionB", "She goes to school.");
        payload.put("correctAnswer", "C");

        var result = validationService.validate(job, 1, ImportContentType.GRAMMAR, payload, keys);

        assertThat(result.status()).isEqualTo(ImportRowStatus.INVALID);
        assertThat(result.errors())
                .extracting(ImportRowError::getErrorCode)
                .contains("INVALID_CORRECT_ANSWER");
    }

    @Test
    void acceptsAndCleansLabeledAnswerOptions() {
        var normalized = ImportPayloads.normalize(Map.of(
                "options", "A. She go to school.|B. She goes to school.",
                "correctAnswer", "B. She goes to school."));

        assertThat(ImportPayloads.optionValues(normalized))
                .containsExactly("She go to school.", "She goes to school.");
        assertThat(normalized).containsEntry("correctAnswer", "She goes to school.");
    }

    @Test
    void normalizesVietnameseStyleAliasesAndUppercaseControlValues() {
        var normalized = ImportPayloads.normalize(Map.of(
                "tu", "invoice",
                "nghia", "hoa don",
                "phien am", "/in-vois/",
                "vi du", "Please send the invoice.",
                "nghia vi du", "Vui long gui hoa don.",
                "do kho", "a2",
                "dap an", "b"));

        assertThat(normalized)
                .containsEntry("word", "invoice")
                .containsEntry("meaning", "hoa don")
                .containsEntry("pronunciationText", "/in-vois/")
                .containsEntry("exampleSentence", "Please send the invoice.")
                .containsEntry("exampleSentenceMeaning", "Vui long gui hoa don.")
                .containsEntry("level", "A2")
                .containsEntry("correctAnswer", "B");
    }

    private Map<String, Object> readingPayload(String questionText) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("title", "A Weekend at the Community Garden");
        payload.put("level", "A2");
        payload.put("topic", "Community");
        payload.put("passageContent", "On Saturday morning, Linh joined her neighbors at the community garden.");
        payload.put("questionText", questionText);
        payload.put("optionA", "Option A");
        payload.put("optionB", "Option B");
        payload.put("optionC", "Option C");
        payload.put("optionD", "Option D");
        payload.put("correctAnswer", "B");
        payload.put("explanation", "Sample explanation.");
        return payload;
    }
}
