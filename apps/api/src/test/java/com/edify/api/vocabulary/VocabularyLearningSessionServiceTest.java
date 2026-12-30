package com.edify.api.vocabulary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.exception.StateConflictException;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.dto.CreateVocabularySessionRequest;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VocabularyLearningSessionServiceTest {

    @Autowired private VocabularyLearningSessionService sessionService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void createSessionUsesAvailableAccessibleWordsAndReportsFewerThanRequested() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "session-" + System.nanoTime());
        vocabularyRepository.save(vocabulary("free-word", AccessLabel.FREE));
        vocabularyRepository.save(vocabulary("draft-word", AccessLabel.FREE, PublishStatus.DRAFT));
        vocabularyRepository.save(vocabulary("premium-word", AccessLabel.PREMIUM));

        var session = sessionService.create(user.getId(), new CreateVocabularySessionRequest("Business", "A2", 3, false, null));

        assertThat(session.requestedWordCount()).isEqualTo(3);
        assertThat(session.actualWordCount()).isEqualTo(1);
        assertThat(session.items()).hasSize(1);
        assertThat(session.items().getFirst().word()).isEqualTo("free-word");
    }

    @Test
    void responseRecordingUpdatesSessionItemState() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "session-response-" + System.nanoTime());
        vocabularyRepository.save(vocabulary("known-word", AccessLabel.FREE));

        var session = sessionService.create(user.getId(), new CreateVocabularySessionRequest(null, null, 1, false, null));
        var item = session.items().getFirst();
        sessionService.flip(user.getId(), session.id(), item.id());
        var updated = sessionService.recordResponse(user.getId(), session.id(), item.id(), FlashcardResponse.KNOWN);

        assertThat(updated.items().getFirst().flipped()).isTrue();
        assertThat(updated.items().getFirst().response()).isEqualTo(FlashcardResponse.KNOWN);
    }

    @Test
    void responseRecordingRejectsLegacyAndDuplicateResponsesForNewSessions() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "session-duplicate-" + System.nanoTime());
        vocabularyRepository.save(vocabulary("duplicate-word", AccessLabel.FREE));

        var session = sessionService.create(user.getId(), new CreateVocabularySessionRequest(null, null, 1, false, null));
        var item = session.items().getFirst();

        assertThatThrownBy(() -> sessionService.recordResponse(user.getId(), session.id(), item.id(), FlashcardResponse.EASY))
                .isInstanceOf(IllegalArgumentException.class);

        sessionService.recordResponse(user.getId(), session.id(), item.id(), FlashcardResponse.UNKNOWN);

        assertThatThrownBy(() -> sessionService.recordResponse(user.getId(), session.id(), item.id(), FlashcardResponse.KNOWN))
                .isInstanceOf(StateConflictException.class);
    }

    private VocabularyItem vocabulary(String word, AccessLabel accessLabel) {
        return vocabulary(word, accessLabel, PublishStatus.PUBLISHED);
    }

    private VocabularyItem vocabulary(String word, AccessLabel accessLabel, PublishStatus status) {
        VocabularyItem item = new VocabularyItem("Lesson", word, "meaning", "/w/", "example", "vi", "A2", "Business", status);
        item.updateAccessLabel(accessLabel);
        return item;
    }
}
