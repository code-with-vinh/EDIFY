package com.edify.api.friendship;

import java.time.Instant;
import java.util.UUID;

import com.edify.api.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "friendships")
public class Friendship {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;

    @Column(name = "participant_low_id", nullable = false)
    private UUID participantLowId;

    @Column(name = "participant_high_id", nullable = false)
    private UUID participantHighId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private FriendshipStatus status = FriendshipStatus.PENDING;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "removed_at")
    private Instant removedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Friendship() {
    }

    public Friendship(User requester, User receiver) {
        if (requester.getId().equals(receiver.getId())) {
            throw new IllegalArgumentException("Cannot send a friend request to yourself");
        }
        this.requester = requester;
        this.receiver = receiver;
        this.participantLowId = min(requester.getId(), receiver.getId());
        this.participantHighId = max(requester.getId(), receiver.getId());
    }

    public Long getId() {
        return id;
    }

    public User getRequester() {
        return requester;
    }

    public User getReceiver() {
        return receiver;
    }

    public UUID getParticipantLowId() {
        return participantLowId;
    }

    public UUID getParticipantHighId() {
        return participantHighId;
    }

    public FriendshipStatus getStatus() {
        return status;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public Instant getRemovedAt() {
        return removedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void accept() {
        this.status = FriendshipStatus.ACCEPTED;
        this.respondedAt = Instant.now();
        touch();
    }

    public void decline() {
        this.status = FriendshipStatus.DECLINED;
        this.respondedAt = Instant.now();
        touch();
    }

    public void cancel() {
        this.status = FriendshipStatus.CANCELLED;
        this.respondedAt = Instant.now();
        touch();
    }

    public void remove() {
        this.status = FriendshipStatus.REMOVED;
        this.removedAt = Instant.now();
        touch();
    }

    public boolean involves(UUID userId) {
        return requester.getId().equals(userId) || receiver.getId().equals(userId);
    }

    public UUID otherUserId(UUID userId) {
        if (requester.getId().equals(userId)) {
            return receiver.getId();
        }
        if (receiver.getId().equals(userId)) {
            return requester.getId();
        }
        throw new IllegalArgumentException("User is not part of this friendship");
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    public static UUID min(UUID first, UUID second) {
        return first.toString().compareTo(second.toString()) <= 0 ? first : second;
    }

    public static UUID max(UUID first, UUID second) {
        return first.toString().compareTo(second.toString()) >= 0 ? first : second;
    }
}
