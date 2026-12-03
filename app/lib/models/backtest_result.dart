// Plain data model for 20-day momentum vs equal-weight and Nifty 50 backtest; parsed by InsightsService.
class BacktestPoint {
  final String date;
  final double momentum;
  final double equalWeight;
  final double nifty50;

  const BacktestPoint({
    required this.date,
    required this.momentum,
    required this.equalWeight,
    required this.nifty50,
  });

  factory BacktestPoint.fromJson(Map<String, dynamic> json) {
    return BacktestPoint(
      date: json['date'] as String,
      momentum: (json['momentum'] as num).toDouble(),
      equalWeight: (json['equalWeight'] as num).toDouble(),
      nifty50: (json['nifty50'] as num).toDouble(),
    );
  }
}

class BacktestResult {
  final String range;
  final double momentumReturnPercent;
  final double equalWeightReturnPercent;
  final double nifty50ReturnPercent;
  final List<BacktestPoint> curve;
  final String disclaimer;

  const BacktestResult({
    required this.range,
    required this.momentumReturnPercent,
    required this.equalWeightReturnPercent,
    required this.nifty50ReturnPercent,
    required this.curve,
    required this.disclaimer,
  });

  factory BacktestResult.fromJson(Map<String, dynamic> json) {
    final list = json['curve'] as List<dynamic>? ?? [];
    return BacktestResult(
      range: json['range'] as String? ?? '6M',
      momentumReturnPercent: (json['momentumReturnPercent'] as num?)?.toDouble() ?? 0.0,
      equalWeightReturnPercent: (json['equalWeightReturnPercent'] as num?)?.toDouble() ?? 0.0,
      nifty50ReturnPercent: (json['nifty50ReturnPercent'] as num?)?.toDouble() ?? 0.0,
      curve: list.map((e) => BacktestPoint.fromJson(e as Map<String, dynamic>)).toList(),
      disclaimer: json['disclaimer'] as String? ?? 'Educational simulation. Not investment advice.',
    );
  }
}
