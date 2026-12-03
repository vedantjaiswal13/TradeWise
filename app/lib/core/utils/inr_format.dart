// Formats numbers in Indian numbering system (₹10,00,000.00) and compact volumes; used by views only.
import 'package:intl/intl.dart';

class InrFormat {
  InrFormat._();

  static final NumberFormat _inrWithDecimals = NumberFormat.currency(
    locale: 'en_IN',
    symbol: '₹',
    decimalDigits: 2,
  );

  static final NumberFormat _inrWhole = NumberFormat.currency(
    locale: 'en_IN',
    symbol: '₹',
    decimalDigits: 0,
  );

  static String currency(num value, {bool showDecimals = true}) {
    return showDecimals ? _inrWithDecimals.format(value) : _inrWhole.format(value);
  }

  static String signedCurrency(num value) {
    final prefix = value >= 0 ? '+' : '-';
    return '$prefix${_inrWithDecimals.format(value.abs())}';
  }

  static String signedPercent(num value) {
    final prefix = value >= 0 ? '+' : '';
    return '$prefix${value.toStringAsFixed(2)}%';
  }

  static String volume(int vol) {
    if (vol >= 10000000) {
      return '${(vol / 10000000).toStringAsFixed(2)}Cr';
    }
    if (vol >= 100000) {
      return '${(vol / 100000).toStringAsFixed(2)}L';
    }
    if (vol >= 1000) {
      return '${(vol / 1000).toStringAsFixed(1)}K';
    }
    return vol.toString();
  }
}
