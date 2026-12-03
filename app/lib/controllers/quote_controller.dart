// Riverpod family notifier providing live StockQuote via WebSocket with 10s REST polling fallback; observed by StockDetailScreen.
import 'dart:async';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/stock_quote.dart';
import '../services/stock_service.dart';
import '../services/ws_client.dart';
import 'auth_controller.dart';

class QuoteController extends StateNotifier<AsyncValue<StockQuote>> {
  final String symbol;
  final StockService _stockService;
  final WsClient _wsClient;

  StreamSubscription<StockQuote>? _wsSub;
  StreamSubscription<bool>? _connSub;
  Timer? _fallbackTimer;

  QuoteController(this.symbol, this._stockService, this._wsClient)
      : super(const AsyncLoading()) {
    _init();
  }

  Future<void> _init() async {
    await fetchOnce();
    _wsClient.subscribe([symbol]);

    _wsSub = _wsClient.quotes
        .where((q) => q.symbol == symbol.toUpperCase())
        .listen((quote) {
      if (mounted) {
        state = AsyncData(quote);
      }
    });

    _connSub = _wsClient.connectionStatus.listen((connected) {
      if (connected) {
        _fallbackTimer?.cancel();
        _fallbackTimer = null;
      } else {
        _startFallbackPolling();
      }
    });

    if (!_wsClient.isConnected) {
      _startFallbackPolling();
    }
  }

  Future<void> fetchOnce() async {
    try {
      final quote = await _stockService.getQuote(symbol);
      if (mounted) {
        state = AsyncData(quote);
      }
    } catch (e, st) {
      if (mounted && !state.hasValue) {
        state = AsyncError(e, st);
      }
    }
  }

  void _startFallbackPolling() {
    _fallbackTimer ??= Timer.periodic(
      const Duration(seconds: 10),
      (_) => fetchOnce(),
    );
  }

  @override
  void dispose() {
    _fallbackTimer?.cancel();
    _wsSub?.cancel();
    _connSub?.cancel();
    _wsClient.unsubscribe([symbol]);
    super.dispose();
  }
}

final quoteControllerProvider = StateNotifierProvider.autoDispose
    .family<QuoteController, AsyncValue<StockQuote>, String>((ref, symbol) {
  return QuoteController(
    symbol.toUpperCase(),
    ref.watch(stockServiceProvider),
    ref.watch(wsClientProvider),
  );
});
