// Unit tests for ChargesCalculator verifying BigDecimal Indian delivery charges; executed by Maven Surefire.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.config.TradingProperties;
import com.yourname.tradewise.model.dto.response.ChargesResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ChargesCalculatorTest {

    private final ChargesCalculator calculator = new ChargesCalculator(new TradingProperties(
            new BigDecimal("1000000.0000"),
            new BigDecimal("0.0003"),
            new BigDecimal("20.0000"),
            new BigDecimal("0.0010"),
            new BigDecimal("0.0000325"),
            new BigDecimal("0.1800"),
            true
    ));

    @Test
    void buyChargesCapBrokerageAndAddTotalToNetAmount() {
        ChargesResponse res = calculator.calculate("BUY", 100, new BigDecimal("1000.0000"));
        assertEquals(new BigDecimal("100000.0000"), res.grossAmount());
        assertEquals(new BigDecimal("20.0000"), res.brokerage());
        assertEquals(new BigDecimal("100.0000"), res.stt());
        assertEquals(new BigDecimal("3.2500"), res.exchangeCharges());
        assertEquals(new BigDecimal("4.1850"), res.gst());
        assertEquals(new BigDecimal("127.4350"), res.totalCharges());
        assertEquals(new BigDecimal("100127.4350"), res.netAmount());
        assertTrue(res.estimated());
    }

    @Test
    void sellChargesSubtractTotalFromNetAmount() {
        ChargesResponse res = calculator.calculate("SELL", 10, new BigDecimal("1000.0000"));
        assertEquals(new BigDecimal("10000.0000"), res.grossAmount());
        assertEquals(new BigDecimal("3.0000"), res.brokerage());
        assertTrue(res.netAmount().compareTo(res.grossAmount()) < 0);
    }
}
