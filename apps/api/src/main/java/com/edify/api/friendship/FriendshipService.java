package com.edify.api.friendship;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.exception.StateConflictException;
import com.edify.api.friendship.dto.FriendProfileResponse;
import com.edify.api.friendship.dto.FriendRequestResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class FriendshipService {

    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;

    public FriendshipService(FriendshipRepository friendshipRepository, UserRepository userRepository) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public FriendRequestResponse sendRequest(UUID requesterId, UUID receiverId) {
        if (requesterId.equals(receiverId)) {
            throw new IllegalArgumentException("Cannot send a friend request to yourself");
        }
        if (friendshipRepository.existsActiveBetween(requesterId, receiverId)) {
            throw new DuplicateResourceException("A pending or accepted friendship already exists");
        }
        User requester = requireUser(requesterId);
        User receiver = requireUser(receiverId);
        return FriendRequestResponse.from(friendshipRepository.save(new Friendship(requester, receiver)));
    }

    @Transactional(readOnly = true)
    public List<FriendProfileResponse> friends(UUID userId) {
        return friendshipRepository.findParticipantFriendships(userId, FriendshipStatus.ACCEPTED).stream()
                .map(friendship -> FriendProfileResponse.from(requireUser(friendship.otherUserId(userId)), friendship))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FriendRequestResponse> receivedRequests(UUID userId) {
        return friendshipRepository.findByReceiverIdAndStatusOrderByRequestedAtDesc(userId, FriendshipStatus.PENDING)
                .stream()
                .map(FriendRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FriendRequestResponse> sentRequests(UUID userId) {
        return friendshipRepository.findByRequesterIdAndStatusOrderByRequestedAtDesc(userId, FriendshipStatus.PENDING)
                .stream()
                .map(FriendRequestResponse::from)
                .toList();
    }

    @Transactional
    public FriendRequestResponse accept(UUID userId, Long requestId) {
        Friendship friendship = requirePending(requestId);
        if (!friendship.getReceiver().getId().equals(userId)) {
            throw new AccessDeniedException("Only the receiver can accept this request");
        }
        friendship.accept();
        return FriendRequestResponse.from(friendship);
    }

    @Transactional
    public FriendRequestResponse decline(UUID userId, Long requestId) {
        Friendship friendship = requirePending(requestId);
        if (!friendship.getReceiver().getId().equals(userId)) {
            throw new AccessDeniedException("Only the receiver can decline this request");
        }
        friendship.decline();
        return FriendRequestResponse.from(friendship);
    }

    @Transactional
    public FriendRequestResponse cancel(UUID userId, Long requestId) {
        Friendship friendship = requirePending(requestId);
        if (!friendship.getRequester().getId().equals(userId)) {
            throw new AccessDeniedException("Only the requester can cancel this request");
        }
        friendship.cancel();
        return FriendRequestResponse.from(friendship);
    }

    @Transactional
    public void remove(UUID userId, UUID friendUserId) {
        Friendship friendship = friendshipRepository.findBetweenWithStatus(userId, friendUserId, FriendshipStatus.ACCEPTED)
                .orElseThrow(() -> new IllegalArgumentException("Accepted friendship was not found"));
        if (!friendship.involves(userId)) {
            throw new AccessDeniedException("You can only remove your own friendships");
        }
        friendship.remove();
    }

    @Transactional(readOnly = true)
    public List<UUID> acceptedFriendIds(UUID userId) {
        return friendshipRepository.findParticipantFriendships(userId, FriendshipStatus.ACCEPTED).stream()
                .map(friendship -> friendship.otherUserId(userId))
                .toList();
    }

    @Transactional(readOnly = true)
    public long pendingReceivedCount(UUID userId) {
        return friendshipRepository.countByReceiverIdAndStatus(userId, FriendshipStatus.PENDING);
    }

    private Friendship requirePending(Long requestId) {
        Friendship friendship = friendshipRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Friend request was not found"));
        if (friendship.getStatus() != FriendshipStatus.PENDING) {
            throw new StateConflictException("Friend request is not pending");
        }
        return friendship;
    }

    private User requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User was not found"));
    }
}
