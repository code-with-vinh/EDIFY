package com.edify.api.placement;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.placement.dto.PlacementAudioInput;
import com.edify.api.placement.dto.PlacementAudioResponse;
import com.edify.api.placement.dto.PlacementPassageInput;
import com.edify.api.placement.dto.PlacementPassageResponse;
import com.edify.api.placement.dto.PlacementQuestionAdminResponse;
import com.edify.api.placement.dto.PlacementQuestionInput;

@Service
public class PlacementContentService {
    private final PlacementQuestionRepository questionRepository;
    private final PlacementPassageRepository passageRepository;
    private final PlacementAudioRepository audioRepository;

    public PlacementContentService(
            PlacementQuestionRepository questionRepository,
            PlacementPassageRepository passageRepository,
            PlacementAudioRepository audioRepository) {
        this.questionRepository = questionRepository;
        this.passageRepository = passageRepository;
        this.audioRepository = audioRepository;
    }

    @Transactional(readOnly = true)
    public List<PlacementQuestionAdminResponse> questions() {
        return questionRepository.findAll().stream().map(this::toQuestion).toList();
    }

    @Transactional
    public PlacementQuestionAdminResponse createQuestion(PlacementQuestionInput input) {
        if (questionRepository.existsById(input.id())) {
            throw new DuplicateResourceException("Placement question id already exists");
        }
        validateQuestion(input);
        PlacementQuestion question = new PlacementQuestion(
                input.id(), input.skill(), input.level(), input.type(), input.question(), input.options(), input.answer(),
                input.explanation(), input.difficulty(), input.tags(), input.estimatedTimeSec());
        applyQuestion(question, input);
        return toQuestion(questionRepository.save(question));
    }

    @Transactional
    public PlacementQuestionAdminResponse updateQuestion(String id, PlacementQuestionInput input) {
        validateMatchingId(id, input.id());
        PlacementQuestion question = questionRepository.findById(id).orElseThrow();
        validateQuestion(input);
        applyQuestion(question, input);
        return toQuestion(questionRepository.save(question));
    }

    @Transactional
    public PlacementQuestionAdminResponse activate(String id) {
        PlacementQuestion question = questionRepository.findById(id).orElseThrow();
        validateStoredQuestion(question);
        question.activate();
        return toQuestion(questionRepository.save(question));
    }

    @Transactional
    public PlacementQuestionAdminResponse archive(String id) {
        PlacementQuestion question = questionRepository.findById(id).orElseThrow();
        question.archive();
        return toQuestion(questionRepository.save(question));
    }

    @Transactional(readOnly = true)
    public List<PlacementPassageResponse> passages() {
        return passageRepository.findAll().stream().map(this::toPassage).toList();
    }

    @Transactional
    public PlacementPassageResponse savePassage(String id, PlacementPassageInput input) {
        validateMatchingId(id, input.id());
        PlacementPassage passage = passageRepository.findById(id).orElse(null);
        if (passage == null) passage = new PlacementPassage(id, input.level(), input.title(), input.content(), input.source());
        else passage.update(input.level(), input.title(), input.content(), input.source());
        return toPassage(passageRepository.save(passage));
    }

    @Transactional(readOnly = true)
    public List<PlacementAudioResponse> audios() {
        return audioRepository.findAll().stream().map(this::toAudio).toList();
    }

    @Transactional
    public PlacementAudioResponse saveAudio(String id, PlacementAudioInput input) {
        validateMatchingId(id, input.id());
        PlacementAudio audio = audioRepository.findById(id).orElse(null);
        if (audio == null) {
            audio = new PlacementAudio(id, input.level(), input.title(), input.audioUrl(), input.transcript(),
                    input.source(), input.credit(), input.durationSec());
        } else {
            audio.update(input.level(), input.title(), input.audioUrl(), input.transcript(),
                    input.source(), input.credit(), input.durationSec());
        }
        return toAudio(audioRepository.save(audio));
    }

    private void applyQuestion(PlacementQuestion question, PlacementQuestionInput input) {
        PlacementPassage passage = input.passageId() == null || input.passageId().isBlank()
                ? null : passageRepository.findById(input.passageId()).orElseThrow();
        PlacementAudio audio = input.audioId() == null || input.audioId().isBlank()
                ? null : audioRepository.findById(input.audioId()).orElseThrow();
        question.update(input.skill(), input.level(), input.type(), input.question(), input.options(), input.answer(),
                input.explanation(), input.difficulty(), input.tags(), input.estimatedTimeSec(), passage, audio);
    }

    private void validateQuestion(PlacementQuestionInput input) {
        if (input.options().size() < 2 || input.options().stream().distinct().count() != input.options().size()) {
            throw new IllegalArgumentException("Placement question requires at least two unique options");
        }
        if (!input.options().contains(input.answer())) {
            throw new IllegalArgumentException("Placement answer must be one of the options");
        }
        if (input.skill() == PlacementSkill.READING && (input.passageId() == null || input.passageId().isBlank())) {
            throw new IllegalArgumentException("Reading placement question requires a passage");
        }
        if (input.skill() == PlacementSkill.LISTENING && (input.audioId() == null || input.audioId().isBlank())) {
            throw new IllegalArgumentException("Listening placement question requires audio");
        }
    }

    private void validateStoredQuestion(PlacementQuestion question) {
        if (question.options().size() < 2 || !question.options().contains(question.getAnswerText())) {
            throw new IllegalArgumentException("Placement question is not ready for activation");
        }
        if (question.getSkill() == PlacementSkill.READING && question.getPassage() == null) {
            throw new IllegalArgumentException("Reading placement question requires a passage");
        }
        if (question.getSkill() == PlacementSkill.LISTENING && question.getAudio() == null) {
            throw new IllegalArgumentException("Listening placement question requires audio");
        }
    }

    private void validateMatchingId(String pathId, String bodyId) {
        if (!pathId.equals(bodyId)) {
            throw new IllegalArgumentException("Placement content id must match the request path");
        }
    }

    private PlacementQuestionAdminResponse toQuestion(PlacementQuestion question) {
        return new PlacementQuestionAdminResponse(
                question.getId(), question.getSkill(), question.getCefrLevel(), question.getQuestionType(),
                question.getPassage() == null ? null : question.getPassage().getId(),
                question.getAudio() == null ? null : question.getAudio().getId(),
                question.getQuestionText(), question.options(), question.getAnswerText(), question.getExplanation(),
                question.getDifficulty(), question.tags(), question.getEstimatedTimeSec(), question.getStatus());
    }

    private PlacementPassageResponse toPassage(PlacementPassage passage) {
        return new PlacementPassageResponse(
                passage.getId(), passage.getCefrLevel(), passage.getTitle(), passage.getContent(), passage.getSource());
    }

    private PlacementAudioResponse toAudio(PlacementAudio audio) {
        return new PlacementAudioResponse(
                audio.getId(), audio.getCefrLevel(), audio.getTitle(), audio.getAudioUrl(), audio.getTranscript(),
                audio.getSource(), audio.getCredit(), audio.getDurationSec());
    }
}
