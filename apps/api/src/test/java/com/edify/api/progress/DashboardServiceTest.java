package com.edify.api.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.edify.api.common.ModuleType;
import com.edify.api.progress.dto.ProgressResponse;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ProgressSummaryService progressSummaryService;

    @Test
    void getDashboardReturnsVocabularyAsNextActivityForEmptyLearner() {
        UUID userId = UUID.randomUUID();
        when(progressSummaryService.getProgress(userId)).thenReturn(emptyProgress());

        DashboardService service = new DashboardService(progressSummaryService);

        var dashboard = service.getDashboard(userId);

        assertThat(dashboard.modules()).containsExactly(ModuleType.VOCABULARY, ModuleType.GRAMMAR,
                ModuleType.LISTENING, ModuleType.READING, ModuleType.QUIZ);
        assertThat(dashboard.nextActivity().moduleType()).isEqualTo(ModuleType.VOCABULARY);
        assertThat(dashboard.nextActivity().href()).isEqualTo("/vocabulary");
        assertThat(dashboard.vocabularyReview()).isNotNull();
        assertThat(dashboard.lastActivities()).isEmpty();
        assertThat(dashboard.ranking()).isNull();
    }

    @Test
    void getDashboardMovesToGrammarWhenVocabularyIsComplete() {
        UUID userId = UUID.randomUUID();
        ProgressResponse progress = emptyProgress();
        progress.moduleCompletion().put(ModuleType.VOCABULARY, BigDecimal.valueOf(100));
        when(progressSummaryService.getProgress(userId)).thenReturn(progress);

        DashboardService service = new DashboardService(progressSummaryService);

        var dashboard = service.getDashboard(userId);

        assertThat(dashboard.nextActivity().moduleType()).isEqualTo(ModuleType.GRAMMAR);
        assertThat(dashboard.nextActivity().href()).isEqualTo("/grammar");
    }

    private ProgressResponse emptyProgress() {
        Map<ModuleType, Integer> completedLessons = new EnumMap<>(ModuleType.class);
        Map<ModuleType, BigDecimal> completion = new EnumMap<>(ModuleType.class);

        for (ModuleType module : ModuleType.values()) {
            completedLessons.put(module, 0);
            completion.put(module, BigDecimal.ZERO);
        }

        return new ProgressResponse(0, completedLessons, List.of(), null, completion);
    }
}
