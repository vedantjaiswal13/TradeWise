// Plain data models for stock quotes, chart candles, and search items; parsed by StockService and WsClient.
class StockQuote {
  final String symbol;
  final String companyName;
  final String sector;
  final String instrumentKey;
  final double lastPrice;
  final double previousClose;
  final double change;
  final double changePercent;
  final int volume;
  final bool stale;
  final bool marketOpen;
  final String quoteLabel;
  final DateTime timestamp;

  const StockQuote({
    required this.symbol,
    required this.companyName,
    required this.sector,
    required this.instrumentKey,
    required this.lastPrice,
    required this.previousClose,
    required this.change,
    required this.changePercent,
    required this.volume,
    required this.stale,
    required this.marketOpen,
    required this.quoteLabel,
    required this.timestamp,
  });

  factory StockQuote.fromJson(Map<String, dynamic> json) {
    return StockQuote(
      symbol: json['symbol'] as String,
      companyName: json['companyName'] as String,
      sector: json['sector'] as String,
      instrumentKey: json['instrumentKey'] as String,
      lastPrice: (json['lastPrice'] as num).toDouble(),
      previousClose: (json['previousClose'] as num).toDouble(),
      change: (json['change'] as num).toDouble(),
      changePercent: (json['changePercent'] as num).toDouble(),
      volume: (json['volume'] as num).toInt(),
      stale: json['stale'] as bool? ?? false,
      marketOpen: json['marketOpen'] as bool? ?? false,
      quoteLabel: json['quoteLabel'] as String? ?? 'Last close',
      timestamp: DateTime.parse(json['timestamp'] as String),
    );
  }

  Map<String, dynamic> toJson() => {
        'symbol': symbol,
        'companyName': companyName,
        'sector': sector,
        'instrumentKey': instrumentKey,
        'lastPrice': lastPrice,
        'previousClose': previousClose,
        'change': change,
        'changePercent': changePercent,
        'volume': volume,
        'stale': stale,
        'marketOpen': marketOpen,
        'quoteLabel': quoteLabel,
        'timestamp': timestamp.toIso8601String(),
      };
}

class CandlePoint {
  final String timestamp;
  final double open;
  final double high;
  final double low;
  final double close;
  final int volume;

  const CandlePoint({
    required this.timestamp,
    required this.open,
    required this.high,
    required this.low,
    required this.close,
    required this.volume,
  });

  factory CandlePoint.fromJson(Map<String, dynamic> json) {
    return CandlePoint(
      timestamp: json['timestamp'] as String,
      open: (json['open'] as num).toDouble(),
      high: (json['high'] as num).toDouble(),
      low: (json['low'] as num).toDouble(),
      close: (json['close'] as num).toDouble(),
      volume: (json['volume'] as num).toInt(),
    );
  }

  Map<String, dynamic> toJson() => {
        'timestamp': timestamp,
        'open': open,
        'high': high,
        'low': low,
        'close': close,
        'volume': volume,
      };
}

class StockSearchItem {
  final String symbol;
  final String companyName;
  final String sector;
  final String instrumentKey;

  const StockSearchItem({
    required this.symbol,
    required this.companyName,
    required this.sector,
    required this.instrumentKey,
  });

  factory StockSearchItem.fromJson(Map<String, dynamic> json) {
    return StockSearchItem(
      symbol: json['symbol'] as String,
      companyName: json['companyName'] as String,
      sector: json['sector'] as String,
      instrumentKey: json['instrumentKey'] as String,
    );
  }

  Map<String, dynamic> toJson() => {
        'symbol': symbol,
        'companyName': companyName,
        'sector': sector,
        'instrumentKey': instrumentKey,
      };
}
