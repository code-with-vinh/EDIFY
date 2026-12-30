package com.edify.api.ranking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class LearningPointServiceTest {

    @Mock
    private LearningPointEventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private User user;

    @Mock
    private LearningPointEvent existingEvent;

    @Test
    void awardAppliesBasePointsAndScoreBonus() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(eventRepository.findByDeduplicationKey(any())).thenReturn(Optional.empty());
        when(eventRepository.save(any(LearningPointEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LearningPointService service = new LearningPointService(
                eventRepository,
                userRepository,
                new LearningPointRules(),
                new RankingPeriodService());

        var event = service.award(
                userId,
                SourceType.QUIZ_ATTEMPT,
                11L,
                RankingActivityType.SUBMIT_QUIZ,
                BigDecimal.valueOf(82),
                null);

        assertThat(event).isPresent();
        assertThat(event.get().getPoints()).isEqualTo(30);
        assertThat(event.get().getEventWeek().getDayOfWeek()).isEqualTo(java.time.DayOfWeek.MONDAY);
    }

    @Test
    void awardSkipsDuplicateDeduplicationKey() {
        UUID userId = UUID.randomUUID();
        when(eventRepository.findByDeduplicationKey(any())).thenReturn(Optional.of(existingEvent));

        LearningPointService service = new LearningPointService(
                eventRepository,
                userRepository,
                new LearningPointRules(),
                new RankingPeriodService());

        var event = service.award(
                userId,
                SourceType.GRAMMAR_LESSON,
                7L,
                RankingActivityType.COMPLETE_GRAMMAR_LESSON,
                null,
                null);

        assertThat(event).isEmpty();
        verify(eventRepository, never()).save(any());
    }

    @Test
    void dailyStreakBonusUsesOneDeduplicationKeyPerDay() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(eventRepository.findByDeduplicationKey(any())).thenReturn(Optional.empty());
        when(eventRepository.save(any(LearningPointEvent.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LearningPointService service = new LearningPointService(
                eventRepository,
                userRepository,
                new LearningPointRules(),
                new RankingPeriodService());

        service.award(
                userId,
                SourceType.VOCABULARY_SESSION,
                19L,
                RankingActivityType.COMPLETE_VOCABULARY_SESSION,
                null,
                null);

        ArgumentCaptor<LearningPointEvent> captor = ArgumentCaptor.forClass(LearningPointEvent.class);
        verify(eventRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(LearningPointEvent::getActivityType)
                .containsExactly(RankingActivityType.COMPLETE_VOCABULARY_SESSION, RankingActivityType.DAILY_STREAK_BONUS);
    }
}
