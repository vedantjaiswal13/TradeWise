// Live Market screen (Trade tab) with index ticker, All/Gainers/Losers/Watchlist tabs, and live-flashing quotes; navigated to from bottom nav.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../controllers/market_controller.dart';
import '../../controllers/portfolio_controller.dart';
import '../../controllers/watchlist_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../models/stock_quote.dart';
import '../widgets/index_ticker.dart';
import '../widgets/market_closed_banner.dart';
import '../widgets/stock_list_tile.dart';

class MarketScreen extends ConsumerStatefulWidget {
  const MarketScreen({super.key});

  @override
  ConsumerState<MarketScreen> createState() => _MarketScreenState();
}

class _MarketScreenState extends ConsumerState<MarketScreen> {
  int _tabIndex = 0; // 0: All, 1: Gainers, 2: Losers, 3: Watchlist
  String _query = '';

  @override
  Widget build(BuildContext context) {
    final market = ref.watch(marketControllerProvider);
    final marketStatus = ref.watch(marketStatusProvider).valueOrNull;
    final watchlist = ref.watch(watchlistControllerProvider).valueOrNull ?? [];
    final watchedSymbols = watchlist.map((w) => w.symbol).toSet();
    final marketOpen = marketStatus?.marketOpen ?? true;

    List<StockQuote> list = switch (_tabIndex) {
      1 => market.gainers,
      2 => market.losers,
      3 => market.stocks.where((s) => watchedSymbols.contains(s.symbol)).toList(),
      _ => market.stocks,
    };

    if (_query.trim().isNotEmpty) {
      final q = _query.trim().toLowerCase();
      list = list
          .where((s) => s.symbol.toLowerCase().contains(q) || s.companyName.toLowerCase().contains(q))
          .toList();
    }

    return Scaffold(
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () => ref.read(marketControllerProvider.notifier).load(query: _query),
          child: ListView(
            padding: const EdgeInsets.fromLTRB(18, 12, 18, 24),
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  const Text('Live Market', style: TextStyle(fontSize: 20, fontWeight: FontWeight.w700)),
                  Text(
                    marketOpen ? 'NSE Live' : 'Last close',
                    style: TextStyle(
                      color: marketOpen ? AppTheme.green : AppTheme.textSecondary,
                      fontSize: 12,
                      fontWeight: FontWeight.w600,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 12),
              if (!marketOpen) ...[
                const MarketClosedBanner(),
                const SizedBox(height: 12),
              ],
              IndexTicker(indices: market.indices),
              const SizedBox(height: 14),
              TextField(
                onChanged: (v) {
                  setState(() => _query = v);
                  ref.read(marketControllerProvider.notifier).load(query: v);
                },
                decoration: InputDecoration(
                  hintText: 'Search Nifty 100 (RELIANCE, TCS, HDFCBANK...)',
                  prefixIcon: const Icon(Icons.search, size: 20),
                  filled: true,
                  fillColor: AppTheme.card,
                  contentPadding: const EdgeInsets.symmetric(vertical: 10),
                  border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(14),
                    borderSide: const BorderSide(color: AppTheme.border),
                  ),
                  enabledBorder: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(14),
                    borderSide: const BorderSide(color: AppTheme.border),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              _buildTabs(),
              const SizedBox(height: 12),
              if (market.isLoading && list.isEmpty)
                const Padding(
                  padding: EdgeInsets.symmetric(vertical: 48),
                  child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
                )
              else if (market.error != null && list.isEmpty)
                Text(market.error!, style: const TextStyle(color: AppTheme.red))
              else if (list.isEmpty)
                const Padding(
                  padding: EdgeInsets.symmetric(vertical: 36),
                  child: Center(
                    child: Text('No matching stocks', style: TextStyle(color: AppTheme.textSecondary)),
                  ),
                )
              else
                ...list.map(
                  (q) => StockListTile(
                    quote: q,
                    onTap: () => context.push('/stock/${q.symbol}'),
                  ),
                ),
            ],
          ),
        ),
      ),
      bottomNavigationBar: NavigationBar(
        backgroundColor: AppTheme.surface,
        selectedIndex: 1,
        onDestinationSelected: (idx) {
          if (idx == 0) context.go('/home');
          if (idx == 2) context.go('/insights');
          if (idx == 3) context.go('/account');
        },
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_outlined), label: 'Home'),
          NavigationDestination(icon: Icon(Icons.candlestick_chart), label: 'Trade'),
          NavigationDestination(icon: Icon(Icons.psychology_outlined), label: 'Insights'),
          NavigationDestination(icon: Icon(Icons.person_outline), label: 'Account'),
        ],
      ),
    );
  }

  Widget _buildTabs() {
    const labels = ['All', 'Gainers', 'Losers', 'Watchlist'];
    return Container(
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: AppTheme.surface,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: AppTheme.border),
      ),
      child: Row(
        children: List.generate(labels.length, (i) {
          final active = _tabIndex == i;
          return Expanded(
            child: GestureDetector(
              onTap: () => setState(() => _tabIndex = i),
              child: Container(
                padding: const EdgeInsets.symmetric(vertical: 8),
                decoration: BoxDecoration(
                  color: active ? AppTheme.cardHigh : Colors.transparent,
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Text(
                  labels[i],
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color: active ? AppTheme.textPrimary : AppTheme.textSecondary,
                    fontSize: 12,
                    fontWeight: active ? FontWeight.w600 : FontWeight.w400,
                  ),
                ),
              ),
            ),
          );
        }),
      ),
    );
  }
}
