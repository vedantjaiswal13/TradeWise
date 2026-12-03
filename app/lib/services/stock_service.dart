// Calls backend stock search, quote, candle, market-status, and watchlist endpoints; called by controllers.
import '../models/stock_quote.dart';
import 'api_client.dart';

class WatchlistEntry {
  final String symbol;
  final String companyName;
  final String sector;
  final StockQuote? quote;

  const WatchlistEntry({
    required this.symbol,
    required this.companyName,
    required this.sector,
    this.quote,
  });

  factory WatchlistEntry.fromJson(Map<String, dynamic> json) {
    return WatchlistEntry(
      symbol: json['symbol'] as String,
      companyName: json['companyName'] as String,
      sector: json['sector'] as String,
      quote: json['quote'] != null
          ? StockQuote.fromJson(json['quote'] as Map<String, dynamic>)
          : null,
    );
  }
}

class MarketStatus {
  final bool marketOpen;
  final String statusLabel;
  final String badgeText;
  final String quoteLabel;

  const MarketStatus({
    required this.marketOpen,
    required this.statusLabel,
    required this.badgeText,
    required this.quoteLabel,
  });

  factory MarketStatus.fromJson(Map<String, dynamic> json) {
    return MarketStatus(
      marketOpen: json['marketOpen'] as bool? ?? false,
      statusLabel: json['statusLabel'] as String? ?? 'Market Closed',
      badgeText: json['badgeText'] as String? ?? 'Market Closed',
      quoteLabel: json['quoteLabel'] as String? ?? 'Last close',
    );
  }
}

class StockService {
  final ApiClient _api;

  StockService(this._api);

  Future<List<StockSearchItem>> search(String query) async {
    final encoded = Uri.encodeQueryComponent(query);
    final list = await _api.get('/api/stocks/search?q=$encoded') as List<dynamic>;
    return list
        .map((e) => StockSearchItem.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<StockQuote> getQuote(String symbol) async {
    final data = await _api.get('/api/stocks/$symbol/quote') as Map<String, dynamic>;
    return StockQuote.fromJson(data);
  }

  Future<List<CandlePoint>> getCandles(String symbol, String range) async {
    final list = await _api.get('/api/stocks/$symbol/candles?range=$range') as List<dynamic>;
    return list
        .map((e) => CandlePoint.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<MarketStatus> getMarketStatus() async {
    final data = await _api.get('/api/stocks/market-status') as Map<String, dynamic>;
    return MarketStatus.fromJson(data);
  }

  Future<List<WatchlistEntry>> getWatchlist() async {
    final list = await _api.get('/api/watchlist') as List<dynamic>;
    return list
        .map((e) => WatchlistEntry.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<void> addToWatchlist(String symbol) async {
    await _api.post('/api/watchlist', {'symbol': symbol});
  }

  Future<void> removeFromWatchlist(String symbol) async {
    await _api.delete('/api/watchlist/$symbol');
  }
}
