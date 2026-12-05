// Calls backend live market endpoints (/api/market/indices, /stocks, /movers); called by MarketController.
import '../models/market_index.dart';
import '../models/stock_quote.dart';
import 'api_client.dart';

class MarketMovers {
  final List<StockQuote> gainers;
  final List<StockQuote> losers;

  const MarketMovers({required this.gainers, required this.losers});
}

class MarketService {
  final ApiClient _api;

  MarketService(this._api);

  Future<List<MarketIndex>> getIndices() async {
    final list = await _api.get('/api/market/indices') as List<dynamic>;
    return list
        .map((e) => MarketIndex.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<List<StockQuote>> getStocks({String sort = '', String query = ''}) async {
    final q = Uri.encodeQueryComponent(query);
    final s = Uri.encodeQueryComponent(sort);
    final list = await _api.get('/api/market/stocks?sort=$s&q=$q') as List<dynamic>;
    return list
        .map((e) => StockQuote.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<MarketMovers> getMovers() async {
    final data = await _api.get('/api/market/movers') as Map<String, dynamic>;
    final gainers = (data['gainers'] as List<dynamic>)
        .map((e) => StockQuote.fromJson(e as Map<String, dynamic>))
        .toList();
    final losers = (data['losers'] as List<dynamic>)
        .map((e) => StockQuote.fromJson(e as Map<String, dynamic>))
        .toList();
    return MarketMovers(gainers: gainers, losers: losers);
  }
}
