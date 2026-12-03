// Fetches behavioral insights and strategy backtest results from backend; called by InsightsController and BacktestController.
import '../models/backtest_result.dart';
import '../models/insights.dart';
import 'api_client.dart';

class InsightsService {
  final ApiClient _api;

  InsightsService(this._api);

  Future<Insights> getInsights() async {
    final data = await _api.get('/api/insights') as Map<String, dynamic>;
    return Insights.fromJson(data);
  }

  Future<BacktestResult> runBacktest(String range) async {
    final data = await _api.get('/api/backtest?range=$range') as Map<String, dynamic>;
    return BacktestResult.fromJson(data);
  }
}
