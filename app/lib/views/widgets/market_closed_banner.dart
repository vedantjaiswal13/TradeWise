// Displays a Market Closed status banner when NSE is outside trading hours or on a holiday; used on HomeScreen and StockDetailScreen.
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';

class MarketClosedBanner extends StatelessWidget {
  const MarketClosedBanner({super.key});

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
      decoration: BoxDecoration(
        color: AppTheme.redBg.withValues(alpha: 0.65),
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: AppTheme.red.withValues(alpha: 0.4)),
      ),
      child: const Row(
        children: [
          Icon(Icons.schedule, size: 16, color: AppTheme.red),
          SizedBox(width: 8),
          Expanded(
            child: Text(
              'Market Closed · NSE hours 9:15 AM – 3:30 PM IST (Mon–Fri). Showing last close.',
              style: TextStyle(color: AppTheme.textPrimary, fontSize: 12),
            ),
          ),
        ],
      ),
    );
  }
}
