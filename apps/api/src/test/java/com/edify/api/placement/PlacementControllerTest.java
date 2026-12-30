package com.edify.api.placement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.edify.api.exception.StateConflictException;
import com.edify.api.personalization.LearnerPreferenceRepository;
import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.dto.PlacementAnswerRequest;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlacementControllerTest {
    @Mock PlacementSessionRepository sessionRepository;
    @Mock PlacementSkillStateRepository stateRepository;
    @Mock PlacementAnswerRepository answerRepository;
    @Mock PlacementQuestionService questionService;
    @Mock UserRepository userRepository;
    @Mock LearnerPreferenceRepository preferenceRepository;

    private PlacementService service;

    @BeforeEach
    void setUp() {
        service = new PlacementService(
                sessionRepository, stateRepository, answerRepository, questionService,
                new PlacementScoringService(), userRepository, preferenceRepository);
    }

    @Test
    void answerRejectsAnotherLearnersSession() {
        UUID ownerId = UUID.randomUUID();
        UUID callerId = UUID.randomUUID();
        User owner = mock(User.class);
        when(owner.getId()).thenReturn(ownerId);
        PlacementSession session = new PlacementSession(owner, LearnerLevel.A2, PlacementService.RULE_VERSION);
        when(sessionRepository.findById(session.getId())).thenReturn(Optional.of(session));

        assertThatThrownBy(() -> service.answer(callerId, session.getId(), new PlacementAnswerRequest("Q1", "A", 5_000)))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    void answerRejectsDuplicateSubmission() {
        Fixture fixture = fixture(PlacementSkill.VOCABULARY);
        when(answerRepository.existsBySessionIdAndQuestionId(fixture.session.getId(), "Q1")).thenReturn(true);

        assertThatThrownBy(() -> service.answer(
                fixture.userId, fixture.session.getId(), new PlacementAnswerRequest("Q1", "house", 5_000)))
                .isInstanceOf(StateConflictException.class)
                .hasMessageContaining("already submitted");
    }

    @Test
    void listeningTranscriptStaysHiddenUntilSkillCompletes() {
        Fixture fixture = fixture(PlacementSkill.LISTENING);
        PlacementQuestion next = question("Q2", PlacementSkill.LISTENING);
        when(questionService.next(any(), any())).thenReturn(fixture.question, next);
        when(answerRepository.existsBySessionIdAndQuestionId(fixture.session.getId(), "Q1")).thenReturn(false);
        when(answerRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(stateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(stateRepository.findBySessionIdOrderByIdAsc(fixture.session.getId())).thenReturn(List.of(fixture.state));

        var response = service.answer(
                fixture.userId, fixture.session.getId(), new PlacementAnswerRequest("Q1", "house", 15_000));

        assertThat(response.correct()).isTrue();
        assertThat(response.transcript()).isNull();
        assertThat(response.session().nextQuestion().id()).isEqualTo("Q2");
    }

    @Test
    void completedResultIncludesAnswerReviewItems() {
        UUID userId = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        PlacementSession session = new PlacementSession(user, LearnerLevel.A2, PlacementService.RULE_VERSION);
        session.complete(LearnerLevel.B1, 0.8, List.of(PlacementSkill.VOCABULARY), "B1 Route", "B1 City");
        PlacementSkillState state = new PlacementSkillState(session, PlacementSkill.VOCABULARY, LearnerLevel.B1);
        state.finish(LearnerLevel.B1, 0.8);
        PlacementQuestion question = question("Q1", PlacementSkill.VOCABULARY);
        PlacementAnswer answer = new PlacementAnswer(session, question, "water", false, 8_000, false);

        when(sessionRepository.findById(session.getId())).thenReturn(Optional.of(session));
        when(stateRepository.findBySessionIdOrderByIdAsc(session.getId())).thenReturn(List.of(state));
        when(answerRepository.findBySessionIdOrderByCreatedAtAsc(session.getId())).thenReturn(List.of(answer));

        var result = service.result(userId, session.getId());

        assertThat(result.reviewItems()).singleElement().satisfies(item -> {
            assertThat(item.questionId()).isEqualTo("Q1");
            assertThat(item.selectedAnswer()).isEqualTo("water");
            assertThat(item.correctAnswer()).isEqualTo("house");
            assertThat(item.correct()).isFalse();
            assertThat(item.explanation()).isEqualTo("House is correct");
        });
    }

    private Fixture fixture(PlacementSkill skill) {
        UUID userId = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        PlacementSession session = new PlacementSession(user, LearnerLevel.A2, PlacementService.RULE_VERSION);
        session.moveTo(skill);
        PlacementSkillState state = new PlacementSkillState(session, skill, LearnerLevel.A2);
        PlacementQuestion question = question("Q1", skill);
        when(sessionRepository.findById(session.getId())).thenReturn(Optional.of(session));
        when(stateRepository.findBySessionIdAndSkill(session.getId(), skill)).thenReturn(Optional.of(state));
        when(questionService.next(session, state)).thenReturn(question);
        return new Fixture(userId, session, state, question);
    }

    private PlacementQuestion question(String id, PlacementSkill skill) {
        PlacementQuestion question = mock(PlacementQuestion.class);
        when(question.getId()).thenReturn(id);
        when(question.getSkill()).thenReturn(skill);
        when(question.getCefrLevel()).thenReturn(LearnerLevel.A2);
        when(question.getQuestionType()).thenReturn(PlacementQuestionType.MULTIPLE_CHOICE);
        when(question.getQuestionText()).thenReturn("Choose house");
        when(question.options()).thenReturn(List.of("house", "water"));
        when(question.getAnswerText()).thenReturn("house");
        when(question.getExplanation()).thenReturn("House is correct");
        when(question.getEstimatedTimeSec()).thenReturn(10);
        return question;
    }

    private record Fixture(
            UUID userId,
            PlacementSession session,
            PlacementSkillState state,
            PlacementQuestion question) {
    }
}
