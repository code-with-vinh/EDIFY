package com.edify.api.content;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.PublishStatus;
import com.edify.api.content.dto.PublishAllResponse;
import com.edify.api.content.dto.PublishResponse;
import com.edify.api.grammar.GrammarLesson;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.listening.ListeningLesson;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.quiz.Quiz;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.reading.ReadingLesson;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@Service
public class ContentWorkflowService {

    private final VocabularyItemRepository vocabularyItemRepository;
    private final GrammarLessonRepository grammarLessonRepository;
    private final ListeningLessonRepository listeningLessonRepository;
    private final ReadingLessonRepository readingLessonRepository;
    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;

    public ContentWorkflowService(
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

    @Transactional
    public PublishResponse publish(String contentType, Long id) {
        return switch (contentType.toLowerCase()) {
            case "vocabulary" -> publishVocabulary(id);
            case "grammar" -> publishGrammar(id);
            case "listening" -> publishListening(id);
            case "reading" -> publishReading(id);
            case "quiz" -> publishQuiz(id);
            default -> throw new IllegalArgumentException("Unsupported content type");
        };
    }

    @Transactional
    public PublishAllResponse publishAllValidDrafts(String contentType) {
        return switch (contentType.toLowerCase()) {
            case "vocabulary" -> publishValidAndDeleteInvalid(
                    vocabularyItemRepository.findByPublishStatusOrderBySortOrderAscIdAsc(PublishStatus.DRAFT),
                    VocabularyItem::getId,
                    item -> validateVocabulary(item.getId(), item),
                    item -> publishVocabulary(item.getId()),
                    vocabularyItemRepository::delete);
            case "grammar" -> publishValidAndDeleteInvalid(
                    grammarLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.DRAFT),
                    GrammarLesson::getId,
                    lesson -> validateGrammar(lesson.getId(), lesson),
                    lesson -> publishGrammar(lesson.getId()),
                    lesson -> deleteLessonQuestionsAndEntity(QuestionOwnerType.GRAMMAR_LESSON, lesson.getId(), grammarLessonRepository::delete, lesson));
            case "listening" -> publishValidAndDeleteInvalid(
                    listeningLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.DRAFT),
                    ListeningLesson::getId,
                    lesson -> validateListening(lesson.getId(), lesson),
                    lesson -> publishListening(lesson.getId()),
                    lesson -> deleteLessonQuestionsAndEntity(QuestionOwnerType.LISTENING_LESSON, lesson.getId(), listeningLessonRepository::delete, lesson));
            case "reading" -> publishValidAndDeleteInvalid(
                    readingLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.DRAFT),
                    ReadingLesson::getId,
                    lesson -> validateReading(lesson.getId(), lesson),
                    lesson -> publishReading(lesson.getId()),
                    lesson -> deleteLessonQuestionsAndEntity(QuestionOwnerType.READING_LESSON, lesson.getId(), readingLessonRepository::delete, lesson));
            case "quiz" -> publishValidAndDeleteInvalid(
                    quizRepository.findByPublishStatusOrderByIdAsc(PublishStatus.DRAFT),
                    Quiz::getId,
                    quiz -> validateQuiz(quiz.getId(), quiz),
                    quiz -> publishQuiz(quiz.getId()),
                    quiz -> deleteLessonQuestionsAndEntity(QuestionOwnerType.QUIZ, quiz.getId(), quizRepository::delete, quiz));
            default -> throw new IllegalArgumentException("Unsupported content type");
        };
    }

    @Transactional
    public void archive(String contentType, Long id) {
        switch (contentType.toLowerCase()) {
            case "vocabulary" -> vocabularyItemRepository.findById(id).orElseThrow().updateStatus(PublishStatus.ARCHIVED);
            case "grammar" -> grammarLessonRepository.findById(id).orElseThrow().updateStatus(PublishStatus.ARCHIVED);
            case "listening" -> listeningLessonRepository.findById(id).orElseThrow().updateStatus(PublishStatus.ARCHIVED);
            case "reading" -> readingLessonRepository.findById(id).orElseThrow().updateStatus(PublishStatus.ARCHIVED);
            case "quiz" -> quizRepository.findById(id).orElseThrow().updateStatus(PublishStatus.ARCHIVED);
            default -> throw new IllegalArgumentException("Unsupported content type");
        }
    }

    private PublishResponse publishVocabulary(Long id) {
        VocabularyItem item = vocabularyItemRepository.findById(id).orElseThrow();
        validateVocabulary(id, item);
        item.updateStatus(PublishStatus.PUBLISHED);
        return new PublishResponse(id, "vocabulary", item.getPublishStatus());
    }

    private PublishResponse publishGrammar(Long id) {
        GrammarLesson lesson = grammarLessonRepository.findById(id).orElseThrow();
        validateGrammar(id, lesson);
        lesson.updateStatus(PublishStatus.PUBLISHED);
        return new PublishResponse(id, "grammar", lesson.getPublishStatus());
    }

    private PublishResponse publishListening(Long id) {
        ListeningLesson lesson = listeningLessonRepository.findById(id).orElseThrow();
        validateListening(id, lesson);
        lesson.updateStatus(PublishStatus.PUBLISHED);
        return new PublishResponse(id, "listening", lesson.getPublishStatus());
    }

    private PublishResponse publishReading(Long id) {
        ReadingLesson lesson = readingLessonRepository.findById(id).orElseThrow();
        validateReading(id, lesson);
        lesson.updateStatus(PublishStatus.PUBLISHED);
        return new PublishResponse(id, "reading", lesson.getPublishStatus());
    }

    private PublishResponse publishQuiz(Long id) {
        Quiz quiz = quizRepository.findById(id).orElseThrow();
        validateQuiz(id, quiz);
        quiz.updateStatus(PublishStatus.PUBLISHED);
        return new PublishResponse(id, "quiz", quiz.getPublishStatus());
    }

    private void validateVocabulary(Long id, VocabularyItem item) {
        ensureDraft(item.getPublishStatus());
        requireText(item.getLessonTitle(), "Lesson title is required");
        requireText(item.getWord(), "Word is required");
        requireText(item.getMeaning(), "Meaning is required");
        requireText(item.getLevel(), "Level is required");
        requireText(item.getTopic(), "Topic is required");
    }

    private void validateGrammar(Long id, GrammarLesson lesson) {
        ensureDraft(lesson.getPublishStatus());
        requireText(lesson.getTitle(), "Title is required");
        requireText(lesson.getLevel(), "Level is required");
        requireText(lesson.getTopic(), "Topic is required");
        if (lesson.getExplanationBlocks() == null || lesson.getExplanationBlocks().isEmpty()) {
            throw new IllegalArgumentException("Explanation is required");
        }
        validateQuestions(QuestionOwnerType.GRAMMAR_LESSON, id, false);
    }

    private void validateListening(Long id, ListeningLesson lesson) {
        ensureDraft(lesson.getPublishStatus());
        requireText(lesson.getTitle(), "Title is required");
        requireText(lesson.getLevel(), "Level is required");
        requireText(lesson.getTopic(), "Topic is required");
        requireText(lesson.getAudioUrl(), "Audio URL is required");
        requireText(lesson.getTranscript(), "Transcript is required");
        validateQuestions(QuestionOwnerType.LISTENING_LESSON, id, true);
    }

    private void validateReading(Long id, ReadingLesson lesson) {
        ensureDraft(lesson.getPublishStatus());
        requireText(lesson.getTitle(), "Title is required");
        requireText(lesson.getLevel(), "Level is required");
        requireText(lesson.getTopic(), "Topic is required");
        requireText(lesson.getPassageContent(), "Passage content is required");
        validateQuestions(QuestionOwnerType.READING_LESSON, id, true);
    }

    private void validateQuiz(Long id, Quiz quiz) {
        ensureDraft(quiz.getPublishStatus());
        requireText(quiz.getTitle(), "Title is required");
        validateQuestions(QuestionOwnerType.QUIZ, id, true);
    }

    private <T> PublishAllResponse publishValidAndDeleteInvalid(
            List<T> drafts,
            Function<T, Long> idReader,
            Consumer<T> validator,
            Function<T, PublishResponse> publisher,
            Consumer<T> deleteInvalid) {
        List<PublishResponse> published = new ArrayList<>();
        List<Long> deletedInvalidIds = new ArrayList<>();

        for (T draft : drafts) {
            try {
                validator.accept(draft);
                published.add(publisher.apply(draft));
            } catch (IllegalArgumentException exception) {
                deletedInvalidIds.add(idReader.apply(draft));
                deleteInvalid.accept(draft);
            }
        }

        return new PublishAllResponse(
                published.size(),
                deletedInvalidIds.size(),
                published,
                deletedInvalidIds);
    }

    private <T> void deleteLessonQuestionsAndEntity(
            QuestionOwnerType ownerType,
            Long ownerId,
            Consumer<T> deleteEntity,
            T entity) {
        questionRepository.deleteByOwnerTypeAndOwnerId(ownerType, ownerId);
        deleteEntity.accept(entity);
    }

    private void validateQuestions(QuestionOwnerType ownerType, Long ownerId, boolean required) {
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(ownerType, ownerId);
        if (required && questions.isEmpty()) {
            throw new IllegalArgumentException("At least one question is required");
        }
        for (var question : questions) {
            if (question.getOptions().size() < 2) {
                throw new IllegalArgumentException("Each question requires at least two answer options");
            }
            long correctCount = question.getOptions().stream().filter(option -> option.isCorrect()).count();
            if (correctCount != 1) {
                throw new IllegalArgumentException("Each question requires exactly one correct answer");
            }
        }
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private void ensureDraft(PublishStatus status) {
        if (status != PublishStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft content can be published");
        }
    }
}
