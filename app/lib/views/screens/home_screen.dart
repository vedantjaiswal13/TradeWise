// Portfolio and NSE market home screen connected to live backend data; navigated to after login.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import '../../controllers/auth_controller.dart';
import '../../controllers/history_controller.dart';
import '../../controllers/portfolio_controller.dart';
import '../../controllers/trade_controller.dart';
import '../../controllers/watchlist_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../widgets/holding_tile.dart';
import '../widgets/market_closed_banner.dart';
import '../widgets/net_worth_card.dart';

class HomeScreen extends ConsumerStatefulWidget {
  const HomeScreen({super.key});

  @override
  ConsumerState<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends ConsumerState<HomeScreen> {
  int _selectedTab = 0; // 0: Holdings, 1: Orders, 2: Watchlist

  void _openSearchSheet() {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      backgroundColor: AppTheme.surface,
      builder: (_) => const _StockSearchSheet(),
    );
  }

  @override
  Widget build(BuildContext context) {
    final user = ref.watch(authControllerProvider).user;
    final portfolioAsync = ref.watch(portfolioControllerProvider);
    final ordersAsync = ref.watch(ordersHistoryProvider);
    final watchlistAsync = ref.watch(watchlistControllerProvider);
    final firstName = (user?.fullName ?? 'Trader').split(' ').first;

    return Scaffold(
      body: SafeArea(
        child: RefreshIndicator(
          onRefresh: () async {
            await ref.read(portfolioControllerProvider.notifier).refresh();
            ref.invalidate(ordersHistoryProvider);
            ref.invalidate(watchlistControllerProvider);
          },
          child: ListView(
            padding: const EdgeInsets.fromLTRB(18, 12, 18, 24),
            children: [
              Row(
                children: [
                  CircleAvatar(
                    radius: 20,
                    backgroundColor: AppTheme.card,
                    child: Text(
                      firstName.isNotEmpty ? firstName[0].toUpperCase() : 'T',
                      style: const TextStyle(color: AppTheme.textPrimary, fontWeight: FontWeight.w700),
                    ),
                  ),
                  const SizedBox(width: 12),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Hello, $firstName',
                          style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700),
                        ),
                        const Text(
                          'Simulated Account · Active',
                          style: TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                        ),
                      ],
                    ),
                  ),
                  _circleIconButton(Icons.search, _openSearchSheet),
                  const SizedBox(width: 8),
                  _circleIconButton(Icons.notifications_none, () => context.push('/orders')),
                ],
              ),
              const SizedBox(height: 16),
              portfolioAsync.when(
                loading: () => const Padding(
                  padding: EdgeInsets.symmetric(vertical: 48),
                  child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
                ),
                error: (err, _) => Card(
                  child: Padding(
                    padding: const EdgeInsets.all(16),
                    child: Column(
                      children: [
                        Text('Could not load portfolio: $err', style: const TextStyle(color: AppTheme.red)),
                        const SizedBox(height: 8),
                        TextButton(
                          onPressed: () => ref.read(portfolioControllerProvider.notifier).refresh(),
                          child: const Text('Retry'),
                        ),
                      ],
                    ),
                  ),
                ),
                data: (portfolio) => Column(
                  children: [
                    if (!portfolio.marketOpen) ...[
                      const MarketClosedBanner(),
                      const SizedBox(height: 12),
                    ],
                    NetWorthCard(portfolio: portfolio),
                    const SizedBox(height: 14),
                    Row(
                      children: [
                        _actionTile(Icons.north_east, 'Buy', _openSearchSheet),
                        const SizedBox(width: 10),
                        _actionTile(Icons.history, 'Backtest', () => context.push('/backtest')),
                        const SizedBox(width: 10),
                        _actionTile(Icons.psychology_outlined, 'Insights', () => context.go('/insights')),
                      ],
                    ),
                    const SizedBox(height: 16),
                    _buildSegmentedTabs(),
                    const SizedBox(height: 14),
                    if (_selectedTab == 0) ...[
                      if (portfolio.holdings.isEmpty)
                        _emptyHint('No holdings yet. Tap Buy or Search to trade RELIANCE, TCS, HDFCBANK.')
                      else
                        ...portfolio.holdings.map(
                          (h) => HoldingTile(
                            holding: h,
                            onTap: () => context.push('/stock/${h.symbol}'),
                          ),
                        ),
                    ] else if (_selectedTab == 1) ...[
                      ordersAsync.when(
                        loading: () => const Center(child: CircularProgressIndicator(strokeWidth: 2)),
                        error: (e, _) => Text('$e', style: const TextStyle(color: AppTheme.red)),
                        data: (orders) => orders.isEmpty
                            ? _emptyHint('No orders placed yet.')
                            : Column(
                                children: orders.take(5).map((o) {
                                  return Card(
                                    child: ListTile(
                                      title: Text('${o.side} ${o.symbol} (${o.quantity})'),
                                      subtitle: Text('Fill ${InrFormat.currency(o.fillPrice)}'),
                                      trailing: Text(InrFormat.currency(o.netAmount)),
                                      onTap: () => context.push('/stock/${o.symbol}'),
                                    ),
                                  );
                                }).toList(),
                              ),
                      ),
                    ] else ...[
                      watchlistAsync.when(
                        loading: () => const Center(child: CircularProgressIndicator(strokeWidth: 2)),
                        error: (e, _) => Text('$e', style: const TextStyle(color: AppTheme.red)),
                        data: (items) => items.isEmpty
                            ? _emptyHint('Watchlist empty. Star any Nifty 100 stock to watch it.')
                            : Column(
                                children: items.map((w) {
                                  return Card(
                                    child: ListTile(
                                      title: Text('${w.symbol} · ${w.companyName}'),
                                      subtitle: Text(w.sector),
                                      trailing: w.quote != null
                                          ? Text(InrFormat.currency(w.quote!.lastPrice))
                                          : null,
                                      onTap: () => context.push('/stock/${w.symbol}'),
                                    ),
                                  );
                                }).toList(),
                              ),
                      ),
                    ],
                    const SizedBox(height: 14),
                    InkWell(
                      onTap: () => context.go('/insights'),
                      borderRadius: BorderRadius.circular(20),
                      child: Card(
                        margin: EdgeInsets.zero,
                        child: Padding(
                          padding: const EdgeInsets.all(14),
                          child: Row(
                            children: [
                              ClipRRect(
                                borderRadius: BorderRadius.circular(12),
                                child: Image.asset(
                                  'assets/images/risk_poly.png',
                                  width: 44,
                                  height: 44,
                                  fit: BoxFit.cover,
                                ),
                              ),
                              const SizedBox(width: 12),
                              const Expanded(
                                child: Column(
                                  crossAxisAlignment: CrossAxisAlignment.start,
                                  children: [
                                    Text(
                                      'AI Behavior & Risk',
                                      style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                                    ),
                                    SizedBox(height: 2),
                                    Text(
                                      'View win rate, sector risk & backtest',
                                      style: TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                                    ),
                                  ],
                                ),
                              ),
                              const Icon(Icons.chevron_right, color: AppTheme.textSecondary),
                            ],
                          ),
                        ),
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
        selectedIndex: 0,
        onDestinationSelected: (idx) {
          if (idx == 1) context.go('/market');
          if (idx == 2) context.go('/insights');
          if (idx == 3) context.go('/account');
        },
        destinations: const [
          NavigationDestination(icon: Icon(Icons.home_filled), label: 'Home'),
          NavigationDestination(icon: Icon(Icons.candlestick_chart), label: 'Trade'),
          NavigationDestination(icon: Icon(Icons.psychology_outlined), label: 'Insights'),
          NavigationDestination(icon: Icon(Icons.person_outline), label: 'Account'),
        ],
      ),
    );
  }

  Widget _circleIconButton(IconData icon, VoidCallback onTap) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(20),
      child: Container(
        width: 38,
        height: 38,
        decoration: BoxDecoration(
          color: AppTheme.card,
          shape: BoxShape.circle,
          border: Border.all(color: AppTheme.border),
        ),
        child: Icon(icon, size: 18, color: AppTheme.textPrimary),
      ),
    );
  }

  Widget _actionTile(IconData icon, String label, VoidCallback onTap) {
    return Expanded(
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(16),
        child: Card(
          margin: EdgeInsets.zero,
          child: Padding(
            padding: const EdgeInsets.symmetric(vertical: 14),
            child: Column(
              children: [
                Icon(icon, size: 20, color: AppTheme.textPrimary),
                const SizedBox(height: 6),
                Text(label, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
              ],
            ),
          ),
        ),
      ),
    );
  }

  Widget _buildSegmentedTabs() {
    const labels = ['Holdings', 'Orders', 'Watchlist'];
    return Container(
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: AppTheme.surface,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: AppTheme.border),
      ),
      child: Row(
        children: List.generate(labels.length, (i) {
          final selected = _selectedTab == i;
          return Expanded(
            child: GestureDetector(
              onTap: () => setState(() => _selectedTab = i),
              child: Container(
                padding: const EdgeInsets.symmetric(vertical: 9),
                decoration: BoxDecoration(
                  color: selected ? AppTheme.card : Colors.transparent,
                  borderRadius: BorderRadius.circular(10),
                ),
                child: Text(
                  labels[i],
                  textAlign: TextAlign.center,
                  style: TextStyle(
                    color: selected ? AppTheme.textPrimary : AppTheme.textSecondary,
                    fontWeight: selected ? FontWeight.w600 : FontWeight.w400,
                    fontSize: 13,
                  ),
                ),
              ),
            ),
          );
        }),
      ),
    );
  }

  Widget _emptyHint(String text) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(18),
        child: Text(
          text,
          textAlign: TextAlign.center,
          style: const TextStyle(color: AppTheme.textSecondary, fontSize: 13),
        ),
      ),
    );
  }
}

