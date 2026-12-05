// Interactive OHLCV candlestick chart with volume bars and IST crosshair using candlesticks package; used on StockDetailScreen.
import 'package:candlesticks/candlesticks.dart';
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';
import '../../models/candle.dart';

class CandleChart extends StatelessWidget {
  final List<OhlcCandle> candles;
  final double height;

  const CandleChart({
    super.key,
    required this.candles,
    this.height = 260,
  });

  @override
  Widget build(BuildContext context) {
    if (candles.isEmpty) {
      return SizedBox(
        height: height,
        child: const Center(
          child: Text(
            'No candle data available',
            style: TextStyle(color: AppTheme.textSecondary, fontSize: 12),
          ),
        ),
      );
    }

    // candlesticks package expects newest candle first.
    final pkgCandles = candles.reversed.map((c) => c.toPackageCandle()).toList();

    return SizedBox(
      height: height,
      child: ClipRRect(
        borderRadius: BorderRadius.circular(12),
        child: Candlesticks(
          candles: pkgCandles,
        ),
      ),
    );
  }
}
