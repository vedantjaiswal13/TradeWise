// NSE stock detail and paper trade screen with live WebSocket quote, OHLC chart, and buy/sell sheet.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../../controllers/candle_controller.dart';
import '../../controllers/history_controller.dart';
import '../../controllers/portfolio_controller.dart';
import '../../controllers/quote_controller.dart';
import '../../controllers/watchlist_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../../models/holding.dart';
import '../widgets/candle_chart.dart';
import '../widgets/pill_badge.dart';
import '../widgets/price_chart.dart';
import '../widgets/trade_sheet.dart';

class StockDetailScreen extends ConsumerStatefulWidget {
  final String symbol;

  const StockDetailScreen({super.key, required this.symbol});

  @override
  ConsumerState<StockDetailScreen> createState() => _StockDetailScreenState();
}

class _StockDetailScreenState extends ConsumerState<StockDetailScreen> {
  bool _isCandleMode = false;
  String _selectedRange = '6M';
  String _selectedInterval = '1D';
  static const _ranges = ['1D', '1W', '1M', '6M', '1Y', 'ALL'];
  static const _intervals = ['1m', '5m', '15m', '1h', '1D'];

  @override
  Widget build(BuildContext context) {
    final upperSymbol = widget.symbol.toUpperCase();
    final quoteAsync = ref.watch(quoteControllerProvider(upperSymbol));
    final candlesAsync = ref.watch(historyControllerProvider((symbol: upperSymbol, range: _selectedRange)));
    final ohlcAsync = _isCandleMode
        ? ref.watch(candleControllerProvider((symbol: upperSymbol, interval: _selectedInterval)))
        : null;
    final portfolio = ref.watch(portfolioControllerProvider).valueOrNull;
    final watchlist = ref.watch(watchlistControllerProvider).valueOrNull ?? [];
    final isWatched = watchlist.any((w) => w.symbol == upperSymbol);

    Holding? holding;
    if (portfolio != null) {
      for (final h in portfolio.holdings) {
        if (h.symbol == upperSymbol) {
          holding = h;
          break;
        }
      }
    }

    return Scaffold(
      appBar: AppBar(
        title: Text('NSE: $upperSymbol', style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600)),
        actions: [
          IconButton(
            onPressed: () => ref.read(watchlistControllerProvider.notifier).toggle(upperSymbol),
            icon: Icon(isWatched ? Icons.star : Icons.star_border, color: AppTheme.textPrimary),
          ),
        ],
      ),
      body: quoteAsync.when(
        loading: () => const Center(child: CircularProgressIndicator(strokeWidth: 2)),
        error: (err, _) => Center(
          child: Padding(
            padding: const EdgeInsets.all(20),
            child: Text('Could not load quote: $err', style: const TextStyle(color: AppTheme.red)),
          ),
        ),
        data: (quote) {
          final positive = quote.change >= 0;
          return ListView(
            padding: const EdgeInsets.fromLTRB(18, 8, 18, 28),
            children: [
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(14),
                  child: Row(
                    children: [
                      Container(
                        width: 42,
                        height: 42,
                        decoration: BoxDecoration(
                          color: AppTheme.surface,
                          borderRadius: BorderRadius.circular(12),
                          border: Border.all(color: AppTheme.border),
                        ),
                        child: Center(
                          child: Text(
                            upperSymbol.substring(0, upperSymbol.length.clamp(0, 2)),
                            style: const TextStyle(fontWeight: FontWeight.w700),
                          ),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              quote.companyName,
                              maxLines: 1,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                            ),
                            Text(
                              '${quote.sector} · Paper',
                              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                            ),
                          ],
                        ),
                      ),
                      PillBadge(
                        text: quote.marketOpen ? 'SIMULATED' : 'Market Closed',
                        textColor: quote.marketOpen ? AppTheme.textSecondary : AppTheme.red,
                        borderColor: AppTheme.border,
                      ),
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 12),
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(18),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Text(
                            InrFormat.currency(quote.lastPrice),
                            style: const TextStyle(fontSize: 30, fontWeight: FontWeight.w700),
                          ),
                          Text(
                            '${InrFormat.signedPercent(quote.changePercent)} · ${InrFormat.signedCurrency(quote.change)}',
                            style: TextStyle(
                              color: positive ? AppTheme.green : AppTheme.red,
                              fontSize: 12,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 4),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Expanded(
                            child: Text(
                              'Simulated live quote · ${quote.quoteLabel}${quote.stale ? ' (stale)' : ''}',
                              style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                            ),
                          ),
                          Container(
                            padding: const EdgeInsets.all(2),
                            decoration: BoxDecoration(
                              color: AppTheme.surface,
                              borderRadius: BorderRadius.circular(10),
                              border: Border.all(color: AppTheme.border),
                            ),
                            child: Row(
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                _modeChip('Line', !_isCandleMode, () => setState(() => _isCandleMode = false)),
                                _modeChip('Candle', _isCandleMode, () => setState(() => _isCandleMode = true)),
                              ],
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 16),
                      if (!_isCandleMode) ...[
                        candlesAsync.when(
                          loading: () => const SizedBox(
                            height: 150,
                            child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
                          ),
                          error: (e, _) => const SizedBox(
                            height: 150,
                            child: Center(child: Text('Chart unavailable', style: TextStyle(color: AppTheme.textSecondary))),
                          ),
                          data: (candles) => PriceChart(
                            values: candles.map((c) => c.close).toList(),
                            height: 150,
                          ),
                        ),
                        const SizedBox(height: 14),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: _ranges.map((r) {
                            final active = r == _selectedRange;
                            return GestureDetector(
                              onTap: () => setState(() => _selectedRange = r),
                              child: Container(
                                padding: const EdgeInsets.symmetric(horizontal: 11, vertical: 6),
                                decoration: BoxDecoration(
                                  color: active ? AppTheme.surface : Colors.transparent,
                                  borderRadius: BorderRadius.circular(8),
                                  border: active ? Border.all(color: AppTheme.border) : null,
                                ),
                                child: Text(
                                  r,
                                  style: TextStyle(
                                    color: active ? AppTheme.textPrimary : AppTheme.textSecondary,
                                    fontSize: 12,
                                    fontWeight: active ? FontWeight.w700 : FontWeight.w500,
                                  ),
                                ),
                              ),
                            );
                          }).toList(),
                        ),
                      ] else ...[
                        ohlcAsync!.when(
                          loading: () => const SizedBox(
                            height: 260,
                            child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
                          ),
                          error: (e, _) => const SizedBox(
                            height: 260,
                            child: Center(child: Text('Candles unavailable', style: TextStyle(color: AppTheme.textSecondary))),
                          ),
                          data: (ohlc) => CandleChart(candles: ohlc, height: 260),
                        ),
                        const SizedBox(height: 14),
                        Row(
                          mainAxisAlignment: MainAxisAlignment.spaceBetween,
                          children: _intervals.map((iv) {
                            final active = iv == _selectedInterval;
                            return GestureDetector(
                              onTap: () => setState(() => _selectedInterval = iv),
                              child: Container(
                                padding: const EdgeInsets.symmetric(horizontal: 11, vertical: 6),
                                decoration: BoxDecoration(
                                  color: active ? AppTheme.surface : Colors.transparent,
                                  borderRadius: BorderRadius.circular(8),
                                  border: active ? Border.all(color: AppTheme.border) : null,
                                ),
                                child: Text(
                                  iv,
                                  style: TextStyle(
                                    color: active ? AppTheme.textPrimary : AppTheme.textSecondary,
                                    fontSize: 12,
                                    fontWeight: active ? FontWeight.w700 : FontWeight.w500,
                                  ),
                                ),
                              ),
                            );
                          }).toList(),
                        ),
                      ],
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 14),
              Row(
                children: [
                  Expanded(
                    child: SizedBox(
                      height: 48,
                      child: ElevatedButton(
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppTheme.card,
                          foregroundColor: AppTheme.textPrimary,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(14),
                            side: const BorderSide(color: AppTheme.border),
                          ),
                        ),
                        onPressed: () => _openTradeSheet(upperSymbol, 'BUY', quote.lastPrice, quote.marketOpen),
                        child: const Text('+ Buy', style: TextStyle(fontWeight: FontWeight.w600)),
                      ),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: SizedBox(
                      height: 48,
                      child: ElevatedButton(
                        style: ElevatedButton.styleFrom(
                          backgroundColor: AppTheme.card,
                          foregroundColor: AppTheme.textPrimary,
                          shape: RoundedRectangleBorder(
                            borderRadius: BorderRadius.circular(14),
                            side: const BorderSide(color: AppTheme.border),
                          ),
                        ),
                        onPressed: () => _openTradeSheet(upperSymbol, 'SELL', quote.lastPrice, quote.marketOpen),
                        child: const Text('- Sell', style: TextStyle(fontWeight: FontWeight.w600)),
                      ),
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 14),
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          _statCol('Today Volume', InrFormat.volume(quote.volume), CrossAxisAlignment.start),
                          _statCol('Your Paper Shares', '${holding?.quantity ?? 0}', CrossAxisAlignment.end),
                        ],
                      ),
                      const SizedBox(height: 14),
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          _statCol(
                            'Avg Entry Price',
                            holding != null ? InrFormat.currency(holding.avgPrice) : '—',
                            CrossAxisAlignment.start,
                          ),
                          _statCol(
                            'Unrealized P&L',
                            holding != null ? InrFormat.signedCurrency(holding.unrealizedPnl) : '—',
                            CrossAxisAlignment.end,
                            valueColor: holding == null
                                ? null
                                : (holding.unrealizedPnl >= 0 ? AppTheme.green : AppTheme.red),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
            ],
          );
        },
      ),
    );
  }

  Widget _modeChip(String label, bool active, VoidCallback onTap) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
        decoration: BoxDecoration(
          color: active ? AppTheme.cardHigh : Colors.transparent,
          borderRadius: BorderRadius.circular(8),
        ),
        child: Text(
          label,
          style: TextStyle(
            color: active ? AppTheme.textPrimary : AppTheme.textSecondary,
            fontSize: 11,
            fontWeight: active ? FontWeight.w700 : FontWeight.w500,
          ),
        ),
      ),
    );
  }

  void _openTradeSheet(String symbol, String side, double price, bool marketOpen) {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: AppTheme.surface,
      builder: (_) => TradeSheet(
        symbol: symbol,
        side: side,
        currentPrice: price,
        marketOpen: marketOpen,
      ),
    );
  }

  Widget _statCol(String label, String value, CrossAxisAlignment align, {Color? valueColor}) {
    return Column(
      crossAxisAlignment: align,
      children: [
        Text(label, style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12)),
        const SizedBox(height: 4),
        Text(
          value,
          style: TextStyle(
            color: valueColor ?? AppTheme.textPrimary,
            fontSize: 16,
            fontWeight: FontWeight.w700,
          ),
        ),
      ],
    );
  }
}
