// Plain data model for a user stock holding; embedded in Portfolio and parsed by PortfolioService.
class Holding {
  final String symbol;
  final String companyName;
  final String sector;
  final int quantity;
  final double avgPrice;
  final double currentPrice;
  final double marketValue;
  final double unrealizedPnl;
  final double unrealizedPnlPercent;
  final double dayChangePercent;
  final bool stale;

  const Holding({
    required this.symbol,
    required this.companyName,
    required this.sector,
    required this.quantity,
    required this.avgPrice,
    required this.currentPrice,
    required this.marketValue,
    required this.unrealizedPnl,
    required this.unrealizedPnlPercent,
    required this.dayChangePercent,
    required this.stale,
  });

  factory Holding.fromJson(Map<String, dynamic> json) {
    return Holding(
      symbol: json['symbol'] as String,
      companyName: json['companyName'] as String,
      sector: json['sector'] as String,
      quantity: (json['quantity'] as num).toInt(),
      avgPrice: (json['avgPrice'] as num).toDouble(),
      currentPrice: (json['currentPrice'] as num).toDouble(),
      marketValue: (json['marketValue'] as num).toDouble(),
      unrealizedPnl: (json['unrealizedPnl'] as num).toDouble(),
      unrealizedPnlPercent: (json['unrealizedPnlPercent'] as num).toDouble(),
      dayChangePercent: (json['dayChangePercent'] as num).toDouble(),
      stale: json['stale'] as bool? ?? false,
    );
  }

  Map<String, dynamic> toJson() => {
        'symbol': symbol,
        'companyName': companyName,
        'sector': sector,
        'quantity': quantity,
        'avgPrice': avgPrice,
        'currentPrice': currentPrice,
        'marketValue': marketValue,
        'unrealizedPnl': unrealizedPnl,
        'unrealizedPnlPercent': unrealizedPnlPercent,
        'dayChangePercent': dayChangePercent,
        'stale': stale,
      };
}
