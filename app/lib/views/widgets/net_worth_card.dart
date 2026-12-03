// Portfolio net worth summary card with Indian currency formatting and equity curve; used on HomeScreen.
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../../models/portfolio.dart';
import 'pill_badge.dart';
import 'price_chart.dart';

class NetWorthCard extends StatelessWidget {
  final Portfolio portfolio;

  const NetWorthCard({super.key, required this.portfolio});

  @override
  Widget build(BuildContext context) {
    final chartValues = portfolio.snapshots.length >= 2
        ? portfolio.snapshots.map((s) => s.netWorth).toList()
        : [portfolio.initialCapital, portfolio.netWorth];

    final todayColor = portfolio.todayPnl >= 0 ? AppTheme.green : AppTheme.red;

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(18),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                const Text(
                  'Simulated Net Worth',
                  style: TextStyle(color: AppTheme.textSecondary, fontSize: 13),
                ),
                PillBadge.pnl(portfolio.totalPnlPercent),
              ],
            ),
            const SizedBox(height: 6),
            Text(
              InrFormat.currency(portfolio.netWorth),
              style: const TextStyle(
                color: AppTheme.textPrimary,
                fontSize: 30,
                fontWeight: FontWeight.w700,
                letterSpacing: -0.5,
              ),
            ),
            const SizedBox(height: 14),
            PriceChart(values: chartValues, height: 95),
            const SizedBox(height: 14),
            Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      'VIRTUAL CASH',
                      style: TextStyle(
                        color: AppTheme.textSecondary,
                        fontSize: 10,
                        letterSpacing: 0.7,
                      ),
                    ),
                    const SizedBox(height: 3),
                    Text(
                      InrFormat.currency(portfolio.cashBalance),
                      style: const TextStyle(
                        color: AppTheme.textPrimary,
                        fontSize: 15,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ],
                ),
                Column(
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    const Text(
                      'TODAY P&L',
                      style: TextStyle(
                        color: AppTheme.textSecondary,
                        fontSize: 10,
                        letterSpacing: 0.7,
                      ),
                    ),
                    const SizedBox(height: 3),
                    Text(
                      InrFormat.signedCurrency(portfolio.todayPnl),
                      style: TextStyle(
                        color: todayColor,
                        fontSize: 15,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
