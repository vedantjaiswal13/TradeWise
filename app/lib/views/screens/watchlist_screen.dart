// Watchlist screen showing starred Nifty 100 stocks with live/last-close prices; navigated to from AccountScreen.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../controllers/portfolio_controller.dart';
import '../../controllers/watchlist_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../widgets/market_closed_banner.dart';

class WatchlistScreen extends ConsumerWidget {
  const WatchlistScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final watchlistAsync = ref.watch(watchlistControllerProvider);
    final marketAsync = ref.watch(marketStatusProvider);
    final marketOpen = marketAsync.valueOrNull?.marketOpen ?? true;

    return Scaffold(
      appBar: AppBar(title: const Text('Watchlist')),
      body: RefreshIndicator(
        onRefresh: () async => ref.invalidate(watchlistControllerProvider),
        child: ListView(
          padding: const EdgeInsets.fromLTRB(18, 12, 18, 28),
          children: [
            if (!marketOpen) ...[
              const MarketClosedBanner(),
              const SizedBox(height: 12),
            ],
            watchlistAsync.when(
              loading: () => const Padding(
                padding: EdgeInsets.symmetric(vertical: 48),
                child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
              ),
              error: (e, _) => Text('$e', style: const TextStyle(color: AppTheme.red)),
              data: (items) {
                if (items.isEmpty) {
                  return const Padding(
                    padding: EdgeInsets.symmetric(vertical: 80),
                    child: Center(
                      child: Text(
                        'Your watchlist is empty.\nOpen any Nifty 100 stock and tap the star icon.',
                        textAlign: TextAlign.center,
                        style: TextStyle(color: AppTheme.textSecondary, fontSize: 13),
                      ),
                    ),
                  );
                }
                return Column(
                  children: items.map((w) {
                    final quote = w.quote;
                    final pos = (quote?.changePercent ?? 0) >= 0;
                    return Padding(
                      padding: const EdgeInsets.only(bottom: 10),
                      child: Card(
                        margin: EdgeInsets.zero,
                        child: ListTile(
                          onTap: () => context.push('/stock/${w.symbol}'),
                          title: Text(
                            '${w.symbol} · ${w.companyName}',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: const TextStyle(fontWeight: FontWeight.w600),
                          ),
                          subtitle: Text(
                            '${w.sector} · ${quote?.quoteLabel ?? 'Last close'}',
                            style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                          ),
                          trailing: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              if (quote != null)
                                Column(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  crossAxisAlignment: CrossAxisAlignment.end,
                                  children: [
                                    Text(
                                      InrFormat.currency(quote.lastPrice),
                                      style: const TextStyle(fontWeight: FontWeight.w600),
                                    ),
                                    Text(
                                      InrFormat.signedPercent(quote.changePercent),
                                      style: TextStyle(
                                        color: pos ? AppTheme.green : AppTheme.red,
                                        fontSize: 11,
                                        fontWeight: FontWeight.w600,
                                      ),
                                    ),
                                  ],
                                ),
                              IconButton(
                                icon: const Icon(Icons.star, size: 20),
                                onPressed: () =>
                                    ref.read(watchlistControllerProvider.notifier).toggle(w.symbol),
                              ),
                            ],
                          ),
                        ),
                      ),
                    );
                  }).toList(),
                );
              },
            ),
          ],
        ),
      ),
    );
  }
}
