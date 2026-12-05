// Fetches OHLCV candle data by symbol and interval from backend; called by CandleController.
import '../models/candle.dart';
import 'api_client.dart';

class CandleService {
  final ApiClient _api;

  CandleService(this._api);

  Future<List<OhlcCandle>> getCandles({
    required String symbol,
    required String interval,
    String? from,
    String? to,
  }) async {
    final params = <String>['interval=$interval'];
    if (from != null && from.isNotEmpty) params.add('from=$from');
    if (to != null && to.isNotEmpty) params.add('to=$to');
    final list = await _api.get('/api/stocks/$symbol/candles?${params.join('&')}') as List<dynamic>;
    return list
        .map((e) => OhlcCandle.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}
