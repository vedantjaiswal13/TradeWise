// Riverpod Notifier managing order charge previews, order placement, and order history; observed by TradeSheet and OrdersScreen.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/order.dart';
import '../services/order_service.dart';
import 'auth_controller.dart';
import 'portfolio_controller.dart';

class TradeState {
  final OrderCharges? preview;
  final bool isLoadingPreview;
  final bool isSubmitting;
  final String? error;

  const TradeState({
    this.preview,
    this.isLoadingPreview = false,
    this.isSubmitting = false,
    this.error,
  });

  TradeState copyWith({
    OrderCharges? preview,
    bool? isLoadingPreview,
    bool? isSubmitting,
    String? error,
  }) {
    return TradeState(
      preview: preview ?? this.preview,
      isLoadingPreview: isLoadingPreview ?? this.isLoadingPreview,
      isSubmitting: isSubmitting ?? this.isSubmitting,
      error: error,
    );
  }
}

class TradeController extends StateNotifier<TradeState> {
  final OrderService _orderService;
  final Ref _ref;

  TradeController(this._orderService, this._ref) : super(const TradeState());

  Future<void> loadPreview(String symbol, String side, int quantity) async {
    if (quantity <= 0) return;
    state = state.copyWith(isLoadingPreview: true, error: null);
    try {
      final charges = await _orderService.previewCharges(symbol, side, quantity);
      state = state.copyWith(preview: charges, isLoadingPreview: false);
    } catch (e) {
      state = state.copyWith(isLoadingPreview: false, error: e.toString());
    }
  }

  Future<TradeOrder?> submitOrder(String symbol, String side, int quantity) async {
    state = state.copyWith(isSubmitting: true, error: null);
    try {
      final order = await _orderService.placeOrder(symbol, side, quantity);
      state = state.copyWith(isSubmitting: false);
      _ref.invalidate(portfolioControllerProvider);
      _ref.invalidate(ordersHistoryProvider);
      return order;
    } catch (e) {
      state = state.copyWith(isSubmitting: false, error: e.toString());
      return null;
    }
  }
}

final tradeControllerProvider =
    StateNotifierProvider.autoDispose<TradeController, TradeState>(
  (ref) => TradeController(ref.watch(orderServiceProvider), ref),
);

final ordersHistoryProvider = FutureProvider<List<TradeOrder>>((ref) {
  return ref.watch(orderServiceProvider).getOrders();
});
