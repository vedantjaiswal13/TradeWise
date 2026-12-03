// Plain data model for user behavioral insights and portfolio risk metrics; parsed by InsightsService.
class Insights {
  final bool enoughTrades;
  final int closedTradesCount;
  final String statusMessage;
  final double winRate;
  final double profitFactor;
  final int riskIndex;
  final String riskLabel;
  final int behaviorScore;
  final String topSector;
  final double topSectorPercent;
  final Map<String, double> sectorAllocation;
  final double lossCutSpeedPercent;
  final double preservedCapital;
  final String disclaimer;

  const Insights({
    required this.enoughTrades,
    required this.closedTradesCount,
    required this.statusMessage,
    required this.winRate,
    required this.profitFactor,
    required this.riskIndex,
    required this.riskLabel,
    required this.behaviorScore,
    required this.topSector,
    required this.topSectorPercent,
    required this.sectorAllocation,
    required this.lossCutSpeedPercent,
    required this.preservedCapital,
    required this.disclaimer,
  });

  factory Insights.fromJson(Map<String, dynamic> json) {
    final rawSectors = json['sectorAllocation'] as Map<String, dynamic>? ?? {};
    final sectors = rawSectors.map((k, v) => MapEntry(k, (v as num).toDouble()));
    return Insights(
      enoughTrades: json['enoughTrades'] as bool? ?? false,
      closedTradesCount: (json['closedTradesCount'] as num?)?.toInt() ?? 0,
      statusMessage: json['statusMessage'] as String? ?? 'Not enough trades yet',
      winRate: (json['winRate'] as num?)?.toDouble() ?? 0.0,
      profitFactor: (json['profitFactor'] as num?)?.toDouble() ?? 0.0,
      riskIndex: (json['riskIndex'] as num?)?.toInt() ?? 10,
      riskLabel: json['riskLabel'] as String? ?? 'Conservative',
      behaviorScore: (json['behaviorScore'] as num?)?.toInt() ?? 0,
      topSector: json['topSector'] as String? ?? 'None',
      topSectorPercent: (json['topSectorPercent'] as num?)?.toDouble() ?? 0.0,
      sectorAllocation: sectors,
      lossCutSpeedPercent: (json['lossCutSpeedPercent'] as num?)?.toDouble() ?? 0.0,
      preservedCapital: (json['preservedCapital'] as num?)?.toDouble() ?? 0.0,
      disclaimer: json['disclaimer'] as String? ?? 'Educational simulation. Not investment advice.',
    );
  }
}
