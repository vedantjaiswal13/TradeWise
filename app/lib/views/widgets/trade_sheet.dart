// Bottom sheet for confirming BUY/SELL whole-share delivery orders with estimated Indian charges; used by StockDetailScreen.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../controllers/trade_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';

class TradeSheet extends ConsumerStatefulWidget {
  final String symbol;
  final String side;
  final double currentPrice;
  final bool marketOpen;

  const TradeSheet({
    super.key,
    required this.symbol,
    required this.side,
    required this.currentPrice,
    required this.marketOpen,
  });

  @override
  ConsumerState<TradeSheet> createState() => _TradeSheetState();
}

class _TradeSheetState extends ConsumerState<TradeSheet> {
  int _quantity = 1;

  @override
  void initState() {
    super.initState();
    Future.microtask(() {
      ref.read(tradeControllerProvider.notifier).loadPreview(widget.symbol, widget.side, _quantity);
    });
  }

  void _updateQty(int next) {
    if (next < 1) return;
    setState(() => _quantity = next);
    ref.read(tradeControllerProvider.notifier).loadPreview(widget.symbol, widget.side, _quantity);
  }

  @override
  Widget build(BuildContext context) {
    final tradeState = ref.watch(tradeControllerProvider);
    final isBuy = widget.side == 'BUY';
    final preview = tradeState.preview;

    return Padding(
      padding: EdgeInsets.fromLTRB(20, 20, 20, MediaQuery.of(context).viewInsets.bottom + 24),
      child: Column(
        mainAxisSize: MainAxisSize.min,
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                '${isBuy ? 'Buy' : 'Sell'} ${widget.symbol}',
                style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w700),
              ),
              Text(
                InrFormat.currency(widget.currentPrice),
                style: const TextStyle(color: AppTheme.textSecondary, fontSize: 15),
              ),
            ],
          ),
          const SizedBox(height: 16),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              const Text('Whole Shares (Delivery)', style: TextStyle(color: AppTheme.textSecondary)),
              Row(
                children: [
                  IconButton(
                    onPressed: _quantity > 1 ? () => _updateQty(_quantity - 1) : null,
                    icon: const Icon(Icons.remove_circle_outline),
                  ),
                  Text('$_quantity', style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
                  IconButton(
                    onPressed: () => _updateQty(_quantity + 1),
                    icon: const Icon(Icons.add_circle_outline),
                  ),
                ],
              ),
            ],
          ),
          const Divider(color: AppTheme.border),
          if (preview != null) ...[
            _row('Order Value', InrFormat.currency(preview.grossAmount)),
            _row('Brokerage (Estimated)', InrFormat.currency(preview.brokerage)),
            _row('STT (Estimated)', InrFormat.currency(preview.stt)),
            _row('Exchange + GST (Estimated)', InrFormat.currency(preview.exchangeCharges + preview.gst)),
            const Divider(color: AppTheme.border),
            _row(
              isBuy ? 'Estimated Total Debit' : 'Estimated Net Credit',
              InrFormat.currency(preview.netAmount),
              bold: true,
            ),
          ] else if (tradeState.isLoadingPreview) ...[
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 16),
              child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
            ),
          ],
          if (!widget.marketOpen) ...[
            const SizedBox(height: 10),
            const Text(
              'NSE is closed (9:15 AM – 3:30 PM IST). Orders will be rejected when market hours are enforced.',
              style: TextStyle(color: AppTheme.red, fontSize: 12),
            ),
          ],
          if (tradeState.error != null) ...[
            const SizedBox(height: 8),
            Text(tradeState.error!, style: const TextStyle(color: AppTheme.red, fontSize: 12)),
          ],
          const SizedBox(height: 16),
          SizedBox(
            width: double.infinity,
            height: 50,
            child: ElevatedButton(
              style: ElevatedButton.styleFrom(
                backgroundColor: isBuy ? AppTheme.green : AppTheme.red,
                foregroundColor: Colors.black,
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
              ),
              onPressed: tradeState.isSubmitting
                  ? null
                  : () async {
                      final order = await ref
                          .read(tradeControllerProvider.notifier)
                          .submitOrder(widget.symbol, widget.side, _quantity);
                      if (order != null && context.mounted) {
                        Navigator.pop(context, order);
                      }
                    },
              child: tradeState.isSubmitting
                  ? const SizedBox(
                      width: 20,
                      height: 20,
                      child: CircularProgressIndicator(strokeWidth: 2, color: Colors.black),
                    )
                  : Text(
                      'Confirm ${isBuy ? 'Buy' : 'Sell'} $_quantity Share${_quantity > 1 ? 's' : ''}',
                      style: const TextStyle(fontWeight: FontWeight.w700),
                    ),
            ),
          ),
        ],
      ),
    );
  }

  Widget _row(String label, String value, {bool bold = false}) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(
            label,
            style: TextStyle(
              color: bold ? AppTheme.textPrimary : AppTheme.textSecondary,
              fontWeight: bold ? FontWeight.w700 : FontWeight.w400,
              fontSize: 13,
            ),
          ),
          Text(
            value,
            style: TextStyle(
              color: AppTheme.textPrimary,
              fontWeight: bold ? FontWeight.w700 : FontWeight.w500,
              fontSize: 13,
            ),
          ),
        ],
      ),
    );
  }
}
