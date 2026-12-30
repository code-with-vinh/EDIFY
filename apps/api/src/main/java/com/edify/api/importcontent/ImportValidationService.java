package com.edify.api.importcontent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.edify.api.common.Skill;

@Service
public class ImportValidationService {

    private final ImportDuplicateService duplicateService;

    public ImportValidationService(ImportDuplicateService duplicateService) {
        this.duplicateService = duplicateService;
    }

    public ImportValidationResult validate(ImportJob job, int rowNumber, ImportContentType contentType, Map<String, ?> rawPayload, Set<String> uploadKeys) {
        Map<String, Object> payload = ImportPayloads.normalize(rawPayload);
        List<String> warnings = new ArrayList<>();
        List<ImportRowError> errors = new ArrayList<>();

        switch (contentType) {
            case VOCABULARY -> validateVocabulary(job, rowNumber, payload, errors);
            case GRAMMAR -> validateGrammar(job, rowNumber, payload, errors, warnings);
            case LISTENING -> validateListening(job, rowNumber, payload, errors, warnings);
            case READING -> validateReading(job, rowNumber, payload, errors, warnings);
            case QUIZ -> validateQuiz(job, rowNumber, payload, errors);
        }

        DuplicateStatus duplicateStatus = errors.isEmpty()
                ? duplicateService.detect(contentType, payload, uploadKeys)
                : DuplicateStatus.NONE;
        if (duplicateStatus != DuplicateStatus.NONE) {
            errors.add(error(job, rowNumber, "title", "DUPLICATE_ROW", "This row duplicates another row or existing content"));
        }

        ImportRowStatus status = errors.stream().anyMatch(validationError -> validationError.getSeverity() == ImportErrorSeverity.ERROR)
                ? ImportRowStatus.INVALID
                : ImportRowStatus.VALID;
        return new ImportValidationResult(payload, status, duplicateStatus, warnings, errors);
    }

    private void validateVocabulary(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors) {
        require(job, rowNumber, payload, errors, "word", "Word is required");
        require(job, rowNumber, payload, errors, "meaning", "Meaning is required");
        require(job, rowNumber, payload, errors, "pronunciationText", "Pronunciation or IPA is required");
        require(job, rowNumber, payload, errors, "exampleSentence", "English example is required");
        require(job, rowNumber, payload, errors, "exampleSentenceMeaning", "Vietnamese example meaning is required");
        require(job, rowNumber, payload, errors, "level", "Level is required");
    }

    private void validateGrammar(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors, List<String> warnings) {
        require(job, rowNumber, payload, errors, "title", "Title is required");
        require(job, rowNumber, payload, errors, "level", "Level is required");
        require(job, rowNumber, payload, errors, "explanation", "Explanation is required");
        validateOptionalQuestion(job, rowNumber, payload, errors);
        if (ImportPayloads.text(payload, "topic").isBlank()) {
            warnings.add("Topic is missing; General will be used");
        }
    }

    private void validateListening(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors, List<String> warnings) {
        require(job, rowNumber, payload, errors, "title", "Title is required");
        require(job, rowNumber, payload, errors, "level", "Level is required");
        require(job, rowNumber, payload, errors, "transcript", "Transcript is required");
        validateOptionalQuestion(job, rowNumber, payload, errors);
        if (ImportPayloads.text(payload, "audioUrl").isBlank()) {
            warnings.add("Audio URL is missing; the draft cannot be published until audio is added");
        }
    }

    private void validateReading(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors, List<String> warnings) {
        require(job, rowNumber, payload, errors, "title", "Title is required");
        require(job, rowNumber, payload, errors, "level", "Level is required");
        require(job, rowNumber, payload, errors, "passageContent", "Passage content is required");
        validateOptionalQuestion(job, rowNumber, payload, errors);
        if (ImportPayloads.text(payload, "topic").isBlank()) {
            warnings.add("Topic is missing; General will be used");
        }
    }

    private void validateQuiz(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors) {
        require(job, rowNumber, payload, errors, "title", "Quiz title is required");
        String skill = ImportPayloads.text(payload, "skill");
        if (skill.isBlank()) {
            errors.add(error(job, rowNumber, "skill", "REQUIRED", "Skill is required"));
        } else {
            try {
                Skill.valueOf(skill.trim().toUpperCase());
            } catch (IllegalArgumentException exception) {
                errors.add(error(job, rowNumber, "skill", "INVALID_SKILL", "Skill must be VOCABULARY, GRAMMAR, LISTENING, READING, or GENERAL"));
            }
        }
        require(job, rowNumber, payload, errors, "questionText", "Question text is required");
        require(job, rowNumber, payload, errors, "correctAnswer", "Correct answer is required");
        validateQuestionOptions(job, rowNumber, payload, errors);
    }

    private void validateOptionalQuestion(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors) {
        if (!hasQuestionFields(payload)) {
            return;
        }
        require(job, rowNumber, payload, errors, "questionText", "Question text is required when answer options are provided");
        require(job, rowNumber, payload, errors, "correctAnswer", "Correct answer is required when answer options are provided");
        validateQuestionOptions(job, rowNumber, payload, errors);
    }

    private void validateQuestionOptions(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors) {
        List<String> options = optionValues(payload);
        if (options.size() < 2) {
            errors.add(error(job, rowNumber, "options", "REQUIRED", "At least two answer options are required"));
            return;
        }
        String correctAnswer = ImportPayloads.text(payload, "correctAnswer");
        if (!correctAnswer.isBlank() && !matchesOption(correctAnswer, options)) {
            errors.add(error(job, rowNumber, "correctAnswer", "INVALID_CORRECT_ANSWER", "Correct answer must match an option label (A-D) or option text"));
        }
    }

    private boolean hasQuestionFields(Map<String, Object> payload) {
        return !ImportPayloads.text(payload, "questionText", "correctAnswer", "options", "optionA", "optionB", "optionC", "optionD").isBlank();
    }

    private List<String> optionValues(Map<String, Object> payload) {
        return ImportPayloads.optionValues(payload);
    }

    private boolean matchesOption(String correctAnswer, List<String> options) {
        List<String> labels = List.of("A", "B", "C", "D");
        for (int index = 0; index < options.size() && index < labels.size(); index++) {
            if (correctAnswer.equalsIgnoreCase(labels.get(index)) || correctAnswer.equalsIgnoreCase(options.get(index))) {
                return true;
            }
        }
        return false;
    }

    private void require(ImportJob job, int rowNumber, Map<String, Object> payload, List<ImportRowError> errors, String fieldName, String message) {
        if (ImportPayloads.text(payload, fieldName).isBlank()) {
            errors.add(error(job, rowNumber, fieldName, "REQUIRED", message));
        }
    }

    private ImportRowError error(ImportJob job, int rowNumber, String fieldName, String errorCode, String message) {
        return new ImportRowError(job, rowNumber, fieldName, errorCode, message, ImportErrorSeverity.ERROR);
    }
}
