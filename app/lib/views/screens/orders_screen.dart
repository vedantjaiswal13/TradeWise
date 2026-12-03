// Full order history screen displaying executed paper trades, charges, and IST timestamps; navigated to from HomeScreen and AccountScreen.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:intl/intl.dart';
import '../../controllers/trade_controller.dart';
import '../../core/theme/app_theme.dart';
import '../../core/utils/inr_format.dart';
import '../widgets/pill_badge.dart';

class OrdersScreen extends ConsumerWidget {
  const OrdersScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final ordersAsync = ref.watch(ordersHistoryProvider);
    final istFmt = DateFormat('dd MMM yyyy, hh:mm a');

    return Scaffold(
      appBar: AppBar(title: const Text('Order History')),
      body: RefreshIndicator(
        onRefresh: () async => ref.invalidate(ordersHistoryProvider),
        child: ordersAsync.when(
          loading: () => const Center(child: CircularProgressIndicator(strokeWidth: 2)),
          error: (e, _) => Center(child: Text('$e', style: const TextStyle(color: AppTheme.red))),
          data: (orders) {
            if (orders.isEmpty) {
              return ListView(
                children: const [
                  SizedBox(height: 120),
                  Center(
                    child: Text(
                      'No orders placed yet.\nSearch any Nifty 100 stock to place your first paper trade.',
                      textAlign: TextAlign.center,
                      style: TextStyle(color: AppTheme.textSecondary, fontSize: 13),
                    ),
                  ),
                ],
              );
            }
            return ListView.builder(
              padding: const EdgeInsets.fromLTRB(18, 12, 18, 28),
              itemCount: orders.length,
              itemBuilder: (_, i) {
                final o = orders[i];
                final isBuy = o.side == 'BUY';
                final istTime = o.createdAt.toUtc().add(const Duration(hours: 5, minutes: 30));
                return Padding(
                  padding: const EdgeInsets.only(bottom: 10),
                  child: InkWell(
                    onTap: () => context.push('/stock/${o.symbol}'),
                    borderRadius: BorderRadius.circular(20),
                    child: Card(
                      margin: EdgeInsets.zero,
                      child: Padding(
                        padding: const EdgeInsets.all(16),
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Row(
                                  children: [
                                    PillBadge(
                                      text: o.side,
                                      textColor: isBuy ? AppTheme.green : AppTheme.red,
                                      backgroundColor: isBuy ? AppTheme.greenBg : AppTheme.redBg,
                                    ),
                                    const SizedBox(width: 8),
                                    Text(
                                      '${o.symbol} · ${o.quantity} shares',
                                      style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                                    ),
                                  ],
                                ),
                                Text(
                                  InrFormat.currency(o.netAmount),
                                  style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
                                ),
                              ],
                            ),
                            const SizedBox(height: 8),
                            Row(
                              mainAxisAlignment: MainAxisAlignment.spaceBetween,
                              children: [
                                Text(
                                  'Fill ${InrFormat.currency(o.fillPrice)} · Charges ${InrFormat.currency(o.totalCharges)}',
                                  style: const TextStyle(color: AppTheme.textSecondary, fontSize: 12),
                                ),
                                if (o.realizedPnl != null)
                                  Text(
                                    'P&L ${InrFormat.signedCurrency(o.realizedPnl!)}',
                                    style: TextStyle(
                                      color: o.realizedPnl! >= 0 ? AppTheme.green : AppTheme.red,
                                      fontSize: 12,
                                      fontWeight: FontWeight.w600,
                                    ),
                                  ),
                              ],
                            ),
                            const SizedBox(height: 4),
                            Text(
                              '${istFmt.format(istTime)} IST',
                              style: const TextStyle(color: AppTheme.muted, fontSize: 11),
                            ),
                          ],
                        ),
                      ),
                    ),
                  ),
                );
              },
            );
          },
        ),
      ),
    );
  }
}
