// Calls backend order preview, order placement, and order history endpoints; called by TradeController.
import '../models/order.dart';
import 'api_client.dart';

class OrderService {
  final ApiClient _api;

  OrderService(this._api);

  Future<OrderCharges> previewCharges(String symbol, String side, int quantity) async {
    final data = await _api.post('/api/orders/preview', {
      'symbol': symbol,
      'side': side,
      'quantity': quantity,
    }) as Map<String, dynamic>;
    return OrderCharges.fromJson(data);
  }

  Future<TradeOrder> placeOrder(String symbol, String side, int quantity) async {
    final data = await _api.post('/api/orders', {
      'symbol': symbol,
      'side': side,
      'quantity': quantity,
    }) as Map<String, dynamic>;
    return TradeOrder.fromJson(data);
  }

  Future<List<TradeOrder>> getOrders() async {
    final list = await _api.get('/api/orders') as List<dynamic>;
    return list
        .map((e) => TradeOrder.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}
