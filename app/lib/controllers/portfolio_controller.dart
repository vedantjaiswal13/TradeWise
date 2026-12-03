// Riverpod AsyncNotifier managing the user's portfolio state; observed by HomeScreen and StockDetailScreen.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/portfolio.dart';
import '../services/stock_service.dart';
import 'auth_controller.dart';

class PortfolioController extends AsyncNotifier<Portfolio> {
  @override
  Future<Portfolio> build() async {
    final service = ref.watch(portfolioServiceProvider);
    return service.getPortfolio();
  }

  Future<void> refresh() async {
    state = const AsyncLoading();
    state = await AsyncValue.guard(
      () => ref.read(portfolioServiceProvider).getPortfolio(),
    );
  }
}

final portfolioControllerProvider =
    AsyncNotifierProvider<PortfolioController, Portfolio>(PortfolioController.new);

final marketStatusProvider = FutureProvider<MarketStatus>((ref) {
  return ref.watch(stockServiceProvider).getMarketStatus();
});
