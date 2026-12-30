package com.edify.api.importcontent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class ImportPayloads {

    private ImportPayloads() {
    }

    public static Map<String, Object> normalize(Map<String, ?> payload) {
        Map<String, Object> normalized = new LinkedHashMap<>();
        payload.forEach((key, value) -> {
            String canonicalKey = canonicalKey(key);
            if (canonicalKey != null && value != null && !value.toString().isBlank()) {
                normalized.put(canonicalKey, canonicalValue(canonicalKey, value.toString().trim()));
            }
        });
        return normalized;
    }

    public static String text(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            Object value = payload.get(key);
            if (value != null && !value.toString().isBlank()) {
                return value.toString().trim();
            }
        }
        return "";
    }

    public static Optional<String> optionalText(Map<String, Object> payload, String... keys) {
        String value = text(payload, keys);
        return value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    public static List<String> optionValues(Map<String, Object> payload) {
        List<String> options = new ArrayList<>();
        optionalText(payload, "options").ifPresent(value -> {
            for (String option : value.split("\\|")) {
                String cleaned = cleanOptionValue(option);
                if (!cleaned.isBlank()) {
                    options.add(cleaned);
                }
            }
        });
        for (String key : List.of("optionA", "optionB", "optionC", "optionD")) {
            optionalText(payload, key)
                    .map(ImportPayloads::cleanOptionValue)
                    .filter(option -> !option.isBlank())
                    .ifPresent(options::add);
        }
        return options;
    }

    public static String canonicalKey(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            return null;
        }
        String compact = rawKey.trim()
                .replaceAll("([a-z])([A-Z])", "$1_$2")
                .replaceAll("[^A-Za-z0-9]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "")
                .toLowerCase(Locale.ROOT);

        return switch (compact) {
            case "lesson", "lesson_title", "lesson_name" -> "lessonTitle";
            case "word", "term", "tu", "vocabulary" -> "word";
            case "meaning", "meaning_vi", "vietnamese_meaning", "nghia", "definition" -> "meaning";
            case "ipa", "phonetic", "pronunciation", "pronunciation_text", "phien_am" -> "pronunciationText";
            case "example", "english_example", "example_sentence", "vi_du" -> "exampleSentence";
            case "example_meaning", "vietnamese_example", "example_sentence_meaning", "nghia_vi_du" -> "exampleSentenceMeaning";
            case "title", "name" -> "title";
            case "level", "cefr", "do_kho" -> "level";
            case "topic", "category" -> "topic";
            case "explanation", "explanation_block", "explanation_blocks" -> "explanation";
            case "examples", "grammar_examples" -> "examples";
            case "audio", "audio_url", "audio_link" -> "audioUrl";
            case "transcript" -> "transcript";
            case "passage", "passage_content", "reading_passage", "reading_text", "noi_dung_bai_doc" -> "passageContent";
            case "skill" -> "skill";
            case "description" -> "description";
            case "question", "prompt", "question_text", "cau_hoi" -> "questionText";
            case "option_a", "answer_a", "a" -> "optionA";
            case "option_b", "answer_b", "b" -> "optionB";
            case "option_c", "answer_c", "c" -> "optionC";
            case "option_d", "answer_d", "d" -> "optionD";
            case "options" -> "options";
            case "correct", "correct_answer", "answer", "correct_label", "correct_option", "answer_key", "right_answer", "dap_an" -> "correctAnswer";
            case "access", "access_label" -> "accessLabel";
            default -> compact;
        };
    }

    private static String canonicalValue(String key, String value) {
        if (value.isBlank()) {
            return value;
        }
        return switch (key) {
            case "level", "skill", "accessLabel" -> value.toUpperCase(Locale.ROOT);
            case "correctAnswer" -> value.length() == 1 ? value.toUpperCase(Locale.ROOT) : cleanOptionValue(value);
            default -> value;
        };
    }

    private static String cleanOptionValue(String value) {
        return value.replaceFirst("(?i)^\\s*[A-D]\\s*[.)\\-:]\\s*", "").trim();
    }
}
