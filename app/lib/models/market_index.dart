// Plain data model for market indices (Nifty 50, Nifty Bank, Sensex); parsed by MarketService.
class MarketIndex {
  final String symbol;
  final String name;
  final double value;
  final double change;
  final double changePercent;
  final bool marketOpen;
  final String quoteLabel;
  final DateTime timestamp;

  const MarketIndex({
    required this.symbol,
    required this.name,
    required this.value,
    required this.change,
    required this.changePercent,
    required this.marketOpen,
    required this.quoteLabel,
    required this.timestamp,
  });

  factory MarketIndex.fromJson(Map<String, dynamic> json) {
    return MarketIndex(
      symbol: json['symbol'] as String,
      name: json['name'] as String,
      value: (json['value'] as num).toDouble(),
      change: (json['change'] as num).toDouble(),
      changePercent: (json['changePercent'] as num).toDouble(),
      marketOpen: json['marketOpen'] as bool? ?? false,
      quoteLabel: json['quoteLabel'] as String? ?? 'Last close',
      timestamp: DateTime.parse(json['timestamp'] as String),
    );
  }
}
