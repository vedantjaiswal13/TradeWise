// Riverpod providers for OHLCV chart candles and Nifty 100 stock search; observed by StockDetailScreen and search sheets.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/stock_quote.dart';
import 'auth_controller.dart';

typedef CandleQuery = ({String symbol, String range});

final historyControllerProvider = FutureProvider.autoDispose
    .family<List<CandlePoint>, CandleQuery>((ref, query) {
  return ref.watch(stockServiceProvider).getCandles(query.symbol, query.range);
});

final stockSearchProvider = FutureProvider.autoDispose
    .family<List<StockSearchItem>, String>((ref, query) {
  return ref.watch(stockServiceProvider).search(query);
});
