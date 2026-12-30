package com.edify.api.friendship;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.RoleCode;
import com.edify.api.friendship.dto.LearnerPublicProfileResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class LearnerSearchService {

    private final UserRepository userRepository;
    private final FriendshipRepository friendshipRepository;

    public LearnerSearchService(UserRepository userRepository, FriendshipRepository friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }

    @Transactional(readOnly = true)
    public List<LearnerPublicProfileResponse> search(UUID currentUserId, String query) {
        String normalized = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) {
            return List.of();
        }

        return userRepository.findAll().stream()
                .filter(user -> !user.getId().equals(currentUserId))
                .filter(this::isStudent)
                .filter(user -> matches(user, normalized))
                .sorted(Comparator.comparing(User::getUsername))
                .limit(20)
                .map(user -> LearnerPublicProfileResponse.from(user, relationshipStatus(currentUserId, user.getId())))
                .toList();
    }

    private boolean isStudent(User user) {
        return user.getRoles().stream().anyMatch(role -> role.getCode() == RoleCode.STUDENT);
    }

    private boolean matches(User user, String normalized) {
        return contains(user.getUsername(), normalized) || contains(user.getEmail(), normalized);
    }

    private boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query);
    }

    private FriendshipStatus relationshipStatus(UUID currentUserId, UUID otherUserId) {
        List<Friendship> relationships = friendshipRepository.findByPairAndStatuses(
                Friendship.min(currentUserId, otherUserId),
                Friendship.max(currentUserId, otherUserId),
                List.of(FriendshipStatus.PENDING, FriendshipStatus.ACCEPTED));
        return relationships.isEmpty() ? null : relationships.getFirst().getStatus();
    }
}
