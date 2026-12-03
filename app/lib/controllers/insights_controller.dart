// Riverpod AsyncNotifier managing behavioral insights state; observed by InsightsScreen.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/insights.dart';
import '../services/insights_service.dart';
import 'auth_controller.dart';

final insightsServiceProvider = Provider<InsightsService>(
  (ref) => InsightsService(ref.watch(apiClientProvider)),
);

final insightsControllerProvider = FutureProvider.autoDispose<Insights>((ref) {
  return ref.watch(insightsServiceProvider).getInsights();
});
