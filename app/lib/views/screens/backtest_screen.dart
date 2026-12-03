// Strategy Backtest screen comparing 20-day momentum vs equal-weight Nifty 100 and Nifty 50 index; navigated to from HomeScreen and InsightsScreen.
import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../controllers/backtest_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../../models/backtest_result.dart';
import '../widgets/stat_card.dart';

class BacktestScreen extends ConsumerStatefulWidget {
  const BacktestScreen({super.key});

  @override
  ConsumerState<BacktestScreen> createState() => _BacktestScreenState();
}

class _BacktestScreenState extends ConsumerState<BacktestScreen> {
  String _range = '6M';
  static const _ranges = ['3M', '6M', '1Y'];

  @override
  Widget build(BuildContext context) {
    final backtestAsync = ref.watch(backtestControllerProvider(_range));

    return Scaffold(
      appBar: AppBar(title: const Text('20-Day Momentum Backtest')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(18, 12, 18, 28),
        children: [
          Row(
            children: _ranges.map((r) {
              final active = r == _range;
              return Expanded(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 4),
                  child: ChoiceChip(
                    label: Center(child: Text(r)),
                    selected: active,
                    onSelected: (_) => setState(() => _range = r),
                  ),
                ),
              );
            }).toList(),
          ),
          const SizedBox(height: 16),
          backtestAsync.when(
            loading: () => const Padding(
              padding: EdgeInsets.symmetric(vertical: 64),
              child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
            ),
            error: (e, _) => Text('Backtest failed: $e', style: const TextStyle(color: AppTheme.red)),
            data: (bt) => Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        label: '20-Day Momentum',
                        value: InrFormat.signedPercent(bt.momentumReturnPercent),
                        valueColor: bt.momentumReturnPercent >= 0 ? AppTheme.green : AppTheme.red,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: StatCard(
                        label: 'Equal-Weight',
                        value: InrFormat.signedPercent(bt.equalWeightReturnPercent),
                        valueColor: bt.equalWeightReturnPercent >= 0 ? AppTheme.green : AppTheme.red,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: StatCard(
                        label: 'Nifty 50',
                        value: InrFormat.signedPercent(bt.nifty50ReturnPercent),
                        valueColor: bt.nifty50ReturnPercent >= 0 ? AppTheme.green : AppTheme.red,
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 16),
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        const Text(
                          'Cumulative Return (%)',
                          style: TextStyle(fontSize: 14, fontWeight: FontWeight.w600),
                        ),
                        const SizedBox(height: 14),
                        _buildThreeLineChart(bt.curve),
                        const SizedBox(height: 12),
                        const Wrap(
                          spacing: 14,
                          children: [
                            _LegendDot(color: AppTheme.textPrimary, label: '20-Day Momentum'),
                            _LegendDot(color: AppTheme.muted, label: 'Equal-Weight'),
                            _LegendDot(color: AppTheme.green, label: 'Nifty 50'),
                          ],
                        ),
                      ],
                    ),
                  ),
                ),
                const SizedBox(height: 18),
                Center(
                  child: Text(
                    bt.disclaimer,
                    style: const TextStyle(color: AppTheme.muted, fontSize: 11),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildThreeLineChart(List<BacktestPoint> curve) {
    if (curve.length < 2) {
      return const SizedBox(
        height: 180,
        child: Center(child: Text('Not enough historical candles', style: TextStyle(color: AppTheme.textSecondary))),
      );
    }
    final momSpots = <FlSpot>[];
    final eqSpots = <FlSpot>[];
    final niftySpots = <FlSpot>[];
    for (int i = 0; i < curve.length; i++) {
      momSpots.add(FlSpot(i.toDouble(), curve[i].momentum));
      eqSpots.add(FlSpot(i.toDouble(), curve[i].equalWeight));
      niftySpots.add(FlSpot(i.toDouble(), curve[i].nifty50));
    }

    return SizedBox(
      height: 200,
      child: LineChart(
        LineChartData(
          gridData: const FlGridData(show: false),
          titlesData: const FlTitlesData(show: false),
          borderData: FlBorderData(show: false),
          lineBarsData: [
            LineChartBarData(spots: momSpots, isCurved: true, color: AppTheme.textPrimary, barWidth: 2.2, dotData: const FlDotData(show: false)),
            LineChartBarData(spots: eqSpots, isCurved: true, color: AppTheme.muted, barWidth: 1.8, dotData: const FlDotData(show: false)),
            LineChartBarData(spots: niftySpots, isCurved: true, color: AppTheme.green, barWidth: 1.8, dotData: const FlDotData(show: false)),
          ],
        ),
      ),
    );
  }
}

class _LegendDot extends StatelessWidget {
  final Color color;
  final String label;

  const _LegendDot({required this.color, required this.label});

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Container(width: 10, height: 10, decoration: BoxDecoration(color: color, shape: BoxShape.circle)),
        const SizedBox(width: 6),
        Text(label, style: const TextStyle(color: AppTheme.textSecondary, fontSize: 11)),
      ],
    );
  }
}
