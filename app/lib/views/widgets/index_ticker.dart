// Horizontal ticker row displaying Nifty 50, Nifty Bank, and Sensex; used on MarketScreen.
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../../models/market_index.dart';

class IndexTicker extends StatelessWidget {
  final List<MarketIndex> indices;

  const IndexTicker({super.key, required this.indices});

  @override
  Widget build(BuildContext context) {
    if (indices.isEmpty) {
      return const SizedBox.shrink();
    }
    return SizedBox(
      height: 82,
      child: ListView.separated(
        scrollDirection: Axis.horizontal,
        itemCount: indices.length,
        separatorBuilder: (_, __) => const SizedBox(width: 10),
        itemBuilder: (_, i) {
          final idx = indices[i];
          final pos = idx.change >= 0;
          return Container(
            width: 148,
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            decoration: BoxDecoration(
              color: AppTheme.card,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: AppTheme.border),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  idx.name,
                  style: const TextStyle(color: AppTheme.textSecondary, fontSize: 11, fontWeight: FontWeight.w600),
                ),
                Text(
                  idx.value.toStringAsFixed(2),
                  style: const TextStyle(color: AppTheme.textPrimary, fontSize: 15, fontWeight: FontWeight.w700),
                ),
                Text(
                  '${InrFormat.signedPercent(idx.changePercent)} (${pos ? '+' : ''}${idx.change.toStringAsFixed(1)})',
                  style: TextStyle(
                    color: pos ? AppTheme.green : AppTheme.red,
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          );
        },
      ),
    );
  }
}
