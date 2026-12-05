// Plain data model for user behavioral insights, portfolio risk, and today's mistake review; parsed by InsightsService.
class MistakeItem {
  final String rule;
  final String severity;
  final String detail;

  const MistakeItem({
    required this.rule,
    required this.severity,
    required this.detail,
  });

  factory MistakeItem.fromJson(Map<String, dynamic> json) {
    return MistakeItem(
      rule: json['rule'] as String? ?? '',
      severity: json['severity'] as String? ?? 'MEDIUM',
      detail: json['detail'] as String? ?? '',
    );
  }
}

class TodayReview {
  final int todayTradesCount;
  final String summary;
  final List<MistakeItem> mistakes;
  final List<String> improvements;

  const TodayReview({
    required this.todayTradesCount,
    required this.summary,
    required this.mistakes,
    required this.improvements,
  });

  factory TodayReview.fromJson(Map<String, dynamic> json) {
    final rawMistakes = json['mistakes'] as List<dynamic>? ?? [];
    final rawImprov = json['improvements'] as List<dynamic>? ?? [];
    return TodayReview(
      todayTradesCount: (json['todayTradesCount'] as num?)?.toInt() ?? 0,
      summary: json['summary'] as String? ?? 'No trades placed today yet.',
      mistakes: rawMistakes.map((e) => MistakeItem.fromJson(e as Map<String, dynamic>)).toList(),
      improvements: rawImprov.map((e) => e.toString()).toList(),
    );
  }
}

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
  final TodayReview? todayReview;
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
    this.todayReview,
    required this.disclaimer,
  });

  factory Insights.fromJson(Map<String, dynamic> json) {
    final rawSectors = json['sectorAllocation'] as Map<String, dynamic>? ?? {};
    final sectors = rawSectors.map((k, v) => MapEntry(k, (v as num).toDouble()));
    final rawReview = json['todayReview'] as Map<String, dynamic>?;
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
      todayReview: rawReview != null ? TodayReview.fromJson(rawReview) : null,
      disclaimer: json['disclaimer'] as String? ?? 'Educational simulation. Not investment advice.',
    );
  }
}
