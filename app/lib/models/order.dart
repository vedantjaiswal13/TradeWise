// Plain data models for order charge previews and executed orders; parsed by OrderService.
class OrderCharges {
  final double grossAmount;
  final double brokerage;
  final double stt;
  final double exchangeCharges;
  final double gst;
  final double totalCharges;
  final double netAmount;
  final bool estimated;

  const OrderCharges({
    required this.grossAmount,
    required this.brokerage,
    required this.stt,
    required this.exchangeCharges,
    required this.gst,
    required this.totalCharges,
    required this.netAmount,
    required this.estimated,
  });

  factory OrderCharges.fromJson(Map<String, dynamic> json) {
    return OrderCharges(
      grossAmount: (json['grossAmount'] as num).toDouble(),
      brokerage: (json['brokerage'] as num).toDouble(),
      stt: (json['stt'] as num).toDouble(),
      exchangeCharges: (json['exchangeCharges'] as num).toDouble(),
      gst: (json['gst'] as num).toDouble(),
      totalCharges: (json['totalCharges'] as num).toDouble(),
      netAmount: (json['netAmount'] as num).toDouble(),
      estimated: json['estimated'] as bool? ?? true,
    );
  }

  Map<String, dynamic> toJson() => {
        'grossAmount': grossAmount,
        'brokerage': brokerage,
        'stt': stt,
        'exchangeCharges': exchangeCharges,
        'gst': gst,
        'totalCharges': totalCharges,
        'netAmount': netAmount,
        'estimated': estimated,
      };
}

class TradeOrder {
  final int id;
  final String symbol;
  final String side;
  final int quantity;
  final double fillPrice;
  final double grossAmount;
  final double totalCharges;
  final double netAmount;
  final double? realizedPnl;
  final String status;
  final DateTime createdAt;

  const TradeOrder({
    required this.id,
    required this.symbol,
    required this.side,
    required this.quantity,
    required this.fillPrice,
    required this.grossAmount,
    required this.totalCharges,
    required this.netAmount,
    this.realizedPnl,
    required this.status,
    required this.createdAt,
  });

  factory TradeOrder.fromJson(Map<String, dynamic> json) {
    return TradeOrder(
      id: (json['id'] as num).toInt(),
      symbol: json['symbol'] as String,
      side: json['side'] as String,
      quantity: (json['quantity'] as num).toInt(),
      fillPrice: (json['fillPrice'] as num).toDouble(),
      grossAmount: (json['grossAmount'] as num).toDouble(),
      totalCharges: (json['totalCharges'] as num).toDouble(),
      netAmount: (json['netAmount'] as num).toDouble(),
      realizedPnl: (json['realizedPnl'] as num?)?.toDouble(),
      status: json['status'] as String,
      createdAt: DateTime.parse(json['createdAt'] as String),
    );
  }

  Map<String, dynamic> toJson() => {
        'id': id,
        'symbol': symbol,
        'side': side,
        'quantity': quantity,
        'fillPrice': fillPrice,
        'grossAmount': grossAmount,
        'totalCharges': totalCharges,
        'netAmount': netAmount,
        'realizedPnl': realizedPnl,
        'status': status,
        'createdAt': createdAt.toIso8601String(),
      };
}
