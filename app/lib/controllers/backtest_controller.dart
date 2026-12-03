// Riverpod family provider executing 20-day momentum backtest by range; observed by InsightsScreen and BacktestScreen.
import 'package:flutter_riverpod/flutter_riverpod.dart';
import '../models/backtest_result.dart';
import 'insights_controller.dart';

final backtestControllerProvider =
    FutureProvider.autoDispose.family<BacktestResult, String>((ref, range) {
  return ref.watch(insightsServiceProvider).runBacktest(range);
});
