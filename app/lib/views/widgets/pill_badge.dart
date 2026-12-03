// Reusable rounded pill badge for status labels and percentage changes; used across screens and cards.
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';

class PillBadge extends StatelessWidget {
  final String text;
  final Color textColor;
  final Color backgroundColor;
  final Color? borderColor;

  const PillBadge({
    super.key,
    required this.text,
    this.textColor = AppTheme.textSecondary,
    this.backgroundColor = AppTheme.surface,
    this.borderColor,
  });

  factory PillBadge.pnl(double percent) {
    final positive = percent >= 0;
    return PillBadge(
      text: '${positive ? '+' : ''}${percent.toStringAsFixed(2)}%',
      textColor: positive ? AppTheme.green : AppTheme.red,
      backgroundColor: positive ? AppTheme.greenBg : AppTheme.redBg,
    );
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: backgroundColor,
        borderRadius: BorderRadius.circular(20),
        border: borderColor != null ? Border.all(color: borderColor!) : null,
      ),
      child: Text(
        text,
        style: TextStyle(
          color: textColor,
          fontSize: 11,
          fontWeight: FontWeight.w600,
          letterSpacing: 0.3,
        ),
      ),
    );
  }
}
