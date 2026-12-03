// Riverpod AsyncNotifier managing the user's NSE watchlist; observed by HomeScreen, WatchlistScreen, and StockDetailScreen.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../services/stock_service.dart';
import 'auth_controller.dart';

class WatchlistController extends AsyncNotifier<List<WatchlistEntry>> {
  @override
  Future<List<WatchlistEntry>> build() {
    return ref.watch(stockServiceProvider).getWatchlist();
  }

  Future<void> toggle(String symbol) async {
    final upper = symbol.toUpperCase();
    final current = state.valueOrNull ?? [];
    final exists = current.any((e) => e.symbol == upper);
    final service = ref.read(stockServiceProvider);
    if (exists) {
      await service.removeFromWatchlist(upper);
    } else {
      await service.addToWatchlist(upper);
    }
    state = const AsyncLoading();
    state = await AsyncValue.guard(() => service.getWatchlist());
  }
}

final watchlistControllerProvider =
    AsyncNotifierProvider<WatchlistController, List<WatchlistEntry>>(
  WatchlistController.new,
);
