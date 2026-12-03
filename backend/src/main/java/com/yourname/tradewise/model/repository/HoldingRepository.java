// Spring Data JPA repository for holdings table; called by TradingService, PortfolioService, and Watchlist/Feed subscription logic.
package com.yourname.tradewise.model.repository;

import com.yourname.tradewise.model.entity.Holding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface HoldingRepository extends JpaRepository<Holding, Long> {
    List<Holding> findByUserIdOrderBySymbolAsc(Long userId);
    Optional<Holding> findByUserIdAndSymbol(Long userId, String symbol);
    void deleteByUserId(Long userId);

    @Query("SELECT DISTINCT h.symbol FROM Holding h WHERE h.quantity > 0")
    List<String> findAllDistinctHeldSymbols();
}
