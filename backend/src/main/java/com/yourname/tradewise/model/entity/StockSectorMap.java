// JPA entity mapping the stock_sector_map table for Nifty 100 symbols, sectors, and ISINs; read by InstrumentLoader and InsightsService.
package com.yourname.tradewise.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "stock_sector_map")
public class StockSectorMap {

    @Id
    @Column(length = 30)
    private String symbol;

    @Column(name = "company_name", nullable = false, length = 150)
    private String companyName;

    @Column(nullable = false, length = 80)
    private String sector;

    @Column(nullable = false, length = 20)
    private String isin;

    public String getSymbol() { return symbol; }
    public void setSymbol(String symbol) { this.symbol = symbol; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }
    public String getIsin() { return isin; }
    public void setIsin(String isin) { this.isin = isin; }
}
