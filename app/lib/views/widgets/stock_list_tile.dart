// Market stock row that flashes green or red briefly when its live price changes; used on MarketScreen.
import 'dart:async';
import 'package:flutter/material.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../../models/stock_quote.dart';

class StockListTile extends StatefulWidget {
  final StockQuote quote;
  final VoidCallback onTap;

  const StockListTile({
    super.key,
    required this.quote,
    required this.onTap,
  });

  @override
  State<StockListTile> createState() => _StockListTileState();
}

class _StockListTileState extends State<StockListTile> {
  Color? _flashColor;
  Timer? _timer;

  @override
  void didUpdateWidget(covariant StockListTile oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (widget.quote.lastPrice != oldWidget.quote.lastPrice) {
      final up = widget.quote.lastPrice > oldWidget.quote.lastPrice;
      setState(() => _flashColor = up ? AppTheme.greenBg : AppTheme.redBg);
      _timer?.cancel();
      _timer = Timer(const Duration(milliseconds: 500), () {
        if (mounted) setState(() => _flashColor = null);
      });
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final q = widget.quote;
    final pos = q.changePercent >= 0;

    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: InkWell(
        onTap: widget.onTap,
        borderRadius: BorderRadius.circular(16),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 250),
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
          decoration: BoxDecoration(
            color: _flashColor ?? AppTheme.card,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(color: AppTheme.border),
          ),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      q.symbol,
                      style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      '${q.companyName} · Vol ${InrFormat.volume(q.volume)}',
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(color: AppTheme.textSecondary, fontSize: 11),
                    ),
                  ],
                ),
              ),
              const SizedBox(width: 10),
              Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  Text(
                    InrFormat.currency(q.lastPrice),
                    style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    '${InrFormat.signedPercent(q.changePercent)} (${InrFormat.signedCurrency(q.change)})',
                    style: TextStyle(
                      color: pos ? AppTheme.green : AppTheme.red,
                      fontSize: 11,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
            ],
          ),
        ),
      ),
    );
  }
}
