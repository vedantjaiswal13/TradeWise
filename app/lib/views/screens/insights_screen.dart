// AI Insights & Behavioral evaluation screen matching Stitch design with real user metrics; navigated to from bottom nav.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../controllers/backtest_controller.dart';
import '../../controllers/insights_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../../models/insights.dart';
import '../widgets/stat_card.dart';

class InsightsScreen extends ConsumerWidget {
  const InsightsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final insightsAsync = ref.watch(insightsControllerProvider);
    final backtestAsync = ref.watch(backtestControllerProvider('6M'));

    return Scaffold(
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () async {
            ref.invalidate(insightsControllerProvider);
            ref.invalidate(backtestControllerProvider('6M'));
          },
          child: ListView(
            padding: const EdgeInsets.fromLTRB(18, 12, 18, 28),
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('AI Insights', style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
                      Text(
                        'Behavioral & Risk Evaluation',
                        style: TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                      ),
                    ],
                  ),
                  IconButton(
                    onPressed: () => ref.invalidate(insightsControllerProvider),
                    icon: const Icon(Icons.tune),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              insightsAsync.when(
                loading: () => const Padding(
                  padding: EdgeInsets.symmetric(vertical: 48),
                  child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
                ),
                error: (err, _) => Text('$err', style: const TextStyle(color: AppTheme.red)),
                data: (ins) => Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Card(
                      child: Padding(
                        padding: const EdgeInsets.all(18),
                        child: Row(
                          children: [
                            Expanded(
                              child: Column(
                                crossAxisAlignment: CrossAxisAlignment.start,
                                children: [
                                  const Text(
                                    'PORTFOLIO RISK INDEX',
                                    style: TextStyle(
                                      color: AppTheme.textSecondary,
                                      fontSize: 11,
                                      letterSpacing: 0.7,
                                    ),
                                  ),
                                  const SizedBox(height: 6),
                                  Text(
                                    '${ins.riskIndex} / 100',
                                    style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w700),
                                  ),
                                  const SizedBox(height: 4),
                                  Text(
                                    ins.riskLabel,
                                    style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                                  ),
                                ],
                              ),
                            ),
                            ClipRRect(
                              borderRadius: BorderRadius.circular(14),
                              child: Image.asset(
                                'assets/images/risk_poly.png',
                                width: 64,
                                height: 64,
                                fit: BoxFit.cover,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ),
                    const SizedBox(height: 12),
                    if (!ins.enoughTrades)
                      Card(
                        child: Padding(
                          padding: const EdgeInsets.all(16),
                          child: Row(
                            children: [
                              const Icon(Icons.info_outline, color: AppTheme.textSecondary),
                              const SizedBox(width: 12),
                              Expanded(
                                child: Text(
                                  'Not enough trades yet (${ins.closedTradesCount}/5 closed trades). Complete 5 sell trades to unlock Win Rate, Profit Factor, and Behavior Score.',
                                  style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13),
                                ),
                              ),
                            ],
                          ),
                        ),
                      )
                    else
                      Row(
                        children: [
                          Expanded(
                            child: StatCard(
                              label: 'Win Rate',
                              value: '${ins.winRate.toStringAsFixed(1)}%',
                              subtitle: '${ins.closedTradesCount} closed trades',
                              valueColor: ins.winRate >= 50 ? AppTheme.green : AppTheme.red,
                            ),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: StatCard(
                              label: 'Profit Factor',
                              value: ins.profitFactor.toStringAsFixed(2),
                              subtitle: ins.profitFactor >= 1.5
                                  ? 'Healthy risk/reward'
                                  : 'Needs tighter stops',
                            ),
                          ),
                        ],
                      ),
                    const SizedBox(height: 20),
                    if (ins.todayReview != null) ...[
                      _TodayReviewCard(review: ins.todayReview!),
                      const SizedBox(height: 16),
                    ],
                    const Text(
                      'Trading Pattern Insights',
                      style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700),
                    ),
                    const SizedBox(height: 12),
                    Card(
                      child: Padding(
                        padding: const EdgeInsets.all(16),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                const Text(
                                  'Sector Concentration',
                                  style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                                ),
                                Text(
                                  ins.topSector == 'None'
                                      ? '0% INVESTED'
                                      : '${ins.topSectorPercent.toStringAsFixed(0)}% ${ins.topSector.toUpperCase()}',
                                  style: const TextStyle(
                                    color: AppTheme.red,
                                    fontSize: 11,
                                    fontWeight: FontWeight.w700,
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 8),
                            Text(
                              ins.topSector == 'None'
                                  ? 'Your portfolio is 100% virtual cash. Backtest a 20-day momentum strategy on Nifty 100 before deploying capital.'
                                  : '${ins.topSectorPercent.toStringAsFixed(1)}% of your invested equity sits in ${ins.topSector}. Backtest a momentum rotation to manage concentration.',
                              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13),
                            ),
                            const SizedBox(height: 12),
                            OutlinedButton(
                              style: OutlinedButton.styleFrom(
                                foregroundColor: AppTheme.textPrimary,
                                side: const BorderSide(color: AppTheme.border),
                                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                              ),
                              onPressed: () => context.push('/backtest'),
                              child: const Text('Run Backtest'),
                            ),
                          ],
                        ),
                      ),
                    ),
                    const SizedBox(height: 12),
                    Card(
                      child: Padding(
                        padding: const EdgeInsets.all(16),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                const Text(
                                  'Loss-Cut Discipline',
                                  style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                                ),
                                Text(
                                  ins.enoughTrades
                                      ? '${ins.lossCutSpeedPercent >= 0 ? '+' : ''}${ins.lossCutSpeedPercent.toStringAsFixed(0)}% FASTER'
                                      : 'PENDING',
                                  style: TextStyle(
                                    color: ins.lossCutSpeedPercent >= 0 ? AppTheme.green : AppTheme.red,
                                    fontSize: 11,
                                    fontWeight: FontWeight.w700,
                                  ),
                                ),
                              ],
                            ),
                            const SizedBox(height: 8),
                            Text(
                              ins.enoughTrades
                                  ? 'Average loss size changed by ${ins.lossCutSpeedPercent.toStringAsFixed(1)}% vs your earlier baseline, preserving ${InrFormat.currency(ins.preservedCapital)} in virtual equity.'
                                  : 'Not enough trades yet. Complete at least 5 closed trades to evaluate loss-cut speed.',
                              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13),
                            ),
                          ],
                        ),
                      ),
                    ),
                    const SizedBox(height: 12),
                    backtestAsync.when(
                      loading: () => const Card(
                        child: Padding(
                          padding: EdgeInsets.all(16),
                          child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
                        ),
                      ),
                      error: (_, __) => const SizedBox.shrink(),
                      data: (bt) => InkWell(
                        onTap: () => context.push('/backtest'),
                        borderRadius: BorderRadius.circular(20),
                        child: Card(
                          child: Padding(
                            padding: const EdgeInsets.all(16),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                const Row(
                                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                  children: [
                                    Text(
                                      '6M Strategy Backtest',
                                      style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                                    ),
                                    Text(
                                      'HISTORICAL SIM',
                                      style: TextStyle(color: AppTheme.textSecondary, fontSize: 10),
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 12),
                                _barRow('20-Day Momentum', bt.momentumReturnPercent, AppTheme.textPrimary),
                                const SizedBox(height: 10),
                                _barRow('Equal-Weight Benchmark', bt.equalWeightReturnPercent, AppTheme.muted),
                                const SizedBox(height: 10),
                                _barRow('Nifty 50 Index', bt.nifty50ReturnPercent, AppTheme.green),
                              ],
                            ),
                          ),
                        ),
                      ),
                    ),
                    const SizedBox(height: 18),
                    Center(
                      child: Text(
                        ins.disclaimer,
                        style: const TextStyle(color: AppTheme.muted, fontSize: 11),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
      bottomNavigationBar: NavigationBar(
        backgroundColor: AppTheme.surface,
        selectedIndex: 2,
        onDestinationSelected: (idx) {
          if (idx == 0) context.go('/home');
          if (idx == 1) context.go('/market');
          if (idx == 3) context.go('/account');
        },
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_outlined), label: 'Home'),
          NavigationDestination(icon: Icon(Icons.candlestick_chart), label: 'Trade'),
          NavigationDestination(icon: Icon(Icons.psychology), label: 'Insights'),
          NavigationDestination(icon: Icon(Icons.person_outline), label: 'Account'),
        ],
      ),
    );
  }

  Widget _barRow(String label, double pct, Color barColor) {
    final norm = (pct.abs() / 30.0).clamp(0.05, 1.0);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(label, style: const TextStyle(fontSize: 13)),
            Text(
              InrFormat.signedPercent(pct),
              style: TextStyle(
                color: pct >= 0 ? AppTheme.green : AppTheme.red,
                fontSize: 13,
                fontWeight: FontWeight.w600,
              ),
            ),
          ],
        ),
        const SizedBox(height: 6),
        ClipRRect(
          borderRadius: BorderRadius.circular(6),
          child: LinearProgressIndicator(
            value: norm,
            minHeight: 7,
            backgroundColor: AppTheme.cardHigh,
            valueColor: AlwaysStoppedAnimation<Color>(barColor),
          ),
        ),
      ],
    );
  }
}

