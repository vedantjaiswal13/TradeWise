// Manages WebSocket connection to /ws/prices with automatic reconnect and connection-state stream; used by QuoteController.
import 'dart:async';
import 'dart:convert';
import 'package:web_socket_channel/web_socket_channel.dart';
import '../core/config/env.dart';
import '../models/stock_quote.dart';

class WsClient {
  WebSocketChannel? _channel;
  StreamSubscription<dynamic>? _sub;
  final Set<String> _subscribedSymbols = {};
  final _quoteController = StreamController<StockQuote>.broadcast();
  final _connectedController = StreamController<bool>.broadcast();
  bool _disposed = false;
  int _reconnectAttempt = 0;

  Stream<StockQuote> get quotes => _quoteController.stream;
  Stream<bool> get connectionStatus => _connectedController.stream;
  bool isConnected = false;

  void connect() {
    if (_disposed || _channel != null) return;
    try {
      final channel = WebSocketChannel.connect(Uri.parse(Env.wsBaseUrl));
      _channel = channel;
      isConnected = true;
      _reconnectAttempt = 0;
      _connectedController.add(true);

      if (_subscribedSymbols.isNotEmpty) {
        _send({'action': 'subscribe', 'symbols': _subscribedSymbols.toList()});
      }

      _sub = channel.stream.listen(
        (raw) {
          try {
            final map = jsonDecode(raw as String) as Map<String, dynamic>;
            _quoteController.add(StockQuote.fromJson(map));
          } catch (_) {}
        },
        onDone: _handleDisconnect,
        onError: (_) => _handleDisconnect(),
      );
    } catch (_) {
      _handleDisconnect();
    }
  }

  void subscribe(List<String> symbols) {
    final upper = symbols.map((s) => s.toUpperCase()).toList();
    _subscribedSymbols.addAll(upper);
    if (_channel == null) {
      connect();
    } else {
      _send({'action': 'subscribe', 'symbols': upper});
    }
  }

  void unsubscribe(List<String> symbols) {
    final upper = symbols.map((s) => s.toUpperCase()).toList();
    _subscribedSymbols.removeAll(upper);
    if (_channel != null) {
      _send({'action': 'unsubscribe', 'symbols': upper});
    }
  }

  void _send(Map<String, dynamic> payload) {
    try {
      _channel?.sink.add(jsonEncode(payload));
    } catch (_) {}
  }

  void _handleDisconnect() {
    _sub?.cancel();
    _sub = null;
    _channel = null;
    isConnected = false;
    _connectedController.add(false);
    if (_disposed) return;

    _reconnectAttempt++;
    final delaySec = (_reconnectAttempt * 2).clamp(2, 30);
    Future.delayed(Duration(seconds: delaySec), () {
      if (!_disposed && _subscribedSymbols.isNotEmpty) {
        connect();
      }
    });
  }

  void dispose() {
    _disposed = true;
    _sub?.cancel();
    _channel?.sink.close();
    _quoteController.close();
    _connectedController.close();
  }
}
