package com.edify.api.importcontent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.Skill;
import com.edify.api.content.QuestionContentService;
import com.edify.api.content.dto.AnswerOptionContentRequest;
import com.edify.api.content.dto.QuestionContentRequest;
import com.edify.api.exception.ImportConflictException;
import com.edify.api.grammar.GrammarLesson;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.importcontent.dto.ImportConfirmRequest;
import com.edify.api.importcontent.dto.ImportConfirmResponse;
import com.edify.api.listening.ListeningLesson;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.quiz.Quiz;
import com.edify.api.quiz.QuizRepository;
import com.edify.api.reading.ReadingLesson;
import com.edify.api.reading.ReadingLessonRepository;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@Service
public class ImportConfirmService {

    private final ImportJobRepository importJobRepository;
    private final ImportPreviewRowRepository rowRepository;
    private final ImportValidationService validationService;
    private final VocabularyItemRepository vocabularyItemRepository;
    private final GrammarLessonRepository grammarLessonRepository;
    private final ListeningLessonRepository listeningLessonRepository;
    private final ReadingLessonRepository readingLessonRepository;
    private final QuizRepository quizRepository;
    private final QuestionContentService questionContentService;
    private final ImportMapper importMapper;

    public ImportConfirmService(
            ImportJobRepository importJobRepository,
            ImportPreviewRowRepository rowRepository,
            ImportValidationService validationService,
            VocabularyItemRepository vocabularyItemRepository,
            GrammarLessonRepository grammarLessonRepository,
            ListeningLessonRepository listeningLessonRepository,
            ReadingLessonRepository readingLessonRepository,
            QuizRepository quizRepository,
            QuestionContentService questionContentService,
            ImportMapper importMapper) {
        this.importJobRepository = importJobRepository;
        this.rowRepository = rowRepository;
        this.validationService = validationService;
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.grammarLessonRepository = grammarLessonRepository;
        this.listeningLessonRepository = listeningLessonRepository;
        this.readingLessonRepository = readingLessonRepository;
        this.quizRepository = quizRepository;
        this.questionContentService = questionContentService;
        this.importMapper = importMapper;
    }

    @Transactional
    public ImportConfirmResponse confirm(ImportConfirmRequest request) {
        ImportJob job = importJobRepository.findById(request.importJobId())
                .or(() -> rowRepository.findById(request.importJobId()).map(ImportPreviewRow::getImportJob))
                .orElseThrow();
        if (job.getStatus() != ImportJobStatus.PREVIEWED) {
            throw new ImportConflictException("Only previewed import jobs can be confirmed");
        }
        AccessLabel accessLabel = request.accessLabel();

        Map<Long, Map<String, Object>> corrections = new LinkedHashMap<>();
        if (request.rowCorrections() != null) {
            request.rowCorrections().forEach(correction -> corrections.put(correction.rowId(), correction.correctedPayload()));
        }

        var uploadKeys = new java.util.HashSet<String>();
        List<ImportPreviewRow> rows = rowRepository.findByImportJobIdOrderByRowNumberAsc(job.getId());
        for (ImportPreviewRow row : rows) {
            if (corrections.containsKey(row.getId())) {
                row.applyCorrection(ImportPayloads.normalize(corrections.get(row.getId())));
            }
            ImportValidationResult result = validationService.validate(job, row.getRowNumber(), row.getContentType(), row.getNormalizedPayload(), uploadKeys);
            row.replaceValidation(result.status(), result.duplicateStatus(), result.warnings(), result.errors());
        }
        job.updatePreviewCounts();

        boolean hasBlockingRows = rows.stream().anyMatch(row -> row.getValidationStatus() == ImportRowStatus.INVALID || row.getDuplicateStatus() != DuplicateStatus.NONE);
        if (request.importMode() == ImportMode.STRICT && hasBlockingRows) {
            throw new ImportConflictException("Strict import cannot continue while invalid or duplicate rows remain");
        }

        List<ImportConfirmResponse.CreatedDraft> createdDrafts = new ArrayList<>();
        List<ImportPreviewRow> failedRows = new ArrayList<>();
        if (job.getContentType() != ImportContentType.VOCABULARY) {
            confirmGroupedQuestionContent(rows, job.getContentType(), accessLabel, createdDrafts, failedRows);
        } else {
            for (ImportPreviewRow row : rows) {
                if (row.getValidationStatus() != ImportRowStatus.VALID || row.getDuplicateStatus() != DuplicateStatus.NONE) {
                    failedRows.add(row);
                    continue;
                }
                ImportConfirmResponse.CreatedDraft draft = createDraft(row, accessLabel);
                createdDrafts.add(draft);
                row.markCreated(draft.contentType(), draft.contentId());
            }
        }

        job.complete(request.importMode(), createdDrafts.size(), failedRows.size());
        return new ImportConfirmResponse(
                importMapper.toSummary(job),
                createdDrafts,
                failedRows.stream().map(importMapper::toRowResponse).toList());
    }

