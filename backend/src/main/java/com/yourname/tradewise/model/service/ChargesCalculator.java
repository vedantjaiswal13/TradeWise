// Computes estimated Indian delivery equity charges (brokerage, STT, exchange, GST) using BigDecimal; called by TradingService and OrderController.
package com.yourname.tradewise.model.service;

import com.yourname.tradewise.config.TradingProperties;
import com.yourname.tradewise.model.dto.response.ChargesResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class ChargesCalculator {

    private static final int SCALE = 4;
    private static final RoundingMode ROUND = RoundingMode.HALF_UP;

    private final TradingProperties properties;

    public ChargesCalculator(TradingProperties properties) {
        this.properties = properties;
    }

    public ChargesResponse calculate(String side, int quantity, BigDecimal fillPrice) {
        BigDecimal gross = fillPrice.multiply(BigDecimal.valueOf(quantity)).setScale(SCALE, ROUND);

        BigDecimal rawBrokerage = gross.multiply(properties.brokerageRate()).setScale(SCALE, ROUND);
        BigDecimal brokerage = rawBrokerage.min(properties.brokerageMax()).setScale(SCALE, ROUND);

        BigDecimal stt = gross.multiply(properties.sttRate()).setScale(SCALE, ROUND);
        BigDecimal exchangeCharges = gross.multiply(properties.exchangeChargeRate()).setScale(SCALE, ROUND);
        BigDecimal gst = brokerage.add(exchangeCharges).multiply(properties.gstRate()).setScale(SCALE, ROUND);

        BigDecimal totalCharges = brokerage.add(stt).add(exchangeCharges).add(gst).setScale(SCALE, ROUND);
        BigDecimal netAmount = "BUY".equalsIgnoreCase(side)
                ? gross.add(totalCharges).setScale(SCALE, ROUND)
                : gross.subtract(totalCharges).setScale(SCALE, ROUND);

        return new ChargesResponse(
                gross,
                brokerage,
                stt,
                exchangeCharges,
                gst,
                totalCharges,
                netAmount,
                true
        );
    }
}
