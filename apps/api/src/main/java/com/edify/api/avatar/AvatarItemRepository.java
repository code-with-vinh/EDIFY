package com.edify.api.avatar;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AvatarItemRepository extends JpaRepository<AvatarItem, Long> {
    List<AvatarItem> findByStatusOrderByIdAsc(AvatarItemStatus status);
    List<AvatarItem> findByStatusAndCategoryOrderByIdAsc(AvatarItemStatus status, AvatarCategory category);
    List<AvatarItem> findByStatusAndCollectionOrderByIdAsc(AvatarItemStatus status, AvatarCollection collection);
    List<AvatarItem> findByStatusInOrderByIdAsc(Collection<AvatarItemStatus> statuses);
}
