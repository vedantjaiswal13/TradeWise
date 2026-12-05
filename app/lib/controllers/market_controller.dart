// Riverpod Notifier managing Live Market indices, Nifty 100 list, movers, and live WS updates; observed by MarketScreen.
import 'dart:async';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/market_index.dart';
import '../models/stock_quote.dart';
import '../services/market_service.dart';
import '../services/ws_client.dart';
import 'auth_controller.dart';

final marketServiceProvider = Provider<MarketService>(
  (ref) => MarketService(ref.watch(apiClientProvider)),
);

class MarketState {
  final List<MarketIndex> indices;
  final List<StockQuote> stocks;
  final List<StockQuote> gainers;
  final List<StockQuote> losers;
  final bool isLoading;
  final String? error;

  const MarketState({
    this.indices = const [],
    this.stocks = const [],
    this.gainers = const [],
    this.losers = const [],
    this.isLoading = false,
    this.error,
  });

  MarketState copyWith({
    List<MarketIndex>? indices,
    List<StockQuote>? stocks,
    List<StockQuote>? gainers,
    List<StockQuote>? losers,
    bool? isLoading,
    String? error,
  }) {
    return MarketState(
      indices: indices ?? this.indices,
      stocks: stocks ?? this.stocks,
      gainers: gainers ?? this.gainers,
      losers: losers ?? this.losers,
      isLoading: isLoading ?? this.isLoading,
      error: error,
    );
  }
}

class MarketController extends StateNotifier<MarketState> {
  final MarketService _service;
  final WsClient _wsClient;
  StreamSubscription<StockQuote>? _wsSub;

  MarketController(this._service, this._wsClient) : super(const MarketState(isLoading: true)) {
    load();
    _wsClient.subscribe(['ALL']);
    _wsSub = _wsClient.quotes.listen(_onQuoteUpdate);
  }

  Future<void> load({String sort = '', String query = ''}) async {
    state = state.copyWith(isLoading: true, error: null);
    try {
      final indicesFuture = _service.getIndices();
      final stocksFuture = _service.getStocks(sort: sort, query: query);
      final moversFuture = _service.getMovers();
      final indices = await indicesFuture;
      final stocks = await stocksFuture;
      final movers = await moversFuture;
      if (mounted) {
        state = state.copyWith(
          indices: indices,
          stocks: stocks,
          gainers: movers.gainers,
          losers: movers.losers,
          isLoading: false,
        );
      }
    } catch (e) {
      if (mounted) {
        state = state.copyWith(isLoading: false, error: e.toString());
      }
    }
  }

  void _onQuoteUpdate(StockQuote quote) {
    if (!mounted) return;
    final updatedStocks = [
      for (final s in state.stocks) s.symbol == quote.symbol ? quote : s,
    ];
    final updatedIndices = [
      for (final idx in state.indices)
        idx.symbol == quote.symbol
            ? MarketIndex(
                symbol: idx.symbol,
                name: idx.name,
                value: quote.lastPrice,
                change: quote.change,
                changePercent: quote.changePercent,
                marketOpen: quote.marketOpen,
                quoteLabel: quote.quoteLabel,
                timestamp: quote.timestamp,
              )
            : idx,
    ];
    state = state.copyWith(stocks: updatedStocks, indices: updatedIndices);
  }

  @override
  void dispose() {
    _wsSub?.cancel();
    _wsClient.unsubscribe(['ALL']);
    super.dispose();
  }
}

final marketControllerProvider =
    StateNotifierProvider.autoDispose<MarketController, MarketState>(
  (ref) => MarketController(ref.watch(marketServiceProvider), ref.watch(wsClientProvider)),
);