    private ImportConfirmResponse.CreatedDraft createDraft(ImportPreviewRow row, AccessLabel accessLabel) {
        Map<String, Object> payload = row.getNormalizedPayload();
        return switch (row.getContentType()) {
            case VOCABULARY -> createVocabulary(payload, accessLabel);
            case GRAMMAR -> createGrammar(payload, accessLabel);
            case LISTENING -> createListening(payload, accessLabel);
            case READING -> createReading(payload, accessLabel);
            case QUIZ -> createQuiz(payload, accessLabel);
        };
    }

    private void confirmGroupedQuestionContent(
            List<ImportPreviewRow> rows,
            ImportContentType contentType,
            AccessLabel accessLabel,
            List<ImportConfirmResponse.CreatedDraft> createdDrafts,
            List<ImportPreviewRow> failedRows) {
        Map<String, List<ImportPreviewRow>> groups = rows.stream()
                .filter(row -> {
                    boolean valid = row.getValidationStatus() == ImportRowStatus.VALID
                            && row.getDuplicateStatus() == DuplicateStatus.NONE;
                    if (!valid) {
                        failedRows.add(row);
                    }
                    return valid;
                })
                .collect(Collectors.groupingBy(
                        row -> ImportPayloads.text(row.getNormalizedPayload(), "title").trim().toLowerCase(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        for (List<ImportPreviewRow> groupRows : groups.values()) {
            List<Map<String, Object>> payloads = groupRows.stream().map(ImportPreviewRow::getNormalizedPayload).toList();
            ImportConfirmResponse.CreatedDraft draft = switch (contentType) {
                case GRAMMAR -> createGrammar(payloads, accessLabel);
                case LISTENING -> createListening(payloads, accessLabel);
                case READING -> createReading(payloads, accessLabel);
                case QUIZ -> createQuiz(payloads, accessLabel);
                case VOCABULARY -> throw new IllegalArgumentException("Vocabulary rows are not grouped");
            };
            createdDrafts.add(draft);
            groupRows.forEach(row -> row.markCreated(draft.contentType(), draft.contentId()));
        }
    }

    private ImportConfirmResponse.CreatedDraft createVocabulary(Map<String, Object> payload, AccessLabel accessLabel) {
        VocabularyItem item = vocabularyItemRepository.save(new VocabularyItem(
                fallback(payload, "lessonTitle", "Vocabulary Import"),
                ImportPayloads.text(payload, "word"),
                ImportPayloads.text(payload, "meaning"),
                ImportPayloads.text(payload, "pronunciationText"),
                ImportPayloads.text(payload, "exampleSentence"),
                ImportPayloads.text(payload, "exampleSentenceMeaning"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                PublishStatus.DRAFT));
        item.updateAccessLabel(accessLabel);
        return new ImportConfirmResponse.CreatedDraft("vocabulary", item.getId(), item.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createGrammar(Map<String, Object> payload, AccessLabel accessLabel) {
        GrammarLesson lesson = grammarLessonRepository.save(new GrammarLesson(
                ImportPayloads.text(payload, "title"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                splitLines(ImportPayloads.text(payload, "explanation")),
                splitLines(ImportPayloads.text(payload, "examples", "exampleSentence")),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(accessLabel);
        addOptionalQuestion(QuestionOwnerType.GRAMMAR_LESSON, lesson.getId(), payload, Skill.GRAMMAR);
        return new ImportConfirmResponse.CreatedDraft("grammar", lesson.getId(), lesson.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createGrammar(List<Map<String, Object>> payloads, AccessLabel accessLabel) {
        Map<String, Object> payload = payloads.getFirst();
        GrammarLesson lesson = grammarLessonRepository.save(new GrammarLesson(
                ImportPayloads.text(payload, "title"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                splitLines(ImportPayloads.text(payload, "explanation")),
                splitLines(ImportPayloads.text(payload, "examples", "exampleSentence")),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(accessLabel);
        replaceImportedQuestions(
                QuestionOwnerType.GRAMMAR_LESSON,
                lesson.getId(),
                payloads,
                Skill.GRAMMAR);
        return new ImportConfirmResponse.CreatedDraft("grammar", lesson.getId(), lesson.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createListening(Map<String, Object> payload, AccessLabel accessLabel) {
        ListeningLesson lesson = listeningLessonRepository.save(new ListeningLesson(
                ImportPayloads.text(payload, "title"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "audioUrl"),
                ImportPayloads.text(payload, "transcript"),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(accessLabel);
        addOptionalQuestion(QuestionOwnerType.LISTENING_LESSON, lesson.getId(), payload, Skill.LISTENING);
        return new ImportConfirmResponse.CreatedDraft("listening", lesson.getId(), lesson.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createListening(List<Map<String, Object>> payloads, AccessLabel accessLabel) {
        Map<String, Object> payload = payloads.getFirst();
        ListeningLesson lesson = listeningLessonRepository.save(new ListeningLesson(
                ImportPayloads.text(payload, "title"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "audioUrl"),
                ImportPayloads.text(payload, "transcript"),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(accessLabel);
        replaceImportedQuestions(
                QuestionOwnerType.LISTENING_LESSON,
                lesson.getId(),
                payloads,
                Skill.LISTENING);
        return new ImportConfirmResponse.CreatedDraft("listening", lesson.getId(), lesson.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createReading(Map<String, Object> payload, AccessLabel accessLabel) {
        ReadingLesson lesson = readingLessonRepository.save(new ReadingLesson(
                ImportPayloads.text(payload, "title"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "passageContent"),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(accessLabel);
        addOptionalQuestion(QuestionOwnerType.READING_LESSON, lesson.getId(), payload, Skill.READING);
        return new ImportConfirmResponse.CreatedDraft("reading", lesson.getId(), lesson.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createReading(List<Map<String, Object>> payloads, AccessLabel accessLabel) {
        Map<String, Object> payload = payloads.getFirst();
        ReadingLesson lesson = readingLessonRepository.save(new ReadingLesson(
                ImportPayloads.text(payload, "title"),
                ImportPayloads.text(payload, "level"),
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "passageContent"),
                PublishStatus.DRAFT));
        lesson.updateAccessLabel(accessLabel);
        List<QuestionContentRequest> questions = payloads.stream()
                .filter(candidate -> !ImportPayloads.text(candidate, "questionText").isBlank())
                .map(candidate -> toQuestion(candidate, Skill.READING))
                .toList();
        if (!questions.isEmpty()) {
            questionContentService.replaceQuestions(QuestionOwnerType.READING_LESSON, lesson.getId(), questions);
        }
        return new ImportConfirmResponse.CreatedDraft("reading", lesson.getId(), lesson.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createQuiz(Map<String, Object> payload, AccessLabel accessLabel) {
        Skill skill = parseSkill(ImportPayloads.text(payload, "skill"));
        Quiz quiz = quizRepository.save(new Quiz(
                ImportPayloads.text(payload, "title"),
                skill,
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "level"),
                ImportPayloads.text(payload, "description"),
                PublishStatus.DRAFT));
        quiz.updateAccessLabel(accessLabel);
        questionContentService.replaceQuestions(QuestionOwnerType.QUIZ, quiz.getId(), List.of(toQuestion(payload, skill)));
        return new ImportConfirmResponse.CreatedDraft("quiz", quiz.getId(), quiz.getAccessLabel());
    }

    private ImportConfirmResponse.CreatedDraft createQuiz(List<Map<String, Object>> payloads, AccessLabel accessLabel) {
        Map<String, Object> payload = payloads.getFirst();
        Skill skill = parseSkill(ImportPayloads.text(payload, "skill"));
        Quiz quiz = quizRepository.save(new Quiz(
                ImportPayloads.text(payload, "title"),
                skill,
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "level"),
                ImportPayloads.text(payload, "description"),
                PublishStatus.DRAFT));
        quiz.updateAccessLabel(accessLabel);
        questionContentService.replaceQuestions(
                QuestionOwnerType.QUIZ,
                quiz.getId(),
                payloads.stream().map(candidate -> toQuestion(candidate, skill)).toList());
        return new ImportConfirmResponse.CreatedDraft("quiz", quiz.getId(), quiz.getAccessLabel());
    }

    private void addOptionalQuestion(QuestionOwnerType ownerType, Long ownerId, Map<String, Object> payload, Skill fallbackSkill) {
        if (!ImportPayloads.text(payload, "questionText").isBlank() && options(payload).size() >= 2) {
            questionContentService.replaceQuestions(ownerType, ownerId, List.of(toQuestion(payload, fallbackSkill)));
        }
    }

    private void replaceImportedQuestions(
            QuestionOwnerType ownerType,
            Long ownerId,
            List<Map<String, Object>> payloads,
            Skill fallbackSkill) {
        List<QuestionContentRequest> questions = payloads.stream()
                .filter(candidate -> !ImportPayloads.text(candidate, "questionText").isBlank())
                .map(candidate -> toQuestion(candidate, fallbackSkill))
                .toList();
        if (!questions.isEmpty()) {
            questionContentService.replaceQuestions(ownerType, ownerId, questions);
        }
    }

    private QuestionContentRequest toQuestion(Map<String, Object> payload, Skill fallbackSkill) {
        Skill skill = ImportPayloads.optionalText(payload, "skill").map(this::parseSkill).orElse(fallbackSkill);
        return new QuestionContentRequest(
                ImportPayloads.text(payload, "questionText"),
                skill,
                fallback(payload, "topic", "General"),
                ImportPayloads.text(payload, "explanation", "description"),
                options(payload));
    }

    private List<AnswerOptionContentRequest> options(Map<String, Object> payload) {
        List<String> values = ImportPayloads.optionValues(payload);
        String correctAnswer = ImportPayloads.text(payload, "correctAnswer");
        List<String> labels = List.of("A", "B", "C", "D");
        List<AnswerOptionContentRequest> result = new ArrayList<>();
        for (int index = 0; index < values.size() && index < labels.size(); index++) {
            String label = labels.get(index);
            String value = values.get(index);
            boolean correct = correctAnswer.equalsIgnoreCase(label) || correctAnswer.equalsIgnoreCase(value);
            result.add(new AnswerOptionContentRequest(label, value, correct));
        }
        return result;
    }

    private Skill parseSkill(String value) {
        return Skill.valueOf(value.trim().toUpperCase());
    }

    private String fallback(Map<String, Object> payload, String key, String fallback) {
        String value = ImportPayloads.text(payload, key);
        return value.isBlank() ? fallback : value;
    }

    private List<String> splitLines(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return value.lines()
                .flatMap(line -> java.util.Arrays.stream(line.split("\\|")))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .toList();
    }
}
