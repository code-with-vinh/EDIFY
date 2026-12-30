package com.edify.api.friendship;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    @Query("""
            select f from Friendship f
            where f.participantLowId = :lowId
              and f.participantHighId = :highId
              and f.status in :statuses
            """)
    List<Friendship> findByPairAndStatuses(
            @Param("lowId") UUID lowId,
            @Param("highId") UUID highId,
            @Param("statuses") Collection<FriendshipStatus> statuses);

    default boolean existsActiveBetween(UUID firstUserId, UUID secondUserId) {
        return !findByPairAndStatuses(
                Friendship.min(firstUserId, secondUserId),
                Friendship.max(firstUserId, secondUserId),
                List.of(FriendshipStatus.PENDING, FriendshipStatus.ACCEPTED)).isEmpty();
    }

    List<Friendship> findByRequesterIdAndStatusOrderByRequestedAtDesc(UUID requesterId, FriendshipStatus status);

    List<Friendship> findByReceiverIdAndStatusOrderByRequestedAtDesc(UUID receiverId, FriendshipStatus status);

    @Query("""
            select f from Friendship f
            where (f.requester.id = :userId or f.receiver.id = :userId)
              and f.status = :status
            order by f.updatedAt desc
            """)
    List<Friendship> findParticipantFriendships(
            @Param("userId") UUID userId,
            @Param("status") FriendshipStatus status);

    @Query("""
            select f from Friendship f
            where ((f.requester.id = :userId and f.receiver.id = :friendUserId)
                or (f.requester.id = :friendUserId and f.receiver.id = :userId))
              and f.status = :status
            """)
    Optional<Friendship> findBetweenWithStatus(
            @Param("userId") UUID userId,
            @Param("friendUserId") UUID friendUserId,
            @Param("status") FriendshipStatus status);

    long countByReceiverIdAndStatus(UUID receiverId, FriendshipStatus status);
}
