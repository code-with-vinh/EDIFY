package com.edify.api.grammar;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.ModuleType;
import com.edify.api.common.PublishStatus;
import com.edify.api.content.PublishedContentPolicy;
import com.edify.api.currency.RewardOutcome;
import com.edify.api.currency.RewardService;
import com.edify.api.grammar.dto.GrammarLessonResponse;
import com.edify.api.grammar.dto.GrammarLessonSummaryResponse;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.personalization.StudyActivityService;
import com.edify.api.personalization.StudyActivityType;
import com.edify.api.progress.LessonCompletion;
import com.edify.api.progress.LessonCompletionRepository;
import com.edify.api.question.QuestionOwnerType;
import com.edify.api.question.QuestionRepository;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.SourceType;
import com.edify.api.subscription.application.PremiumAccessService;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class GrammarLessonService {

    private final GrammarLessonRepository grammarLessonRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;
    private final GrammarLessonMapper mapper;
    private final PublishedContentPolicy publishedContentPolicy;
    private final PremiumAccessService premiumAccessService;
    private final StudyActivityService studyActivityService;
    private final RewardService rewardService;

    public GrammarLessonService(
            GrammarLessonRepository grammarLessonRepository,
            LessonCompletionRepository lessonCompletionRepository,
            QuestionRepository questionRepository,
            UserRepository userRepository,
            GrammarLessonMapper mapper,
            PublishedContentPolicy publishedContentPolicy,
            PremiumAccessService premiumAccessService,
            StudyActivityService studyActivityService,
            RewardService rewardService) {
        this.grammarLessonRepository = grammarLessonRepository;
        this.lessonCompletionRepository = lessonCompletionRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.publishedContentPolicy = publishedContentPolicy;
        this.premiumAccessService = premiumAccessService;
        this.studyActivityService = studyActivityService;
        this.rewardService = rewardService;
    }

    @Transactional(readOnly = true)
    public List<GrammarLessonSummaryResponse> list(UUID userId, String level, String topic) {
        Set<Long> completedIds = lessonCompletionRepository.findByUserIdAndModuleType(userId, ModuleType.GRAMMAR)
                .stream()
                .map(LessonCompletion::getLessonId)
                .collect(Collectors.toSet());
        return grammarLessonRepository.findByPublishStatusOrderByIdAsc(PublishStatus.PUBLISHED).stream()
                .filter(lesson -> publishedContentPolicy.isLearnerVisible(lesson.getPublishStatus()))
                .filter(lesson -> matches(level, lesson.getLevel()))
                .filter(lesson -> matches(topic, lesson.getTopic()))
                .map(lesson -> mapper.toSummary(lesson, completedIds.contains(lesson.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public GrammarLessonResponse get(UUID userId, Long id) {
        GrammarLesson lesson = findPublished(userId, id);
        boolean completed = lessonCompletionRepository.existsByUserIdAndModuleTypeAndLessonId(
                userId,
                ModuleType.GRAMMAR,
                id);
        var questions = questionRepository.findByOwnerTypeAndOwnerIdAndActiveTrueOrderBySortOrderAscIdAsc(
                QuestionOwnerType.GRAMMAR_LESSON,
                id);
        return mapper.toResponse(lesson, completed, questions);
    }

    @Transactional
    public RewardOutcome complete(UUID userId, Long id) {
        findPublished(userId, id);
        if (lessonCompletionRepository.existsByUserIdAndModuleTypeAndLessonId(userId, ModuleType.GRAMMAR, id)) {
            return RewardOutcome.NONE;
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        lessonCompletionRepository.save(new LessonCompletion(user, ModuleType.GRAMMAR, id));
        studyActivityService.record(userId, StudyActivityType.LESSON_COMPLETED, PersonalizationContentType.GRAMMAR, id, 1);
        return rewardService.awardAndReport(userId, SourceType.GRAMMAR_LESSON, id, RankingActivityType.COMPLETE_GRAMMAR_LESSON, null, null);
    }

    private GrammarLesson findPublished(UUID userId, Long id) {
        boolean premiumActive = premiumAccessService.hasActivePremium(userId);
        return grammarLessonRepository.findById(id)
                .filter(lesson -> publishedContentPolicy.isLearnerVisible(lesson.getPublishStatus(), lesson.getAccessLabel(), premiumActive))
                .orElseThrow(() -> new IllegalArgumentException("Published grammar lesson was not found"));
    }

    private boolean matches(String expected, String actual) {
        return expected == null
                || expected.isBlank()
                || (actual != null && actual.toLowerCase(Locale.ROOT).equals(expected.toLowerCase(Locale.ROOT)));
    }
}
