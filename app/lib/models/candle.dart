// Plain data model for OHLCV candles in UTC with IST display conversion; parsed by CandleService.
import 'package:candlesticks/candlesticks.dart' as pkg;

class OhlcCandle {
  final DateTime utcTime;
  final double open;
  final double high;
  final double low;
  final double close;
  final int volume;

  const OhlcCandle({
    required this.utcTime,
    required this.open,
    required this.high,
    required this.low,
    required this.close,
    required this.volume,
  });

  DateTime get istTime => utcTime.toUtc().add(const Duration(hours: 5, minutes: 30));

  factory OhlcCandle.fromJson(Map<String, dynamic> json) {
    return OhlcCandle(
      utcTime: DateTime.parse(json['timestamp'] as String).toUtc(),
      open: (json['open'] as num).toDouble(),
      high: (json['high'] as num).toDouble(),
      low: (json['low'] as num).toDouble(),
      close: (json['close'] as num).toDouble(),
      volume: (json['volume'] as num).toInt(),
    );
  }

  pkg.Candle toPackageCandle() {
    return pkg.Candle(
      date: istTime,
      high: high,
      low: low,
      open: open,
      close: close,
      volume: volume.toDouble(),
    );
  }

  OhlcCandle withTick(double price) {
    return OhlcCandle(
      utcTime: utcTime,
      open: open,
      high: price > high ? price : high,
      low: price < low ? price : low,
      close: price,
      volume: volume,
    );
  }
}
