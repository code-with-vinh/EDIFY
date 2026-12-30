package com.edify.api.importcontent;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.vocabulary.VocabularyItemRepository;

@Service
public class ImportDuplicateService {

    private final VocabularyItemRepository vocabularyItemRepository;
    private final GrammarLessonRepository grammarLessonRepository;
    private final ListeningLessonRepository listeningLessonRepository;
    private final ReadingLessonRepository readingLessonRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;

    public ImportDuplicateService(
            VocabularyItemRepository vocabularyItemRepository,
            GrammarLessonRepository grammarLessonRepository,
            ListeningLessonRepository listeningLessonRepository,
            ReadingLessonRepository readingLessonRepository,
            QuizRepository quizRepository,
            QuestionRepository questionRepository) {
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.grammarLessonRepository = grammarLessonRepository;
        this.listeningLessonRepository = listeningLessonRepository;
        this.readingLessonRepository = readingLessonRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
    }

    public DuplicateStatus detect(ImportContentType contentType, Map<String, Object> payload, Set<String> uploadKeys) {
        String key = duplicateKey(contentType, payload);
        if (key.isBlank()) {
            return DuplicateStatus.NONE;
        }
        if (!uploadKeys.add(key)) {
            return DuplicateStatus.DUPLICATE_IN_FILE;
        }
        return exists(contentType, payload) ? DuplicateStatus.DUPLICATE_EXISTING_CONTENT : DuplicateStatus.NONE;
    }

    public String duplicateKey(ImportContentType contentType, Map<String, Object> payload) {
        return switch (contentType) {
            case VOCABULARY -> normalize(ImportPayloads.text(payload, "word")) + "|" + normalize(ImportPayloads.text(payload, "meaning"));
            case GRAMMAR, LISTENING -> lessonQuestionKey(payload);
            case READING, QUIZ ->
                    normalize(ImportPayloads.text(payload, "title")) + "|" + normalize(ImportPayloads.text(payload, "questionText"));
        };
    }

    private String lessonQuestionKey(Map<String, Object> payload) {
        String title = normalize(ImportPayloads.text(payload, "title"));
        String questionText = normalize(ImportPayloads.text(payload, "questionText"));
        return questionText.isBlank() ? title : title + "|" + questionText;
    }

    private boolean exists(ImportContentType contentType, Map<String, Object> payload) {
        String title = normalize(ImportPayloads.text(payload, "title"));
        String vocabularyKey = normalize(ImportPayloads.text(payload, "word")) + "|" + normalize(ImportPayloads.text(payload, "meaning"));
        return switch (contentType) {
            case VOCABULARY -> vocabularyItemRepository.findAll().stream()
                    .anyMatch(item -> vocabularyKey.equals(normalize(item.getWord()) + "|" + normalize(item.getMeaning())));
            case GRAMMAR -> grammarLessonRepository.findAll().stream()
                    .anyMatch(lesson -> title.equals(normalize(lesson.getTitle())));
            case LISTENING -> listeningLessonRepository.findAll().stream()
                    .anyMatch(lesson -> title.equals(normalize(lesson.getTitle())));
            case READING -> readingQuestionExists(title, normalize(ImportPayloads.text(payload, "questionText")));
            case QUIZ -> quizQuestionExists(title, normalize(ImportPayloads.text(payload, "questionText")));
        };
    }

    private boolean readingQuestionExists(String title, String questionText) {
        return readingLessonRepository.findAll().stream()
                .filter(lesson -> title.equals(normalize(lesson.getTitle())))
                .anyMatch(lesson -> existingQuestionExists(
                        QuestionOwnerType.READING_LESSON,
                        lesson.getId(),
                        questionText));
    }

    private boolean quizQuestionExists(String title, String questionText) {
        return quizRepository.findAll().stream()
                .filter(quiz -> title.equals(normalize(quiz.getTitle())))
                .anyMatch(quiz -> existingQuestionExists(
                        QuestionOwnerType.QUIZ,
                        quiz.getId(),
                        questionText));
    }

    private boolean existingQuestionExists(QuestionOwnerType ownerType, Long ownerId, String questionText) {
        if (questionText.isBlank()) {
            return true;
        }
        return questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(ownerType, ownerId)
                .stream()
                .anyMatch(question -> questionText.equals(normalize(question.getPrompt())));
    }

    public Set<String> newUploadKeySet() {
        return new HashSet<>();
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
