// Spring Data JPA repository for portfolio_snapshots table; called by SnapshotJob and PortfolioService.
package com.yourname.tradewise.model.repository;

import com.yourname.tradewise.model.entity.PortfolioSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PortfolioSnapshotRepository extends JpaRepository<PortfolioSnapshot, Long> {
    List<PortfolioSnapshot> findByUserIdOrderBySnapshotDateAsc(Long userId);
    Optional<PortfolioSnapshot> findByUserIdAndSnapshotDate(Long userId, LocalDate snapshotDate);
    void deleteByUserId(Long userId);
}
