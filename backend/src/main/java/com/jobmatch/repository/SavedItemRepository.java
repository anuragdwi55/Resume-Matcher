package com.jobmatch.repository;

import com.jobmatch.entity.SavedItem;
import com.jobmatch.entity.SavedItemType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedItemRepository extends JpaRepository<SavedItem, Long> {

    List<SavedItem> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<SavedItem> findByUserIdAndItemTypeAndItemId(Long userId, SavedItemType itemType, Long itemId);

    boolean existsByUserIdAndItemTypeAndItemId(Long userId, SavedItemType itemType, Long itemId);

    void deleteByUserIdAndItemTypeAndItemId(Long userId, SavedItemType itemType, Long itemId);
}
