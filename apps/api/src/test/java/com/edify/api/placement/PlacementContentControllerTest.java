package com.edify.api.placement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.edify.api.personalization.LearnerLevel;
import com.edify.api.placement.dto.PlacementQuestionInput;

class PlacementContentControllerTest {
    @Test
    void rejectsQuestionWhoseAnswerIsNotAnOption() {
        PlacementContentService service = service();
        PlacementQuestionInput input = new PlacementQuestionInput(
                "VOC_A1_TEST", PlacementSkill.VOCABULARY, LearnerLevel.A1,
                PlacementQuestionType.MULTIPLE_CHOICE, null, null, "Choose", List.of("A", "B"),
                "C", "Explanation", 1, List.of("test"), 5);

        assertThatThrownBy(() -> service.createQuestion(input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("answer must be one of the options");
    }

    @Test
    void createsValidQuestionAsDraft() {
        PlacementQuestionRepository questions = mock(PlacementQuestionRepository.class);
        when(questions.existsById("VOC_A1_TEST")).thenReturn(false);
        when(questions.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        PlacementContentService service = new PlacementContentService(
                questions, mock(PlacementPassageRepository.class), mock(PlacementAudioRepository.class));
        PlacementQuestionInput input = new PlacementQuestionInput(
                "VOC_A1_TEST", PlacementSkill.VOCABULARY, LearnerLevel.A1,
                PlacementQuestionType.MULTIPLE_CHOICE, null, null, "Choose", List.of("A", "B"),
                "A", "Explanation", 1, List.of("test"), 5);

        assertThat(service.createQuestion(input).status()).isEqualTo(PlacementContentStatus.DRAFT);
    }

    @Test
    void rejectsUpdateWhenBodyIdDoesNotMatchPath() {
        PlacementQuestionInput input = new PlacementQuestionInput(
                "VOC_A1_BODY", PlacementSkill.VOCABULARY, LearnerLevel.A1,
                PlacementQuestionType.MULTIPLE_CHOICE, null, null, "Choose", List.of("A", "B"),
                "A", "Explanation", 1, List.of("test"), 5);

        assertThatThrownBy(() -> service().updateQuestion("VOC_A1_PATH", input))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must match");
    }

    private PlacementContentService service() {
        return new PlacementContentService(
                mock(PlacementQuestionRepository.class),
                mock(PlacementPassageRepository.class),
                mock(PlacementAudioRepository.class));
    }
}
