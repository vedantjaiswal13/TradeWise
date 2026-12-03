// Spring Data JPA repository for watchlist table; called by WatchlistService and feed subscription tracker.
package com.yourname.tradewise.model.repository;

import com.yourname.tradewise.model.entity.WatchlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {
    List<WatchlistItem> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<WatchlistItem> findByUserIdAndSymbol(Long userId, String symbol);
    void deleteByUserIdAndSymbol(Long userId, String symbol);

    @Query("SELECT DISTINCT w.symbol FROM WatchlistItem w")
    List<String> findAllDistinctWatchedSymbols();
}
