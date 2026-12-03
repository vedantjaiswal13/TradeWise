// Fetches user portfolio summary, holdings, and net worth snapshots; called by PortfolioController.
import '../models/portfolio.dart';
import 'api_client.dart';

class PortfolioService {
  final ApiClient _api;

  PortfolioService(this._api);

  Future<Portfolio> getPortfolio() async {
    final data = await _api.get('/api/portfolio') as Map<String, dynamic>;
    return Portfolio.fromJson(data);
  }
}