class _TodayReviewCard extends StatelessWidget {
  final TodayReview review;

  const _TodayReviewCard({required this.review});

  @override
  Widget build(BuildContext context) {
    final hasMistakes = review.mistakes.isNotEmpty;
    return Card(
      margin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text(
                  "Today's Trade Review",
                  style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
                ),
                Text(
                  '${review.todayTradesCount} TRADES TODAY',
                  style: TextStyle(
                    color: hasMistakes ? AppTheme.red : AppTheme.green,
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 6),
            Text(
              review.summary,
              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13),
            ),
            if (hasMistakes) ...[
              const SizedBox(height: 12),
              ...review.mistakes.map(
                (m) => Padding(
                  padding: const EdgeInsets.only(bottom: 8),
                  child: Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(10),
                    decoration: BoxDecoration(
                      color: AppTheme.redBg,
                      borderRadius: BorderRadius.circular(12),
                      border: Border.all(color: AppTheme.red.withValues(alpha: 0.35)),
                    ),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          '${m.rule} · ${m.severity}',
                          style: const TextStyle(
                            color: AppTheme.red,
                            fontSize: 12,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                        const SizedBox(height: 3),
                        Text(
                          m.detail,
                          style: const TextStyle(color: AppTheme.textPrimary, fontSize: 12),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ],
            if (review.improvements.isNotEmpty) ...[
              const SizedBox(height: 10),
              const Text(
                'What to Improve',
                style: TextStyle(fontSize: 13, fontWeight: FontWeight.w600),
              ),
              const SizedBox(height: 6),
              ...review.improvements.map(
                (tip) => Padding(
                  padding: const EdgeInsets.only(bottom: 4),
                  child: Row(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Icon(Icons.check_circle_outline, size: 15, color: AppTheme.green),
                      const SizedBox(width: 8),
                      Expanded(
                        child: Text(
                          tip,
                          style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}
