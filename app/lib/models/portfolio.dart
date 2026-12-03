// Plain data model for portfolio summary, holdings, and historical net worth snapshots; parsed by PortfolioService.
import 'holding.dart';

class PortfolioSnapshotPoint {
  final String date;
  final double netWorth;
  final double cashBalance;
  final double holdingsValue;

  const PortfolioSnapshotPoint({
    required this.date,
    required this.netWorth,
    required this.cashBalance,
    required this.holdingsValue,
  });

  factory PortfolioSnapshotPoint.fromJson(Map<String, dynamic> json) {
    return PortfolioSnapshotPoint(
      date: json['date'] as String,
      netWorth: (json['netWorth'] as num).toDouble(),
      cashBalance: (json['cashBalance'] as num).toDouble(),
      holdingsValue: (json['holdingsValue'] as num).toDouble(),
    );
  }

  Map<String, dynamic> toJson() => {
        'date': date,
        'netWorth': netWorth,
        'cashBalance': cashBalance,
        'holdingsValue': holdingsValue,
      };
}

class Portfolio {
  final double cashBalance;
  final double initialCapital;
  final double holdingsValue;
  final double netWorth;
  final double totalPnl;
  final double totalPnlPercent;
  final double todayPnl;
  final bool marketOpen;
  final List<Holding> holdings;
  final List<PortfolioSnapshotPoint> snapshots;

  const Portfolio({
    required this.cashBalance,
    required this.initialCapital,
    required this.holdingsValue,
    required this.netWorth,
    required this.totalPnl,
    required this.totalPnlPercent,
    required this.todayPnl,
    required this.marketOpen,
    required this.holdings,
    required this.snapshots,
  });

  factory Portfolio.fromJson(Map<String, dynamic> json) {
    return Portfolio(
      cashBalance: (json['cashBalance'] as num).toDouble(),
      initialCapital: (json['initialCapital'] as num).toDouble(),
      holdingsValue: (json['holdingsValue'] as num).toDouble(),
      netWorth: (json['netWorth'] as num).toDouble(),
      totalPnl: (json['totalPnl'] as num).toDouble(),
      totalPnlPercent: (json['totalPnlPercent'] as num).toDouble(),
      todayPnl: (json['todayPnl'] as num).toDouble(),
      marketOpen: json['marketOpen'] as bool? ?? false,
      holdings: (json['holdings'] as List<dynamic>)
          .map((e) => Holding.fromJson(e as Map<String, dynamic>))
          .toList(),
      snapshots: (json['snapshots'] as List<dynamic>)
          .map((e) => PortfolioSnapshotPoint.fromJson(e as Map<String, dynamic>))
          .toList(),
    );
  }

  Map<String, dynamic> toJson() => {
        'cashBalance': cashBalance,
        'initialCapital': initialCapital,
        'holdingsValue': holdingsValue,
        'netWorth': netWorth,
        'totalPnl': totalPnl,
        'totalPnlPercent': totalPnlPercent,
        'todayPnl': todayPnl,
        'marketOpen': marketOpen,
        'holdings': holdings.map((h) => h.toJson()).toList(),
        'snapshots': snapshots.map((s) => s.toJson()).toList(),
      };
}
