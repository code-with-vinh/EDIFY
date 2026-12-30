package com.edify.api.placement;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.edify.api.exception.StateConflictException;
import com.edify.api.personalization.LearnerPreferenceRepository;
import com.edify.api.personalization.LearnerLevel;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

class PlacementRetakeTest {
    @Test
    void startReturnsLatestCompletedSessionInsteadOfStartingAnImplicitRetake() {
        PlacementSessionRepository sessions = mock(PlacementSessionRepository.class);
        PlacementSkillStateRepository states = mock(PlacementSkillStateRepository.class);
        UserRepository users = mock(UserRepository.class);
        PlacementService service = new PlacementService(
                sessions, states, mock(PlacementAnswerRepository.class), mock(PlacementQuestionService.class),
                new PlacementScoringService(), users, mock(LearnerPreferenceRepository.class));

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        PlacementSession completed = new PlacementSession(user, LearnerLevel.A2, PlacementService.RULE_VERSION);
        completed.complete(LearnerLevel.B1, 0.8, List.of(PlacementSkill.LISTENING), "B1_PATH", "Explorer City");
        when(sessions.findByUserIdAndStatus(userId, PlacementSessionStatus.IN_PROGRESS)).thenReturn(Optional.empty());
        when(sessions.findFirstByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED))
                .thenReturn(Optional.of(completed));
        when(states.findBySessionIdOrderByIdAsc(completed.getId())).thenReturn(List.of());

        var response = service.startOrResume(userId, LearnerLevel.A2);

        assertThat(response.status()).isEqualTo(PlacementSessionStatus.COMPLETED);
        assertThat(response.result().overallLevel()).isEqualTo(LearnerLevel.B1);
        verify(users, never()).findById(userId);
        verify(sessions, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deniesRetakeBeforeSevenDays() {
        PlacementSessionRepository sessions = mock(PlacementSessionRepository.class);
        PlacementSkillStateRepository states = mock(PlacementSkillStateRepository.class);
        PlacementAnswerRepository answers = mock(PlacementAnswerRepository.class);
        PlacementQuestionService questions = mock(PlacementQuestionService.class);
        UserRepository users = mock(UserRepository.class);
        LearnerPreferenceRepository preferences = mock(LearnerPreferenceRepository.class);
        PlacementService service = new PlacementService(
                sessions, states, answers, questions, new PlacementScoringService(), users, preferences);

        UUID userId = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(userId);
        PlacementSession completed = new PlacementSession(user, LearnerLevel.A2, PlacementService.RULE_VERSION);
        completed.complete(LearnerLevel.A2, 0.8, List.of(PlacementSkill.LISTENING), "A2_FOUNDATION_PATH", "Daily Town");

        when(sessions.findByUserIdAndStatus(userId, PlacementSessionStatus.IN_PROGRESS)).thenReturn(Optional.empty());
        when(sessions.findFirstByUserIdAndStatusOrderByFinishedAtDesc(userId, PlacementSessionStatus.COMPLETED))
                .thenReturn(Optional.of(completed));

        assertThatThrownBy(() -> service.retake(userId))
                .isInstanceOf(StateConflictException.class)
                .hasMessageContaining("available at");
    }
}
