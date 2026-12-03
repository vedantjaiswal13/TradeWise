// Flutter entry point wrapping TradeWiseApp in ProviderScope; invoked by the Flutter engine.
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'app.dart';

void main() {
  runApp(const ProviderScope(child: TradeWiseApp()));
}