class _StockSearchSheet extends ConsumerStatefulWidget {
  const _StockSearchSheet();

  @override
  ConsumerState<_StockSearchSheet> createState() => _StockSearchSheetState();
}

class _StockSearchSheetState extends ConsumerState<_StockSearchSheet> {
  String _query = '';

  @override
  Widget build(BuildContext context) {
    final results = ref.watch(stockSearchProvider(_query));
    return Padding(
      padding: EdgeInsets.fromLTRB(16, 16, 16, MediaQuery.of(context).viewInsets.bottom + 16),
      child: SizedBox(
        height: 440,
        child: Column(
          children: [
            TextField(
              autofocus: true,
              onChanged: (v) => setState(() => _query = v),
              decoration: InputDecoration(
                hintText: 'Search Nifty 100 (e.g. RELIANCE, TCS, HDFCBANK)',
                prefixIcon: const Icon(Icons.search),
                filled: true,
                fillColor: AppTheme.card,
                border: OutlineInputBorder(borderRadius: BorderRadius.circular(14)),
              ),
            ),
            const SizedBox(height: 12),
            Expanded(
              child: results.when(
                loading: () => const Center(child: CircularProgressIndicator(strokeWidth: 2)),
                error: (e, _) => Center(child: Text('$e')),
                data: (items) => ListView.builder(
                  itemCount: items.length,
                  itemBuilder: (_, i) {
                    final item = items[i];
                    return ListTile(
                      title: Text(item.symbol, style: const TextStyle(fontWeight: FontWeight.w600)),
                      subtitle: Text('${item.companyName} · ${item.sector}'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () {
                        Navigator.pop(context);
                        context.push('/stock/${item.symbol}');
                      },
                    );
                  },
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
