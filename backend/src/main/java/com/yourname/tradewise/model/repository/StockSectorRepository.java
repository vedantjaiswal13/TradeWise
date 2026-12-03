// Spring Data JPA repository for stock_sector_map table; called by InstrumentLoader, StockService, and InsightsService.
package com.yourname.tradewise.model.repository;

import com.yourname.tradewise.model.entity.StockSectorMap;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockSectorRepository extends JpaRepository<StockSectorMap, String> {
    List<StockSectorMap> findBySymbolContainingIgnoreCaseOrCompanyNameContainingIgnoreCase(String symbol, String companyName);
}
