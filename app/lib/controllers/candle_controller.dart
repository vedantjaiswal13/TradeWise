// Riverpod family Notifier managing OHLCV candles and live last-candle tick updates; observed by StockDetailScreen.
import 'dart:async';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/candle.dart';
import '../models/stock_quote.dart';
import '../services/candle_service.dart';
import '../services/ws_client.dart';
import 'auth_controller.dart';

final candleServiceProvider = Provider<CandleService>(
  (ref) => CandleService(ref.watch(apiClientProvider)),
);

typedef CandleParams = ({String symbol, String interval});

class CandleController extends StateNotifier<AsyncValue<List<OhlcCandle>>> {
  final String symbol;
  final String interval;
  final CandleService _service;
  final WsClient _wsClient;
  StreamSubscription<StockQuote>? _wsSub;

  CandleController(this.symbol, this.interval, this._service, this._wsClient)
      : super(const AsyncLoading()) {
    _load();
    _wsSub = _wsClient.quotes
        .where((q) => q.symbol == symbol.toUpperCase())
        .listen(_applyTick);
  }

  Future<void> _load() async {
    try {
      final list = await _service.getCandles(symbol: symbol, interval: interval);
      if (mounted) {
        state = AsyncData(list);
      }
    } catch (e, st) {
      if (mounted) {
        state = AsyncError(e, st);
      }
    }
  }

  void _applyTick(StockQuote quote) {
    final current = state.valueOrNull;
    if (!mounted || current == null || current.isEmpty) return;

    final bucketStart = _bucketStart(quote.timestamp.toUtc(), interval);
    final last = current.last;
    final lastBucket = _bucketStart(last.utcTime.toUtc(), interval);

    final updated = List<OhlcCandle>.from(current);
    if (bucketStart.isAfter(lastBucket)) {
      updated.add(OhlcCandle(
        utcTime: bucketStart,
        open: quote.lastPrice,
        high: quote.lastPrice,
        low: quote.lastPrice,
        close: quote.lastPrice,
        volume: quote.volume,
      ));
    } else {
      updated[updated.length - 1] = last.withTick(quote.lastPrice);
    }
    state = AsyncData(updated);
  }

  DateTime _bucketStart(DateTime utc, String interval) {
    return switch (interval) {
      '1m' => DateTime.utc(utc.year, utc.month, utc.day, utc.hour, utc.minute),
      '5m' => DateTime.utc(utc.year, utc.month, utc.day, utc.hour, (utc.minute ~/ 5) * 5),
      '15m' => DateTime.utc(utc.year, utc.month, utc.day, utc.hour, (utc.minute ~/ 15) * 15),
      '1h' => DateTime.utc(utc.year, utc.month, utc.day, utc.hour),
      _ => DateTime.utc(utc.year, utc.month, utc.day),
    };
  }

  @override
  void dispose() {
    _wsSub?.cancel();
    super.dispose();
  }
}

final candleControllerProvider = StateNotifierProvider.autoDispose
    .family<CandleController, AsyncValue<List<OhlcCandle>>, CandleParams>((ref, params) {
  return CandleController(
    params.symbol.toUpperCase(),
    params.interval,
    ref.watch(candleServiceProvider),
    ref.watch(wsClientProvider),
  );
});
